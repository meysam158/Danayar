package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val titleFa: String) {
    STUDENT("دانش‌آموز"),
    PARENT("والدین"),
    TEACHER("معلم و مدرس");

    companion object {
        fun fromRaw(raw: String): UserRole = entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class LearningStyle(val titleFa: String, val descriptionFa: String) {
    VISUAL("تصویری و نموداری", "یادگیری با نمودارها، مثال‌های شهودی و خلاصه نکات"),
    STEP_BY_STEP("آموزش گام‌به‌گام", "توضیح دقیق مفاهیم قبل از حل تمرین"),
    PRACTICE_FIRST("تمرین‌محور", "تسلط سریع با حل تست‌ها و تمرین‌های متنوع"),
    BALANCED("ترکیبی متعادل", "ترکیب درس‌نامه کوتاه، مثال و آزمون");

    companion object {
        fun fromRaw(raw: String): LearningStyle =
            entries.firstOrNull { it.name == raw } ?: BALANCED
    }
}

enum class LeagueTier(val titleFa: String, val minWeeklyXp: Int) {
    BRONZE("لیگ برنزی", 0),
    SILVER("لیگ نقره‌ای", 250),
    GOLD("لیگ طلایی", 600),
    SAPPHIRE("لیگ یاقوتی", 1100),
    DIAMOND("لیگ الماس", 1800);

    companion object {
        fun fromRaw(raw: String): LeagueTier = entries.firstOrNull { it.name == raw } ?: BRONZE
        fun forWeeklyXp(xp: Int): LeagueTier =
            entries.lastOrNull { xp >= it.minWeeklyXp } ?: BRONZE
    }
}

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "دانش‌آموز دانایار",
    val role: String = UserRole.STUDENT.name,
    val grade: Int = 10,
    val academicTrack: String = AcademicTrack.MATH_PHYSICS.id,
    val selectedSubjects: List<String> = emptyList(),
    val dailyGoalMinutes: Int = 30,
    val learningStyle: String = LearningStyle.BALANCED.name,
    val xp: Long = 0L,
    val streakDays: Long = 1L,
    val diamonds: Long = 30L,
    val leagueTier: String = LeagueTier.BRONZE.name,
    val weeklyXp: Long = 0L,
    val vipPlan: String = "FREE",
    val dailyAiQuestionsUsed: Long = 0L,
    val dailyRewardedAdsUsed: Long = 0L,
    val parentPinEnabled: Boolean = false,
    val parentDailyLimitMinutes: Long = 90L,
    val parentSpendingBlocked: Boolean = true,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LessonProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lessonId: String = "",
    val subjectId: String = "",
    val chapterId: String = "",
    val status: String = LessonNodeStatus.AVAILABLE.name,
    val bestScorePercent: Long = 0L,
    val xpEarned: Long = 0L,
    val mistakesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamAttemptDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val examId: String = "",
    val examTitle: String = "",
    val examType: String = ExamType.PRACTICE.name,
    val subjectId: String = "",
    val grade: Long = 10L,
    val scorePercent: Long = 0L,
    val correctCount: Long = 0L,
    val totalQuestions: Long = 1L,
    val durationSeconds: Long = 0L,
    val weakTopics: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiTutorSessionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val grade: Long = 10L,
    val questionText: String = "",
    val answerSummary: String = "",
    val sourceVerified: Boolean = false,
    val sourceReference: String = "",
    val inputMode: String = "TEXT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ClassroomDoc(
    @DocumentId val id: String = "",
    val teacherUid: String = "",
    val teacherName: String = "",
    val title: String = "",
    val grade: Long = 10L,
    val subjectId: String = "",
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    val assignmentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DailyMission(
    val id: String,
    val titleFa: String,
    val currentProgress: Int,
    val targetProgress: Int,
    val rewardXp: Int,
    val rewardDiamonds: Int,
    val claimed: Boolean = false
)

data class AchievementBadge(
    val id: String,
    val titleFa: String,
    val descriptionFa: String,
    val tierColorHex: Long,
    val unlocked: Boolean,
    val progressLabel: String
)

data class LeaderboardEntry(
    val rank: Int,
    val displayName: String,
    val gradeLabel: String,
    val weeklyXp: Int,
    val isCurrentUser: Boolean = false
)

data class DanayarNotification(
    val id: String,
    val titleFa: String,
    val bodyFa: String,
    val timeLabelFa: String,
    val category: String,
    val unread: Boolean = true
)
