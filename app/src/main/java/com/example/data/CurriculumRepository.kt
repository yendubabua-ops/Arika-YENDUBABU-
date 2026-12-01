package com.example.data

import android.content.Context
import com.example.model.ClassLevel
import com.example.model.ExamPaper
import com.example.model.LessonSection
import com.example.model.McqQuestion
import com.example.model.TextbookLesson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class CurriculumRepository(private val context: Context) {
    private val loadMutex = Mutex()
    private var cachedClasses: List<ClassLevel>? = null
    private var cachedPapers: List<ExamPaper>? = null

    suspend fun getClassLevels(): List<ClassLevel> = loadMutex.withLock {
        cachedClasses?.let { return it }
        val loaded = withContext(Dispatchers.IO) {
            val assetFiles = context.assets.list("curriculum")?.sorted() ?: emptyList()
            val classMap = linkedMapOf<String, ClassLevel>()
            for (fileName in assetFiles) {
                if (!fileName.endsWith(".json")) continue
                val jsonText = context.assets.open("curriculum/$fileName")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                val root = JSONObject(jsonText)
                val classesArr = root.getJSONArray("classes")
                for (i in 0 until classesArr.length()) {
                    val parsed = parseClassLevel(classesArr.getJSONObject(i))
                    val existing = classMap[parsed.id]
                    if (existing == null) {
                        classMap[parsed.id] = parsed
                    } else {
                        val mergedLessons = (existing.lessons + parsed.lessons)
                            .distinctBy { it.id }
                            .sortedBy { it.lessonNumber }
                        classMap[parsed.id] = existing.copy(lessons = mergedLessons)
                    }
                }
            }
            classMap.values
                .map { cls ->
                    val sortedLessons = cls.lessons.sortedBy { it.lessonNumber }
                    val baseTopic = cls.subtitleTe.substringBefore(" — ")
                    val totalBits = sortedLessons.sumOf { it.bits.size }
                    cls.copy(
                        subtitleTe = "$baseTopic — ${sortedLessons.size} లెసన్లు • $totalBits బిట్స్",
                        lessons = sortedLessons
                    )
                }
                .sortedBy { it.order }
        }
        cachedClasses = loaded
        loaded
    }

    suspend fun getExamPapers(): List<ExamPaper> = loadMutex.withLock {
        cachedPapers?.let { return it }
        val loaded = withContext(Dispatchers.IO) {
            val assetFiles = context.assets.list("papers")?.sorted() ?: emptyList()
            val allPapers = mutableListOf<ExamPaper>()
            for (fileName in assetFiles) {
                if (!fileName.endsWith(".json")) continue
                val jsonText = context.assets.open("papers/$fileName")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                val root = JSONObject(jsonText)
                val papersArr = root.getJSONArray("papers")
                for (i in 0 until papersArr.length()) {
                    allPapers.add(parseExamPaper(papersArr.getJSONObject(i)))
                }
            }
            allPapers
        }
        cachedPapers = loaded
        loaded
    }

    suspend fun getLessonById(lessonId: String): TextbookLesson? {
        return getClassLevels().flatMap { it.lessons }.firstOrNull { it.id == lessonId }
    }

    suspend fun getPaperById(paperId: String): ExamPaper? {
        return getExamPapers().firstOrNull { it.id == paperId }
    }

    private fun parseClassLevel(obj: JSONObject): ClassLevel {
        val lessonsArr = obj.getJSONArray("lessons")
        val lessons = List(lessonsArr.length()) { idx ->
            parseLesson(lessonsArr.getJSONObject(idx))
        }
        return ClassLevel(
            id = obj.getString("id"),
            order = obj.getInt("order"),
            titleTe = obj.getString("titleTe"),
            titleEn = obj.getString("titleEn"),
            subtitleTe = obj.getString("subtitleTe"),
            lessons = lessons
        )
    }

    private fun parseLesson(obj: JSONObject): TextbookLesson {
        val sectionsArr = obj.getJSONArray("sections")
        val sections = List(sectionsArr.length()) { idx ->
            val sec = sectionsArr.getJSONObject(idx)
            LessonSection(
                headingTe = sec.getString("headingTe"),
                contentTe = sec.getString("contentTe")
            )
        }
        val keyPointsArr = obj.getJSONArray("keyPointsTe")
        val keyPoints = List(keyPointsArr.length()) { idx -> keyPointsArr.getString(idx) }

        val keyFactsArr = obj.getJSONArray("keyFactsTe")
        val keyFacts = List(keyFactsArr.length()) { idx -> keyFactsArr.getString(idx) }

        val bitsArr = obj.getJSONArray("bits")
        val bits = List(bitsArr.length()) { idx -> parseQuestion(bitsArr.getJSONObject(idx)) }

        return TextbookLesson(
            id = obj.getString("id"),
            classId = obj.getString("classId"),
            classNameTe = obj.getString("classNameTe"),
            subjectTe = obj.getString("subjectTe"),
            lessonNumber = obj.getInt("lessonNumber"),
            titleTe = obj.getString("titleTe"),
            titleEn = obj.getString("titleEn"),
            summaryTe = obj.getString("summaryTe"),
            sections = sections,
            keyPointsTe = keyPoints,
            keyFactsTe = keyFacts,
            bits = bits
        )
    }

    private fun parseExamPaper(obj: JSONObject): ExamPaper {
        val qArr = obj.getJSONArray("questions")
        val questions = List(qArr.length()) { idx -> parseQuestion(qArr.getJSONObject(idx)) }
        return ExamPaper(
            id = obj.getString("id"),
            category = obj.getString("category"),
            examType = obj.getString("examType"),
            yearLabel = obj.getString("yearLabel"),
            titleTe = obj.getString("titleTe"),
            subtitleTe = obj.getString("subtitleTe"),
            durationMinutes = obj.getInt("durationMinutes"),
            sectionsSummaryTe = obj.getString("sectionsSummaryTe"),
            questions = questions
        )
    }

    private fun parseQuestion(obj: JSONObject): McqQuestion {
        val optArr = obj.getJSONArray("o")
        val options = List(optArr.length()) { idx -> optArr.getString(idx) }
        return McqQuestion(
            id = obj.getString("id"),
            questionTe = obj.getString("q"),
            options = options,
            correctIndex = obj.getInt("a"),
            explanationTe = obj.optString("e", ""),
            examTag = obj.optString("t", "AP TET/DSC")
        )
    }
}
