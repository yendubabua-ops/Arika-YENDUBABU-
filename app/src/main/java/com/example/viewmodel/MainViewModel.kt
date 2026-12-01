package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CurriculumRepository
import com.example.data.UserProgressRepository
import com.example.model.Bookmark
import com.example.model.ClassLevel
import com.example.model.ExamAttempt
import com.example.model.ExamPaper
import com.example.model.ExamSessionConfig
import com.example.model.LessonProgress
import com.example.model.McqQuestion
import com.example.model.TextbookLesson
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ActiveExamState(
    val config: ExamSessionConfig,
    val currentIndex: Int = 0,
    val selectedOptions: Map<Int, Int> = emptyMap(),
    val markedForReview: Set<Int> = emptySet(),
    val totalDurationSeconds: Int,
    val remainingSeconds: Int,
    val elapsedSeconds: Int = 0
)

data class ExamResultState(
    val sourceId: String,
    val examType: String,
    val titleTe: String,
    val subtitleTe: String,
    val questions: List<McqQuestion>,
    val selectedIndices: List<Int>,
    val correctCount: Int,
    val wrongCount: Int,
    val skippedCount: Int,
    val scorePercent: Double,
    val durationSeconds: Int,
    val isTimedOnlineExam: Boolean,
    val isSavedHistoryReview: Boolean = false
)

