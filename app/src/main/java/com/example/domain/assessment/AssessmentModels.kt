package com.example.domain.assessment

import com.example.core.ContentVerificationStatus
import com.example.domain.model.ExerciseType
import com.example.domain.model.MatchingPair
import com.squareup.moshi.JsonClass

enum class CognitiveLevel(val titleFa: String) {
    BASIC_KNOWLEDGE("دانش و یادآوری پایه"),
    CONCEPTUAL("درک مفهومی"),
    ANALYTICAL("تحلیل و استدلال"),
    PRACTICAL_APPLICATION("کاربرد عملی"),
    PROBLEM_SOLVING("حل مسئله"),
    CRITICAL_REASONING("تفکر انتقادی و نتیجه‌گیری");

    companion object {
        fun fromRaw(raw: String?): CognitiveLevel =
            entries.firstOrNull { it.name == raw } ?: CONCEPTUAL
    }
}

enum class DiagnosticMode(val titleFa: String) {
    COMPREHENSIVE_TRACK("آزمون تعیین سطح جامع رشته"),
    SUBJECT_DIAGNOSTIC("آزمون تعیین سطح تخصصی درس")
}

enum class DiagnosticEntryStatus(val titleFa: String) {
    NOT_STARTED("شروع‌نشده"),
    SKIPPED("رد شده — مسیر استاندارد"),
    IN_PROGRESS("ناتمام (آماده ادامه)"),
    COMPLETED("تکمیل‌شده")
}

enum class QuestionResponseStatus(val titleFa: String) {
    ANSWERED_CORRECT("پاسخ صحیح"),
    ANSWERED_INCORRECT("پاسخ نادرست"),
    SKIPPED_UNANSWERED("بی‌پاسخ / رد شده")
}

enum class DiagnosisClassification(val titleFa: String) {
    MASTERED("تسلط کافی"),
    CARELESS_MISTAKE("احتمال بی‌دقتی در پاسخ"),
    REAL_GAP("نیازمند آموزش و تثبیت"),
    INSUFFICIENT_DATA("شواهد ناکافی (نیازمند بررسی بیشتر)")
}

enum class MasteryLevel(val titleFa: String, val descriptionFa: String) {
    ADVANCED("پیشرفته", "تسلط بالا بر مفاهیم پایه و سؤالات چالشی — آماده تمرین‌های سطح بالا"),
    PROFICIENT("مسلط", "درک مناسب از اغلب مباحث — تمرکز بر رفع نقاط ضعف جزئی"),
    DEVELOPING("رو به رشد", "آشنایی نسبی با سرفصل‌ها — نیازمند مرور هدفمند و تمرین بیشتر"),
    FOUNDATIONAL("نیازمند تقویت پایه", "نیاز به مرور گام‌به‌گام درس‌نامه‌ها و پیش‌نیازهای اصلی"),
    INCONCLUSIVE("نیازمند داده‌های بیشتر", "تعداد سؤالات پاسخ‌داده‌شده برای تشخیص قطعی کافی نیست")
}

enum class RecommendationActionType(val titleFa: String) {
    REBUILD_FOUNDATION("یادگیری مجدد درس و پیش‌نیاز"),
    CONCEPT_REVIEW("مرور مفهومی و مثال‌های حل‌شده"),
    TARGETED_PRACTICE("تمرین هدفمند برای رفع بی‌دقتی"),
    PREREQUISITE_REFRESHER("مرور پیش‌نیاز فصل"),
    ADVANCE_CHALLENGE("پیشرفت به سطح چالشی")
}

data class DiagnosticQuestion(
    val id: String,
    val grade: Int,
    val trackIds: List<String>,
    val subjectId: String,
    val subjectTitleFa: String,
    val chapterId: String,
    val chapterTitleFa: String,
    val lessonId: String,
    val lessonTitleFa: String,
    val topicFa: String,
    val learningObjective: String,
    val prerequisiteTopic: String? = null,
    val cognitiveLevel: CognitiveLevel,
    val type: ExerciseType,
    val difficulty: Int,
    val promptFa: String,
    val mathExpression: String? = null,
    val diagramDescription: String? = null,
    val audioTranscriptFa: String? = null,
    val options: List<String> = emptyList(),
    val matchingPairs: List<MatchingPair> = emptyList(),
    val orderingItems: List<String> = emptyList(),
    val stepPrompts: List<String> = emptyList(),
    val correctAnswer: String,
    val acceptableAnswers: List<String> = emptyList(),
    val hintFa: String = "",
    val explanationFa: String,
    val sourceReference: String,
    val verificationStatus: ContentVerificationStatus = ContentVerificationStatus.VERIFIED_TEXTBOOK
)

data class DiagnosticSessionConfig(
    val sessionId: String,
    val titleFa: String,
    val mode: DiagnosticMode,
    val grade: Int,
    val trackId: String,
    val subjectIds: List<String>,
    val targetQuestionCount: Int
)

