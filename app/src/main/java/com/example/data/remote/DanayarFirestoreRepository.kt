package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.domain.model.AiTutorSessionDoc
import com.example.domain.model.ClassroomDoc
import com.example.domain.model.ExamAttemptDoc
import com.example.domain.model.LessonProgressDoc
import com.example.domain.model.StudentProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DanayarFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("کاربر باید با حساب گوگل وارد شده باشد.")

    fun observeStudentProfile(userId: String): Flow<StudentProfile?> = flow {
        require(userId.isNotBlank()) { "شناسه کاربر نامعتبر است." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        StudentProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveOrUpdateProfile(profile: StudentProfile, isNew: Boolean): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            val safeDisplayName = profile.displayName.trim().ifBlank { "دانش‌آموز دانایار" }.take(80)
            val safeSubjects = profile.selectedSubjects.take(20).map { it.take(64) }
            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeDisplayName,
                    "role" to profile.role,
                    "grade" to profile.grade.coerceIn(7, 12),
                    "academicTrack" to profile.academicTrack,
                    "selectedSubjects" to safeSubjects,
                    "dailyGoalMinutes" to profile.dailyGoalMinutes.coerceIn(5, 300),
                    "learningStyle" to profile.learningStyle,
                    "xp" to profile.xp.coerceAtLeast(0L),
                    "streakDays" to profile.streakDays.coerceAtLeast(0L),
                    "diamonds" to profile.diamonds.coerceAtLeast(0L),
                    "leagueTier" to profile.leagueTier,
                    "weeklyXp" to profile.weeklyXp.coerceAtLeast(0L),
                    "vipPlan" to profile.vipPlan,
                    "dailyAiQuestionsUsed" to profile.dailyAiQuestionsUsed.coerceAtLeast(0L),
                    "dailyRewardedAdsUsed" to profile.dailyRewardedAdsUsed.coerceAtLeast(0L),
                    "parentPinEnabled" to profile.parentPinEnabled,
                    "parentDailyLimitMinutes" to profile.parentDailyLimitMinutes.coerceIn(15L, 480L),
                    "parentSpendingBlocked" to profile.parentSpendingBlocked,
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "displayName" to safeDisplayName,
                    "role" to profile.role,
                    "grade" to profile.grade.coerceIn(7, 12),
                    "academicTrack" to profile.academicTrack,
                    "selectedSubjects" to safeSubjects,
                    "dailyGoalMinutes" to profile.dailyGoalMinutes.coerceIn(5, 300),
                    "learningStyle" to profile.learningStyle,
                    "xp" to profile.xp.coerceAtLeast(0L),
                    "streakDays" to profile.streakDays.coerceAtLeast(0L),
                    "diamonds" to profile.diamonds.coerceAtLeast(0L),
                    "leagueTier" to profile.leagueTier,
                    "weeklyXp" to profile.weeklyXp.coerceAtLeast(0L),
                    "vipPlan" to profile.vipPlan,
                    "dailyAiQuestionsUsed" to profile.dailyAiQuestionsUsed.coerceAtLeast(0L),
                    "dailyRewardedAdsUsed" to profile.dailyRewardedAdsUsed.coerceAtLeast(0L),
                    "parentPinEnabled" to profile.parentPinEnabled,
                    "parentDailyLimitMinutes" to profile.parentDailyLimitMinutes.coerceIn(15L, 480L),
                    "parentSpendingBlocked" to profile.parentSpendingBlocked,
                    "onboardingCompleted" to profile.onboardingCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeLessonProgress(userId: String): Flow<List<LessonProgressDoc>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/lessonProgress"
        emitAll(
            db.collection("users").document(userId).collection("lessonProgress")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        LessonProgressDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertLessonProgress(progress: LessonProgressDoc): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}/lessonProgress/${progress.lessonId}"
        return try {
            val verifiedUid = requireUserId()
            require(progress.lessonId.isNotBlank()) { "شناسه درس خالی است." }
            val docRef = db.collection("users").document(verifiedUid)
                .collection("lessonProgress").document(progress.lessonId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "status" to progress.status,
                        "bestScorePercent" to progress.bestScorePercent.coerceIn(0L, 100L),
                        "xpEarned" to progress.xpEarned.coerceAtLeast(0L),
                        "mistakesCount" to progress.mistakesCount.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to verifiedUid,
                        "lessonId" to progress.lessonId,
                        "subjectId" to progress.subjectId,
                        "chapterId" to progress.chapterId,
                        "status" to progress.status,
                        "bestScorePercent" to progress.bestScorePercent.coerceIn(0L, 100L),
                        "xpEarned" to progress.xpEarned.coerceAtLeast(0L),
                        "mistakesCount" to progress.mistakesCount.coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeExamAttempts(userId: String): Flow<List<ExamAttemptDoc>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/examAttempts"
        emitAll(
            db.collection("users").document(userId).collection("examAttempts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ExamAttemptDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordExamAttempt(attempt: ExamAttemptDoc): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/examAttempts"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("examAttempts").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "examId" to attempt.examId,
                    "examTitle" to attempt.examTitle.take(120),
                    "examType" to attempt.examType,
                    "subjectId" to attempt.subjectId,
                    "grade" to attempt.grade.coerceIn(7L, 12L),
                    "scorePercent" to attempt.scorePercent.coerceIn(0L, 100L),
                    "correctCount" to attempt.correctCount.coerceAtLeast(0L),
                    "totalQuestions" to attempt.totalQuestions.coerceAtLeast(1L),
                    "durationSeconds" to attempt.durationSeconds.coerceAtLeast(0L),
                    "weakTopics" to attempt.weakTopics.take(20).map { it.take(120) },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiTutorSession(session: AiTutorSessionDoc): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/aiTutorSessions"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("aiTutorSessions").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "subjectId" to session.subjectId.ifBlank { "general" },
                    "grade" to session.grade.coerceIn(7L, 12L),
                    "questionText" to session.questionText.take(2000),
                    "answerSummary" to session.answerSummary.take(8000),
                    "sourceVerified" to session.sourceVerified,
                    "sourceReference" to session.sourceReference.take(500),
                    "inputMode" to session.inputMode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeTeacherClassrooms(userId: String): Flow<List<ClassroomDoc>> = flow {
        require(userId.isNotBlank())
        val path = "classrooms"
        emitAll(
            db.collection("classrooms")
                .whereEqualTo("teacherUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ClassroomDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createClassroom(
        teacherName: String,
        title: String,
        grade: Int,
        subjectId: String
    ): Result<String> {
        val path = "classrooms"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "عنوان کلاس نمی‌تواند خالی باشد." }
            val code = "DANA${(1000..9999).random()}"
            val docRef = db.collection("classrooms").document()
            docRef.set(
                mapOf(
                    "teacherUid" to uid,
                    "teacherName" to teacherName.trim().ifBlank { "دبیر دانایار" }.take(80),
                    "title" to cleanTitle,
                    "grade" to grade.coerceIn(7, 12),
                    "subjectId" to subjectId.ifBlank { "math_10" },
                    "inviteCode" to code,
                    "memberUids" to emptyList<String>(),
                    "assignmentCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementAssignmentCount(classroomId: String): Result<Unit> {
        val path = "classrooms/$classroomId"
        return try {
            requireUserId()
            db.collection("classrooms").document(classroomId).update(
                mapOf(
                    "assignmentCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
