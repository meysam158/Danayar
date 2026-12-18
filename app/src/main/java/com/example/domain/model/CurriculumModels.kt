package com.example.domain.model

import com.example.core.ContentVerificationStatus
import com.example.core.TextbookSource

enum class AcademicTrack(
    val id: String,
    val titleFa: String,
    val descriptionFa: String,
    val gradesRange: IntRange
) {
    GENERAL("GENERAL", "دوره متوسطه اول (عمومی)", "برنامه درسی رسمی پایه‌های هفتم تا نهم", 7..9),
    MATH_PHYSICS("MATH_PHYSICS", "ریاضی و فیزیک", "شاخه نظری — پایه‌های دهم تا دوازدهم", 10..12),
    EXPERIMENTAL("EXPERIMENTAL", "علوم تجربی", "شاخه نظری — پایه‌های دهم تا دوازدهم", 10..12),
    HUMANITIES("HUMANITIES", "علوم انسانی", "شاخه نظری — پایه‌های دهم تا دوازدهم", 10..12),
    VOCATIONAL("VOCATIONAL", "فنی‌وحرفه‌ای و کاردانش", "دروس پایه و شاخه‌های فنی دارای منبع رسمی", 10..12);

    companion object {
        fun fromId(raw: String): AcademicTrack =
            entries.firstOrNull { it.id == raw } ?: GENERAL
    }
}

enum class LessonNodeStatus(val titleFa: String) {
    LOCKED("قفل‌شده"),
    AVAILABLE("آماده یادگیری"),
    IN_PROGRESS("در حال یادگیری"),
    COMPLETED("تکمیل‌شده"),
    PERFECT("نمره کامل"),
    REVIEW_REQUIRED("نیازمند مرور")
}

enum class ExerciseType(val titleFa: String) {
    MULTIPLE_CHOICE("چندگزینه‌ای"),
    TRUE_FALSE("درست یا نادرست"),
    FILL_BLANK("جای خالی"),
    MATCHING("تطبیقی"),
    ORDERING("مرتب‌سازی"),
    SHORT_ANSWER("پاسخ کوتاه تشریحی"),
    MATH_INPUT("ورودی عددی و فرمول ریاضی"),
    IMAGE_QUESTION("سؤال تصویری / نموداری"),
    AUDIO_EXERCISE("تمرین شنیداری و تلفظ"),
    STEP_BY_STEP("حل گام‌به‌گام مسئله")
}

data class Subject(
    val id: String,
    val titleFa: String,
    val grade: Int,
    val trackIds: List<String>,
    val iconKey: String,
    val accentColorHex: Long,
    val textbookSource: TextbookSource,
    val chapters: List<Chapter>
)

data class DefinitionItem(
    val term: String,
    val definition: String
)

data class Chapter(
    val id: String,
    val subjectId: String,
    val number: Int,
    val titleFa: String,
    val descriptionFa: String,
    val pageRange: String,
    val verificationStatus: ContentVerificationStatus,
    val lessons: List<Lesson>,
    val introductionFa: String = "",
    val topicsList: List<String> = emptyList(),
    val importantDefinitions: List<DefinitionItem> = emptyList(),
    val keyPoints: List<String> = emptyList(),
    val commonMistakes: List<String> = emptyList(),
    val selfAssessmentPrompt: String = "",
    val chapterExamId: String? = null,
    val isContentComplete: Boolean = false
) {
    val totalExercisesCount: Int
        get() = lessons.sumOf { it.exercises.size }

    val verifiedExercisesCount: Int
        get() = lessons.sumOf { lesson ->
            lesson.exercises.count { it.verificationStatus == ContentVerificationStatus.VERIFIED_TEXTBOOK }
        }

    val authoredExercisesCount: Int
        get() = lessons.sumOf { lesson ->
            lesson.exercises.count { it.verificationStatus == ContentVerificationStatus.AUTHORED_PRACTICE }
        }
}

data class TextbookExample(
    val titleFa: String,
    val problemText: String,
    val mathFormula: String? = null,
    val solutionSteps: List<String>,
    val pageNumber: Int
)

data class Lesson(
    val id: String,
    val chapterId: String,
    val subjectId: String,
    val grade: Int,
    val orderIndex: Int,
    val titleFa: String,
    val pageNumber: Int,
    val sectionHeading: String,
    val verificationStatus: ContentVerificationStatus,
    val learningObjectives: List<String>,
    val explanationParagraphs: List<String>,
    val keyFormulas: List<String>,
    val workedExamples: List<TextbookExample>,
    val revisionSummary: String,
    val exercises: List<Exercise>,
    val estimatedMinutes: Int = 10,
    val xpReward: Int = 40,
    val importantDefinitions: List<DefinitionItem> = emptyList(),
    val commonMistakes: List<String> = emptyList(),
    val keyPoints: List<String> = emptyList(),
    val examPreparationNotes: List<String> = emptyList(),
    val diagramNotes: List<String> = emptyList()
)

data class MatchingPair(
    val left: String,
    val right: String
)

data class Exercise(
    val id: String,
    val lessonId: String,
    val type: ExerciseType,
    val difficulty: Int, // 1=Basic, 2=Intermediate, 3=Challenge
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
    val hintFa: String,
    val explanationFa: String,
    val sourceReference: String,
    val verificationStatus: ContentVerificationStatus,
    val distractorExplanations: Map<String, String> = emptyMap()
)

data class Flashcard(
    val id: String,
    val subjectId: String,
    val grade: Int,
    val frontFa: String,
    val mathFront: String? = null,
    val backFa: String,
    val mathBack: String? = null,
    val sourceReference: String,
    val verificationStatus: ContentVerificationStatus
)

enum class ExamType(val titleFa: String) {
    DIAGNOSTIC("آزمون تعیین سطح"),
    CHAPTER("آزمون فصلی"),
    MIDTERM("آزمون میان‌ترم"),
    FINAL("شبیه‌ساز امتحان نهایی"),
    CUMULATIVE("آزمون جامع"),
    PRACTICE("آزمون تمرینی هوشمند")
}

data class ExamDefinition(
    val id: String,
    val titleFa: String,
    val examType: ExamType,
    val subjectId: String,
    val grade: Int,
    val durationMinutes: Int,
    val descriptionFa: String,
    val sourceNote: String,
    val questions: List<Exercise>
)

enum class SearchHitKind(val titleFa: String) {
    SUBJECT("کتاب درسی"),
    CHAPTER("فصل"),
    LESSON("درس"),
    DEFINITION("مفهوم / تعریف")
}

data class CurriculumSearchHit(
    val kind: SearchHitKind,
    val grade: Int,
    val subjectId: String,
    val subjectTitleFa: String,
    val chapterId: String? = null,
    val lessonId: String? = null,
    val titleFa: String,
    val subtitleFa: String,
    val verificationStatus: ContentVerificationStatus
)