@JsonClass(generateAdapter = true)
data class QuestionResponseRecord(
    val questionId: String,
    val subjectId: String,
    val subjectTitleFa: String,
    val chapterId: String,
    val chapterTitleFa: String,
    val lessonId: String,
    val lessonTitleFa: String,
    val topicFa: String,
    val cognitiveLevel: String,
    val difficulty: Int,
    val promptFa: String,
    val userAnswer: String,
    val correctAnswer: String,
    val status: String,
    val timeSpentSeconds: Int = 0,
    val explanationFa: String = "",
    val sourceReference: String = "",
    val prerequisiteTopic: String? = null
)

@JsonClass(generateAdapter = true)
data class SubjectDiagnosticBreakdown(
    val subjectId: String,
    val subjectTitleFa: String,
    val total: Int,
    val correct: Int,
    val incorrect: Int,
    val unanswered: Int,
    val scorePercent: Int,
    val masteryLabelFa: String
)

@JsonClass(generateAdapter = true)
data class ChapterDiagnosticBreakdown(
    val subjectId: String,
    val chapterId: String,
    val chapterTitleFa: String,
    val total: Int,
    val correct: Int,
    val incorrect: Int,
    val unanswered: Int,
    val scorePercent: Int,
    val classification: String
)

@JsonClass(generateAdapter = true)
data class TopicDiagnosticBreakdown(
    val subjectId: String,
    val chapterId: String,
    val lessonId: String,
    val topicFa: String,
    val total: Int,
    val correct: Int,
    val incorrect: Int,
    val unanswered: Int,
    val scorePercent: Int,
    val classification: String
)

@JsonClass(generateAdapter = true)
data class DifficultyBreakdown(
    val difficulty: Int,
    val labelFa: String,
    val total: Int,
    val correct: Int,
    val incorrect: Int,
    val unanswered: Int,
    val scorePercent: Int
)

@JsonClass(generateAdapter = true)
data class CognitiveBreakdown(
    val cognitiveLevel: String,
    val labelFa: String,
    val total: Int,
    val correct: Int,
    val scorePercent: Int
)

@JsonClass(generateAdapter = true)
data class DiagnosticRecommendation(
    val id: String,
    val attemptId: String,
    val subjectId: String,
    val subjectTitleFa: String,
    val chapterId: String,
    val chapterTitleFa: String,
    val lessonId: String,
    val lessonTitleFa: String,
    val topicFa: String,
    val classification: String,
    val priority: Int,
    val actionType: String,
    val reasonFa: String,
    val targetExerciseCount: Int = 10,
    val completed: Boolean = false,
    val reassessmentLabelFa: String = ""
)

@JsonClass(generateAdapter = true)
data class DiagnosticReport(
    val attemptId: String,
    val titleFa: String,
    val mode: String,
    val grade: Int,
    val trackId: String,
    val subjectIds: List<String>,
    val totalQuestions: Int,
    val answeredCount: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val unansweredCount: Int,
    val scorePercent: Int,
    val answeredAccuracyPercent: Int,
    val durationSeconds: Int,
    val masteryLevel: String,
    val subjectBreakdowns: List<SubjectDiagnosticBreakdown>,
    val chapterBreakdowns: List<ChapterDiagnosticBreakdown>,
    val topicBreakdowns: List<TopicDiagnosticBreakdown>,
    val difficultyBreakdowns: List<DifficultyBreakdown>,
    val cognitiveBreakdowns: List<CognitiveBreakdown>,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val carelessMistakeTopics: List<String>,
    val missingPrerequisites: List<String>,
    val recommendations: List<DiagnosticRecommendation>,
    val questionReviews: List<QuestionResponseRecord>,
    val createdAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class AdaptiveSessionSnapshot(
    val sessionId: String,
    val titleFa: String,
    val mode: String,
    val grade: Int,
    val trackId: String,
    val subjectIds: List<String>,
    val targetQuestionCount: Int,
    val currentDifficulty: Int,
    val consecutiveCorrect: Int,
    val consecutiveIncorrect: Int,
    val askedQuestionIds: List<String>,
    val currentIndex: Int,
    val responses: List<QuestionResponseRecord>,
    val elapsedSeconds: Int,
    val isPaused: Boolean,
    val isCompleted: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

data class PersonalizedPathStep(
    val stepId: String,
    val subjectId: String,
    val subjectTitleFa: String,
    val chapterId: String,
    val chapterTitleFa: String,
    val lessonId: String,
    val lessonTitleFa: String,
    val reasonFa: String,
    val statusBadgeFa: String,
    val isPriorityReview: Boolean,
    val isMasteredTopic: Boolean,
    val exerciseCount: Int
)

data class PersonalizedPlanOverview(
    val isFromDiagnostic: Boolean,
    val headerTitleFa: String,
    val headerSubtitleFa: String,
    val latestReport: DiagnosticReport?,
    val steps: List<PersonalizedPathStep>,
    val masteredTopics: List<String>,
    val reviewTopics: List<String>,
    val nextReassessmentSubjectId: String?
)

data class AttemptComparisonSummary(
    val previousAttemptId: String,
    val latestAttemptId: String,
    val previousScorePercent: Int,
    val latestScorePercent: Int,
    val scoreDelta: Int,
    val improvedSubjects: List<String>,
    val improvedTopics: List<String>,
    val remainingWeakTopics: List<String>,
    val newlyMasteredTopics: List<String>
)
