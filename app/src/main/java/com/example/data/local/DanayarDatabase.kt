package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "guest_profile")
data class GuestProfileEntity(
    @PrimaryKey val id: String = "local_guest",
    val displayName: String,
    val grade: Int,
    val academicTrack: String,
    val selectedSubjectsCsv: String,
    val dailyGoalMinutes: Int,
    val learningStyle: String,
    val xp: Long,
    val streakDays: Long,
    val diamonds: Long,
    val weeklyXp: Long,
    val dailyAiQuestionsUsed: Long,
    val dailyRewardedAdsUsed: Long,
    val onboardingCompleted: Boolean,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_lesson_progress")
data class LocalLessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val subjectId: String,
    val chapterId: String,
    val status: String,
    val bestScorePercent: Int,
    val xpEarned: Int,
    val mistakesCount: Int,
    val updatedAtMillis: Long
)

@Entity(tableName = "downloaded_lessons")
data class DownloadedLessonEntity(
    @PrimaryKey val lessonId: String,
    val subjectId: String,
    val titleFa: String,
    val cachedContentSummary: String,
    val downloadedAtMillis: Long
)

@Entity(tableName = "local_exam_attempts")
data class LocalExamAttemptEntity(
    @PrimaryKey val attemptId: String,
    val examId: String,
    val examTitle: String,
    val examType: String,
    val subjectId: String,
    val grade: Int,
    val scorePercent: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val durationSeconds: Int,
    val weakTopicsCsv: String,
    val createdAtMillis: Long
)

@Entity(tableName = "flashcard_mastery")
data class FlashcardMasteryEntity(
    @PrimaryKey val flashcardId: String,
    val confidenceLevel: Int, // 1=Hard, 2=Medium, 3=Mastered
    val lastReviewedMillis: Long
)

@Entity(tableName = "purchase_records")
data class PurchaseRecordEntity(
    @PrimaryKey val recordId: String,
    val itemId: String,
    val itemTitle: String,
    val provider: String,
    val verificationState: String,
    val createdAtMillis: Long
)

@Entity(tableName = "paused_diagnostic_sessions")
data class PausedDiagnosticSessionEntity(
    @PrimaryKey val sessionId: String,
    val grade: Int,
    val trackId: String,
    val mode: String,
    val subjectIdsCsv: String,
    val titleFa: String,
    val sessionJson: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "diagnostic_attempts")
data class DiagnosticAttemptEntity(
    @PrimaryKey val attemptId: String,
    val mode: String,
    val grade: Int,
    val trackId: String,
    val subjectIdsCsv: String,
    val titleFa: String,
    val scorePercent: Int,
    val totalQuestions: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val unansweredCount: Int,
    val durationSeconds: Int,
    val masteryLevel: String,
    val reportJson: String,
    val createdAtMillis: Long
)

@Entity(tableName = "diagnostic_recommendations")
data class DiagnosticRecommendationEntity(
    @PrimaryKey val id: String,
    val attemptId: String,
    val subjectId: String,
    val chapterId: String,
    val lessonId: String,
    val topicFa: String,
    val classification: String,
    val priority: Int,
    val actionType: String,
    val reasonFa: String,
    val completed: Boolean,
    val updatedAtMillis: Long
)

@Dao
interface DanayarDao {
    @Query("SELECT * FROM guest_profile WHERE id = 'local_guest' LIMIT 1")
    fun observeGuestProfile(): Flow<GuestProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGuestProfile(profile: GuestProfileEntity)

    @Query("SELECT * FROM local_lesson_progress")
    fun observeAllLessonProgress(): Flow<List<LocalLessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonProgress(progress: LocalLessonProgressEntity)

    @Query("SELECT * FROM downloaded_lessons")
    fun observeDownloadedLessons(): Flow<List<DownloadedLessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownloadedLesson(lesson: DownloadedLessonEntity)

    @Query("DELETE FROM downloaded_lessons WHERE lessonId = :lessonId")
    suspend fun removeDownloadedLesson(lessonId: String)

