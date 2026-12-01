package com.example.model

enum class ExamMode {
    STUDY_WITH_ANSWERS,
    ONLINE_EXAM
}

data class LessonSection(
    val headingTe: String,
    val contentTe: String
)

data class McqQuestion(
    val id: String,
    val questionTe: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationTe: String,
    val examTag: String
)

data class TextbookLesson(
    val id: String,
    val classId: String,
    val classNameTe: String,
    val subjectTe: String,
    val lessonNumber: Int,
    val titleTe: String,
    val titleEn: String,
    val summaryTe: String,
    val sections: List<LessonSection>,
    val keyPointsTe: List<String>,
    val keyFactsTe: List<String>,
    val bits: List<McqQuestion>
)

data class ClassLevel(
    val id: String,
    val order: Int,
    val titleTe: String,
    val titleEn: String,
    val subtitleTe: String,
    val lessons: List<TextbookLesson>
)

data class ExamPaper(
    val id: String,
    val category: String, // "MODEL" or "PREVIOUS"
    val examType: String, // "AP TET" or "AP DSC"
    val yearLabel: String,
    val titleTe: String,
    val subtitleTe: String,
    val durationMinutes: Int,
    val sectionsSummaryTe: String,
    val questions: List<McqQuestion>
)

data class ExamSessionConfig(
    val sourceId: String,
    val examType: String, // "LESSON_PRACTICE", "MODEL_PAPER", "PREVIOUS_PAPER"
    val titleTe: String,
    val subtitleTe: String,
    val durationMinutes: Int,
    val questions: List<McqQuestion>,
    val isTimedOnlineExam: Boolean
)
