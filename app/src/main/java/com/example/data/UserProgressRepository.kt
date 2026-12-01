package com.example.data

import android.content.Context
import com.example.R
import com.example.model.Bookmark
import com.example.model.ExamAttempt
import com.example.model.LessonProgress
import com.example.model.McqQuestion
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class UserProgressRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        return cleaned.ifBlank { UUID.randomUUID().toString() }
    }

    fun observeExamAttempts(userId: String): Flow<List<ExamAttempt>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/exam_attempts"
        emitAll(
            db.collection("users").document(uid).collection("exam_attempts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ExamAttempt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeBookmarks(userId: String): Flow<List<Bookmark>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Bookmark::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLessonProgress(userId: String): Flow<List<LessonProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/lesson_progress"
        emitAll(
            db.collection("users").document(uid).collection("lesson_progress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LessonProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveExamAttempt(
        examType: String,
        sourceId: String,
        title: String,
        totalQuestions: Int,
        correctCount: Int,
        wrongCount: Int,
        skippedCount: Int,
        scorePercent: Double,
        durationSeconds: Int,
        selectedIndices: List<Int>
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/exam_attempts"
        return try {
            val uid = requireUserId()
            require(examType in listOf("LESSON_PRACTICE", "MODEL_PAPER", "PREVIOUS_PAPER"))
            val safeTotal = totalQuestions.coerceIn(1, 200)
            val safeDuration = durationSeconds.coerceIn(0, 36000)
            val attemptId = "att_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
            val docRef = db.collection("users").document(uid).collection("exam_attempts").document(attemptId)
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "examType" to examType,
                "sourceId" to sanitizeDocId(sourceId),
                "title" to title.trim().take(200).ifEmpty { "AP TET/DSC Exam" },
                "totalQuestions" to safeTotal.toLong(),
                "correctCount" to correctCount.coerceIn(0, safeTotal).toLong(),
                "wrongCount" to wrongCount.coerceIn(0, safeTotal).toLong(),
                "skippedCount" to skippedCount.coerceIn(0, safeTotal).toLong(),
                "scorePercent" to scorePercent.coerceIn(0.0, 100.0),
                "durationSeconds" to safeDuration.toLong(),
                "selectedIndices" to selectedIndices.take(200).map { it.toLong() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(attemptId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(
        question: McqQuestion,
        lessonTitle: String,
        isCurrentlyBookmarked: Boolean
    ): Result<Boolean> {
        val safeId = sanitizeDocId(question.id)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(safeId)
            docPath = docRef.path
            if (isCurrentlyBookmarked) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val paddedOptions = if (question.options.size == 4) {
                    question.options.map { it.take(240) }
                } else {
                    (question.options + List(4) { "-" }).take(4)
                }
                val payload = mapOf(
                    "userId" to uid,
                    "questionId" to safeId,
                    "lessonTitle" to lessonTitle.trim().take(200).ifEmpty { "AP Social" },
                    "questionText" to question.questionTe.trim().take(1000).ifEmpty { "-" },
                    "options" to paddedOptions,
                    "correctIndex" to question.correctIndex.coerceIn(0, 3).toLong(),
                    "explanation" to question.explanationTe.trim().take(1000),
                    "examTag" to question.examTag.trim().take(40).ifEmpty { "AP TET" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isCurrentlyBookmarked) OperationType.DELETE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun updateLessonProgress(
        lessonId: String,
        className: String,
        lessonTitle: String,
        textbookCompleted: Boolean? = null,
        bitsReviewed: Boolean? = null,
        practiceScore: Int? = null,
        existing: LessonProgress? = null
    ): Result<Unit> {
        val safeId = sanitizeDocId(lessonId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lesson_progress/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("lesson_progress").document(safeId)
            docPath = docRef.path

            val existingSnapshot = if (existing == null) docRef.get().await() else null
            val docExists = existing != null || (existingSnapshot?.exists() == true)

            val prevTextbook = existing?.textbookCompleted
                ?: (existingSnapshot?.getBoolean("textbookCompleted") ?: false)
            val prevBits = existing?.bitsReviewed
                ?: (existingSnapshot?.getBoolean("bitsReviewed") ?: false)
            val prevBest = existing?.bestPracticeScore?.toInt()
                ?: ((existingSnapshot?.get("bestPracticeScore") as? Number)?.toInt() ?: 0)

            val newTextbook = textbookCompleted ?: prevTextbook
            val newBits = bitsReviewed ?: prevBits
            val newBest = maxOf(prevBest, practiceScore ?: 0).coerceIn(0, 200)

            if (!docExists) {
                val payload = mapOf(
                    "userId" to uid,
                    "lessonId" to safeId,
                    "className" to className.trim().take(100).ifEmpty { "Class" },
                    "lessonTitle" to lessonTitle.trim().take(200).ifEmpty { "Lesson" },
                    "textbookCompleted" to newTextbook,
                    "bitsReviewed" to newBits,
                    "bestPracticeScore" to newBest.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "textbookCompleted" to newTextbook,
                        "bitsReviewed" to newBits,
                        "bestPracticeScore" to newBest.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existing == null) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }
}