    @Query("SELECT * FROM local_exam_attempts ORDER BY createdAtMillis DESC")
    fun observeExamAttempts(): Flow<List<LocalExamAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamAttempt(attempt: LocalExamAttemptEntity)

    @Query("SELECT * FROM flashcard_mastery")
    fun observeFlashcardMastery(): Flow<List<FlashcardMasteryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcardMastery(entity: FlashcardMasteryEntity)

    @Query("SELECT * FROM purchase_records ORDER BY createdAtMillis DESC")
    fun observePurchaseRecords(): Flow<List<PurchaseRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseRecord(record: PurchaseRecordEntity)

    @Query("SELECT * FROM paused_diagnostic_sessions ORDER BY updatedAtMillis DESC")
    fun observePausedDiagnosticSessions(): Flow<List<PausedDiagnosticSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPausedDiagnosticSession(session: PausedDiagnosticSessionEntity)

    @Query("DELETE FROM paused_diagnostic_sessions WHERE sessionId = :sessionId")
    suspend fun deletePausedDiagnosticSession(sessionId: String)

    @Query("SELECT * FROM diagnostic_attempts ORDER BY createdAtMillis DESC")
    fun observeDiagnosticAttempts(): Flow<List<DiagnosticAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiagnosticAttempt(attempt: DiagnosticAttemptEntity)

    @Query("SELECT * FROM diagnostic_recommendations ORDER BY priority ASC, updatedAtMillis DESC")
    fun observeDiagnosticRecommendations(): Flow<List<DiagnosticRecommendationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiagnosticRecommendations(items: List<DiagnosticRecommendationEntity>)

    @Query("UPDATE diagnostic_recommendations SET completed = :completed, updatedAtMillis = :updatedAtMillis WHERE lessonId = :lessonId")
    suspend fun markRecommendationsCompletedForLesson(lessonId: String, completed: Boolean, updatedAtMillis: Long)
}

@Database(
    entities = [
        GuestProfileEntity::class,
        LocalLessonProgressEntity::class,
        DownloadedLessonEntity::class,
        LocalExamAttemptEntity::class,
        FlashcardMasteryEntity::class,
        PurchaseRecordEntity::class,
        PausedDiagnosticSessionEntity::class,
        DiagnosticAttemptEntity::class,
        DiagnosticRecommendationEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class DanayarDatabase : RoomDatabase() {
    abstract fun danayarDao(): DanayarDao

    companion object {
        @Volatile
        private var INSTANCE: DanayarDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS paused_diagnostic_sessions (
                        sessionId TEXT NOT NULL PRIMARY KEY,
                        grade INTEGER NOT NULL,
                        trackId TEXT NOT NULL,
                        mode TEXT NOT NULL,
                        subjectIdsCsv TEXT NOT NULL,
                        titleFa TEXT NOT NULL,
                        sessionJson TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS diagnostic_attempts (
                        attemptId TEXT NOT NULL PRIMARY KEY,
                        mode TEXT NOT NULL,
                        grade INTEGER NOT NULL,
                        trackId TEXT NOT NULL,
                        subjectIdsCsv TEXT NOT NULL,
                        titleFa TEXT NOT NULL,
                        scorePercent INTEGER NOT NULL,
                        totalQuestions INTEGER NOT NULL,
                        correctCount INTEGER NOT NULL,
                        incorrectCount INTEGER NOT NULL,
                        unansweredCount INTEGER NOT NULL,
                        durationSeconds INTEGER NOT NULL,
                        masteryLevel TEXT NOT NULL,
                        reportJson TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS diagnostic_recommendations (
                        id TEXT NOT NULL PRIMARY KEY,
                        attemptId TEXT NOT NULL,
                        subjectId TEXT NOT NULL,
                        chapterId TEXT NOT NULL,
                        lessonId TEXT NOT NULL,
                        topicFa TEXT NOT NULL,
                        classification TEXT NOT NULL,
                        priority INTEGER NOT NULL,
                        actionType TEXT NOT NULL,
                        reasonFa TEXT NOT NULL,
                        completed INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): DanayarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DanayarDatabase::class.java,
                    "danayar_offline_cache.db"
                ).addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