class MainViewModel(
    private val curriculumRepo: CurriculumRepository,
    private val progressRepo: UserProgressRepository?,
    val currentUserId: String?
) : ViewModel() {

    private val isCloudSyncEnabled: Boolean
        get() = progressRepo != null && !currentUserId.isNullOrBlank()

    private val _classLevels = MutableStateFlow<List<ClassLevel>>(emptyList())
    val classLevels: StateFlow<List<ClassLevel>> = _classLevels.asStateFlow()

    private val _examPapers = MutableStateFlow<List<ExamPaper>>(emptyList())
    val examPapers: StateFlow<List<ExamPaper>> = _examPapers.asStateFlow()

    private val _isLoadingContent = MutableStateFlow(true)
    val isLoadingContent: StateFlow<Boolean> = _isLoadingContent.asStateFlow()

    private val _contentError = MutableStateFlow<String?>(null)
    val contentError: StateFlow<String?> = _contentError.asStateFlow()

    private val _activeExam = MutableStateFlow<ActiveExamState?>(null)
    val activeExam: StateFlow<ActiveExamState?> = _activeExam.asStateFlow()

    private val _examResult = MutableStateFlow<ExamResultState?>(null)
    val examResult: StateFlow<ExamResultState?> = _examResult.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // In-memory session stores used when user browses & takes exams offline without cloud sign-in
    private val _offlineAttempts = MutableStateFlow<List<ExamAttempt>>(emptyList())
    private val _offlineBookmarks = MutableStateFlow<List<Bookmark>>(emptyList())
    private val _offlineProgress = MutableStateFlow<List<LessonProgress>>(emptyList())

    private var timerJob: Job? = null

    val examAttemptsState: StateFlow<UiState<List<ExamAttempt>>> =
        if (progressRepo != null && !currentUserId.isNullOrBlank()) {
            progressRepo.observeExamAttempts(currentUserId)
                .map<List<ExamAttempt>, UiState<List<ExamAttempt>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    emit(UiState.Error(root.message ?: "పరీక్షల చరిత్రను లోడ్ చేయడం విఫలమైంది"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        } else {
            _offlineAttempts
                .map { UiState.Success(it) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Success(emptyList())
                )
        }

    val bookmarksState: StateFlow<UiState<List<Bookmark>>> =
        if (progressRepo != null && !currentUserId.isNullOrBlank()) {
            progressRepo.observeBookmarks(currentUserId)
                .map<List<Bookmark>, UiState<List<Bookmark>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    emit(UiState.Error(root.message ?: "బుక్‌మార్క్‌లను లోడ్ చేయడం విఫలమైంది"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        } else {
            _offlineBookmarks
                .map { UiState.Success(it) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Success(emptyList())
                )
        }

    val lessonProgressState: StateFlow<UiState<List<LessonProgress>>> =
        if (progressRepo != null && !currentUserId.isNullOrBlank()) {
            progressRepo.observeLessonProgress(currentUserId)
                .map<List<LessonProgress>, UiState<List<LessonProgress>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    emit(UiState.Error(root.message ?: "పాఠాల పురోగతిని లోడ్ చేయడం విఫలమైంది"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        } else {
            _offlineProgress
                .map { UiState.Success(it) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Success(emptyList())
                )
        }

    init {
        loadCurriculumAndPapers()
    }

    fun loadCurriculumAndPapers() {
        viewModelScope.launch {
            _isLoadingContent.value = true
            _contentError.value = null
            try {
                val classes = curriculumRepo.getClassLevels()
                val papers = curriculumRepo.getExamPapers()
                _classLevels.value = classes
                _examPapers.value = papers
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _contentError.value = e.localizedMessage ?: "పాఠ్యాంశాలను లోడ్ చేయడంలో సమస్య వచ్చింది"
            } finally {
                _isLoadingContent.value = false
            }
        }
    }

    fun startLessonPractice(lesson: TextbookLesson, questionLimit: Int? = null) {
        val selectedQuestions = if (questionLimit != null && questionLimit < lesson.bits.size) {
            lesson.bits.take(questionLimit)
        } else {
            lesson.bits
        }
        val durationMin = if (selectedQuestions.size <= 20) 20 else 35
        startExamSession(
            ExamSessionConfig(
                sourceId = lesson.id,
                examType = "LESSON_PRACTICE",
                titleTe = lesson.titleTe,
                subtitleTe = "${lesson.classNameTe} • పాఠ్య ప్రాక్టీస్ పరీక్ష (${selectedQuestions.size} బిట్స్)",
                durationMinutes = durationMin,
                questions = selectedQuestions,
                isTimedOnlineExam = false
            )
        )
    }

    fun startPaperOnlineExam(paper: ExamPaper) {
        val examType = if (paper.category == "PREVIOUS") "PREVIOUS_PAPER" else "MODEL_PAPER"
        startExamSession(
            ExamSessionConfig(
                sourceId = paper.id,
                examType = examType,
                titleTe = paper.titleTe,
                subtitleTe = "${paper.examType} • ${paper.yearLabel} ఆన్‌లైన్ పరీక్ష",
                durationMinutes = paper.durationMinutes,
                questions = paper.questions,
                isTimedOnlineExam = true
            )
        )
    }

    fun startExamSession(config: ExamSessionConfig) {
        if (config.questions.isEmpty()) {
            _statusMessage.value = "ఈ పరీక్షలో ప్రశ్నలు లేవు."
            return
        }
        timerJob?.cancel()
        _examResult.value = null
        val totalSecs = (config.durationMinutes.coerceAtLeast(1)) * 60
        _activeExam.value = ActiveExamState(
            config = config,
            currentIndex = 0,
            selectedOptions = emptyMap(),
            markedForReview = emptySet(),
            totalDurationSeconds = totalSecs,
            remainingSeconds = totalSecs,
            elapsedSeconds = 0
        )
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _activeExam.value ?: break
                if (current.config.isTimedOnlineExam) {
                    val nextRem = (current.remainingSeconds - 1).coerceAtLeast(0)
                    _activeExam.value = current.copy(
                        remainingSeconds = nextRem,
                        elapsedSeconds = current.elapsedSeconds + 1
                    )
                    if (nextRem == 0) {
                        submitActiveExam()
                        break
                    }
                } else {
                    _activeExam.value = current.copy(
                        elapsedSeconds = current.elapsedSeconds + 1
                    )
                }
            }
        }
    }

    fun selectAnswer(questionIndex: Int, optionIndex: Int) {
        _activeExam.update { current ->
            if (current == null) return@update null
            val updated = current.selectedOptions.toMutableMap()
            updated[questionIndex] = optionIndex
            current.copy(selectedOptions = updated)
        }
    }

    fun clearAnswer(questionIndex: Int) {
        _activeExam.update { current ->
            if (current == null) return@update null
            val updated = current.selectedOptions.toMutableMap()
            updated.remove(questionIndex)
            current.copy(selectedOptions = updated)
        }
    }

    fun toggleMarkForReview(questionIndex: Int) {
        _activeExam.update { current ->
            if (current == null) return@update null
            val updated = current.markedForReview.toMutableSet()
            if (!updated.add(questionIndex)) updated.remove(questionIndex)
            current.copy(markedForReview = updated)
        }
    }

    fun goToQuestion(index: Int) {
        _activeExam.update { current ->
            if (current == null) return@update null
            val clamped = index.coerceIn(0, (current.config.questions.size - 1).coerceAtLeast(0))
            current.copy(currentIndex = clamped)
        }
    }

    fun abandonActiveExam() {
        timerJob?.cancel()
        timerJob = null
        _activeExam.value = null
    }

    fun submitActiveExam() {
        val current = _activeExam.value ?: return
        timerJob?.cancel()
        timerJob = null
        _activeExam.value = null

        val questions = current.config.questions
        val selectedList = List(questions.size) { idx ->
            current.selectedOptions[idx] ?: -1
        }
        var correct = 0
        var wrong = 0
        var skipped = 0
        questions.forEachIndexed { idx, q ->
            val picked = selectedList[idx]
            when {
                picked < 0 -> skipped++
                picked == q.correctIndex -> correct++
                else -> wrong++
            }
        }
        val percent = if (questions.isNotEmpty()) {
            ((correct * 1000.0) / questions.size).roundToInt() / 10.0
        } else 0.0

        val resultState = ExamResultState(
            sourceId = current.config.sourceId,
            examType = current.config.examType,
            titleTe = current.config.titleTe,
            subtitleTe = current.config.subtitleTe,
            questions = questions,
            selectedIndices = selectedList,
            correctCount = correct,
            wrongCount = wrong,
            skippedCount = skipped,
            scorePercent = percent,
            durationSeconds = current.elapsedSeconds,
            isTimedOnlineExam = current.config.isTimedOnlineExam,
            isSavedHistoryReview = false
        )
        _examResult.value = resultState

        if (isCloudSyncEnabled && progressRepo != null) {
            viewModelScope.launch {
                val saveRes = progressRepo.saveExamAttempt(
                    examType = current.config.examType,
                    sourceId = current.config.sourceId,
                    title = current.config.titleTe,
                    totalQuestions = questions.size,
                    correctCount = correct,
                    wrongCount = wrong,
                    skippedCount = skipped,
                    scorePercent = percent,
                    durationSeconds = current.elapsedSeconds,
                    selectedIndices = selectedList
                )
                if (saveRes.isFailure) {
                    _statusMessage.value = "ఫలితం చూపబడింది (ఆఫ్‌లైన్ / నెట్‌వర్క్ అందుబాటులో లేదు)."
                }

                if (current.config.examType == "LESSON_PRACTICE") {
                    val lesson = _classLevels.value
                        .flatMap { it.lessons }
                        .firstOrNull { it.id == current.config.sourceId }
                    if (lesson != null) {
                        val existing = (lessonProgressState.value as? UiState.Success)
                            ?.data
                            ?.firstOrNull { it.lessonId == lesson.id }
                        progressRepo.updateLessonProgress(
                            lessonId = lesson.id,
                            className = lesson.classNameTe,
                            lessonTitle = lesson.titleTe,
                            practiceScore = correct,
                            existing = existing
                        )
                    }
                }
            }
        } else {
            val localAttempt = ExamAttempt(
                id = "local_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
                userId = "offline",
                examType = current.config.examType,
                sourceId = current.config.sourceId,
                title = current.config.titleTe,
                totalQuestions = questions.size.toLong(),
                correctCount = correct.toLong(),
                wrongCount = wrong.toLong(),
                skippedCount = skipped.toLong(),
                scorePercent = percent,
                durationSeconds = current.elapsedSeconds.toLong(),
                selectedIndices = selectedList.map { it.toLong() }
            )
            _offlineAttempts.update { listOf(localAttempt) + it }

            if (current.config.examType == "LESSON_PRACTICE") {
                val lesson = _classLevels.value
                    .flatMap { it.lessons }
                    .firstOrNull { it.id == current.config.sourceId }
                if (lesson != null) {
                    updateOfflineLessonProgress(lesson, practiceScore = correct)
                }
            }
        }
    }

    fun retakeLastExam() {
        val prev = _examResult.value ?: return
        startExamSession(
            ExamSessionConfig(
                sourceId = prev.sourceId,
                examType = prev.examType,
                titleTe = prev.titleTe,
                subtitleTe = prev.subtitleTe,
                durationMinutes = if (prev.isTimedOnlineExam) {
                    _examPapers.value.firstOrNull { it.id == prev.sourceId }?.durationMinutes ?: 30
                } else {
                    if (prev.questions.size <= 20) 20 else 35
                },
                questions = prev.questions,
                isTimedOnlineExam = prev.isTimedOnlineExam
            )
        )
    }

    fun openSavedAttemptReview(attempt: ExamAttempt) {
        val matchedQuestions: List<McqQuestion>? = when (attempt.examType) {
            "LESSON_PRACTICE" -> {
                _classLevels.value
                    .flatMap { it.lessons }
                    .firstOrNull { it.id == attempt.sourceId }
                    ?.bits
                    ?.take(attempt.totalQuestions.toInt().coerceAtLeast(1))
            }
            else -> {
                _examPapers.value
                    .firstOrNull { it.id == attempt.sourceId }
                    ?.questions
            }
        }
        if (matchedQuestions == null || matchedQuestions.isEmpty()) {
            _statusMessage.value = "ఈ పరీక్ష ప్రశ్నలు ప్రస్తుతం అందుబాటులో లేవు."
            return
        }
        val picks = List(matchedQuestions.size) { idx ->
            attempt.selectedIndices.getOrNull(idx)?.toInt() ?: -1
        }
        _examResult.value = ExamResultState(
            sourceId = attempt.sourceId,
            examType = attempt.examType,
            titleTe = attempt.title,
            subtitleTe = "సేవ్ చేసిన పరీక్ష సమీక్ష • ${attempt.correctCount}/${attempt.totalQuestions}",
            questions = matchedQuestions,
            selectedIndices = picks,
            correctCount = attempt.correctCount.toInt(),
            wrongCount = attempt.wrongCount.toInt(),
            skippedCount = attempt.skippedCount.toInt(),
            scorePercent = attempt.scorePercent,
            durationSeconds = attempt.durationSeconds.toInt(),
            isTimedOnlineExam = attempt.examType != "LESSON_PRACTICE",
            isSavedHistoryReview = true
        )
    }

    fun clearExamResult() {
        _examResult.value = null
    }

    fun toggleBookmark(question: McqQuestion, lessonTitle: String, currentlyBookmarked: Boolean) {
        if (isCloudSyncEnabled && progressRepo != null) {
            viewModelScope.launch {
                val res = progressRepo.toggleBookmark(
                    question = question,
                    lessonTitle = lessonTitle,
                    isCurrentlyBookmarked = currentlyBookmarked
                )
                if (res.isSuccess) {
                    val added = res.getOrDefault(false)
                    _statusMessage.value = if (added) {
                        "ప్రశ్న బుక్‌మార్క్ చేయబడింది"
                    } else {
                        "బుక్‌మార్క్ తొలగించబడింది"
                    }
                } else {
                    _statusMessage.value = "బుక్‌మార్క్ అప్‌డేట్ విఫలమైంది"
                }
            }
        } else {
            _offlineBookmarks.update { existing ->
                if (currentlyBookmarked) {
                    _statusMessage.value = "బుక్‌మార్క్ తొలగించబడింది"
                    existing.filterNot { it.questionId == question.id }
                } else {
                    _statusMessage.value = "ప్రశ్న బుక్‌మార్క్ చేయబడింది (సెషన్ సేవ్)"
                    val newBm = Bookmark(
                        id = question.id,
                        userId = "offline",
                        questionId = question.id,
                        lessonTitle = lessonTitle,
                        questionText = question.questionTe,
                        options = question.options,
                        correctIndex = question.correctIndex.toLong(),
                        explanation = question.explanationTe,
                        examTag = question.examTag
                    )
                    listOf(newBm) + existing.filterNot { it.questionId == question.id }
                }
            }
        }
    }

    fun deleteBookmark(bookmark: Bookmark) {
        val question = McqQuestion(
            id = bookmark.questionId,
            questionTe = bookmark.questionText,
            options = bookmark.options,
            correctIndex = bookmark.correctIndex.toInt(),
            explanationTe = bookmark.explanation,
            examTag = bookmark.examTag
        )
        toggleBookmark(question, bookmark.lessonTitle, currentlyBookmarked = true)
    }

    fun markTextbookCompleted(lesson: TextbookLesson, completed: Boolean) {
        if (isCloudSyncEnabled && progressRepo != null) {
            viewModelScope.launch {
                val existing = (lessonProgressState.value as? UiState.Success)
                    ?.data
                    ?.firstOrNull { it.lessonId == lesson.id }
                val res = progressRepo.updateLessonProgress(
                    lessonId = lesson.id,
                    className = lesson.classNameTe,
                    lessonTitle = lesson.titleTe,
                    textbookCompleted = completed,
                    existing = existing
                )
                if (res.isSuccess) {
                    _statusMessage.value = if (completed) {
                        "పాఠ్యపుస్తకం పూర్తయినట్లు సేవ్ అయింది"
                    } else {
                        "పాఠ్యపుస్తక స్థితి అప్‌డేట్ అయింది"
                    }
                }
            }
        } else {
            updateOfflineLessonProgress(lesson, textbookCompleted = completed)
            _statusMessage.value = if (completed) {
                "పాఠ్యపుస్తకం పూర్తయినట్లు గుర్తించబడింది"
            } else {
                "పాఠ్యపుస్తక స్థితి అప్‌డేట్ అయింది"
            }
        }
    }

    fun markBitsReviewed(lesson: TextbookLesson, reviewed: Boolean) {
        if (isCloudSyncEnabled && progressRepo != null) {
            viewModelScope.launch {
                val existing = (lessonProgressState.value as? UiState.Success)
                    ?.data
                    ?.firstOrNull { it.lessonId == lesson.id }
                val res = progressRepo.updateLessonProgress(
                    lessonId = lesson.id,
                    className = lesson.classNameTe,
                    lessonTitle = lesson.titleTe,
                    bitsReviewed = reviewed,
                    existing = existing
                )
                if (res.isSuccess && reviewed) {
                    _statusMessage.value = "40 బిట్స్ రివ్యూ పూర్తయినట్లు సేవ్ అయింది"
                }
            }
        } else {
            updateOfflineLessonProgress(lesson, bitsReviewed = reviewed)
            if (reviewed) {
                _statusMessage.value = "40 బిట్స్ రివ్యూ పూర్తయినట్లు గుర్తించబడింది"
            }
        }
    }

    private fun updateOfflineLessonProgress(
        lesson: TextbookLesson,
        textbookCompleted: Boolean? = null,
        bitsReviewed: Boolean? = null,
        practiceScore: Int? = null
    ) {
        _offlineProgress.update { list ->
            val existing = list.firstOrNull { it.lessonId == lesson.id }
            val updated = LessonProgress(
                id = lesson.id,
                userId = "offline",
                lessonId = lesson.id,
                className = lesson.classNameTe,
                lessonTitle = lesson.titleTe,
                textbookCompleted = textbookCompleted ?: (existing?.textbookCompleted ?: false),
                bitsReviewed = bitsReviewed ?: (existing?.bitsReviewed ?: false),
                bestPracticeScore = maxOf(
                    (existing?.bestPracticeScore ?: 0L).toInt(),
                    practiceScore ?: 0
                ).toLong()
            )
            list.filterNot { it.lessonId == lesson.id } + updated
        }
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
