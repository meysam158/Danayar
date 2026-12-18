package com.example.core

enum class ContentVerificationStatus(val persianLabel: String) {
    VERIFIED_TEXTBOOK("تأییدشده از متن کتاب درسی"),
    AUTHORED_PRACTICE("تمرین هم‌تراز با کتاب درسی"),
    PENDING_EXPERT_REVIEW("نیازمند بررسی کارشناس آموزشی"),
    INCOMPLETE_COVERAGE("پوشش ناقص / در حال تکمیل")
}

enum class SourceRightsStatus(val persianLabel: String) {
    PUBLIC_REFERENCE_INDEXED("ارجاع صفحه‌محور به منبع رسمی"),
    LICENSED_DISPLAY("مجوز نمایش آموزشی ثبت‌شده"),
    PENDING_CLEARANCE("در انتظار بررسی مجوز بازنشر")
}

data class TextbookSource(
    val bookId: String,
    val bookCode: String,
    val title: String,
    val grade: Int,
    val trackId: String,
    val subjectId: String,
    val academicYear: String,
    val editionYear: String,
    val publisherName: String,
    val officialUrl: String,
    val oerpReferenceUrl: String,
    val sha256Checksum: String,
    val totalPages: Int,
    val processedPages: Int,
    val totalChapters: Int,
    val coveredChapters: Int,
    val extractedDiagramsCount: Int,
    val extractedTablesCount: Int,
    val verifiedAnswerKeysCount: Int,
    val pendingReviewItemsCount: Int,
    val rightsStatus: SourceRightsStatus,
    val missingSectionsNote: String? = null
) {
    val pageCoveragePercent: Int
        get() = when {
            totalPages <= 0 -> 0
            isComplete -> 100
            else -> ((processedPages * 100) / totalPages).coerceIn(0, 99)
        }

    val isComplete: Boolean
        get() = totalPages > 0 && processedPages >= totalPages &&
            coveredChapters >= totalChapters && pendingReviewItemsCount == 0
}

data class GradeCoverageStat(
    val grade: Int,
    val booksCount: Int,
    val completeBooksCount: Int,
    val totalChaptersIdentified: Int,
    val populatedChaptersCount: Int,
    val completeChaptersCount: Int = 0,
    val totalLessonsCount: Int,
    val completeLessonsCount: Int = 0,
    val lessonsUnderTenQuestionsCount: Int = 0,
    val lessonsAwaitingReviewCount: Int = 0,
    val verifiedQuestionsCount: Int,
    val authoredQuestionsCount: Int,
    val pendingReviewItemsCount: Int,
    val totalPages: Int,
    val processedPages: Int
) {
    val coveragePercent: Int
        get() = when {
            totalPages <= 0 -> 0
            booksCount > 0 && completeBooksCount == booksCount &&
                completeLessonsCount == totalLessonsCount && pendingReviewItemsCount == 0 -> 100
            else -> ((processedPages * 100) / totalPages).coerceIn(0, 99)
        }

    val lessonCompletionPercent: Int
        get() = if (totalLessonsCount <= 0) 0
        else if (completeLessonsCount == totalLessonsCount && lessonsAwaitingReviewCount == 0) 100
        else ((completeLessonsCount * 100) / totalLessonsCount).coerceIn(0, 99)
}

data class CoverageSummaryStats(
    val totalBooksDiscovered: Int,
    val totalGradesCount: Int = 6,
    val totalSubjectsCount: Int = totalBooksDiscovered,
    val completeBooksCount: Int,
    val totalChaptersIdentified: Int,
    val populatedChaptersCount: Int,
    val completeChaptersCount: Int = 0,
    val totalLessonsCount: Int,
    val completeLessonsCount: Int = 0,
    val lessonsUnderTenQuestionsCount: Int = 0,
    val lessonsAwaitingReviewCount: Int = 0,
    val totalPagesCataloged: Int,
    val processedPagesTotal: Int,
    val verifiedTextbookQuestionsCount: Int,
    val authoredPracticeQuestionsCount: Int,
    val pendingReviewItemsTotal: Int,
    val missingTextbookTitles: List<String> = emptyList(),
    val incompleteLessonSummaries: List<String> = emptyList(),
    val perGradeStats: List<GradeCoverageStat>
) {
    val incompleteLessonsCount: Int
        get() = (totalLessonsCount - completeLessonsCount).coerceAtLeast(0)

    val missingPagesTotal: Int
        get() = (totalPagesCataloged - processedPagesTotal).coerceAtLeast(0)

    val totalQuestionsCount: Int
        get() = verifiedTextbookQuestionsCount + authoredPracticeQuestionsCount

    val verifiedContentCompletionPercent: Int
        get() = if (totalLessonsCount <= 0) 0
        else if (completeLessonsCount == totalLessonsCount &&
            lessonsUnderTenQuestionsCount == 0 &&
            lessonsAwaitingReviewCount == 0
        ) 100
        else ((completeLessonsCount * 100) / totalLessonsCount).coerceIn(0, 99)

    val overallCoveragePercent: Int
        get() = when {
            totalPagesCataloged <= 0 -> 0
            totalBooksDiscovered > 0 && completeBooksCount == totalBooksDiscovered &&
                incompleteLessonsCount == 0 && pendingReviewItemsTotal == 0 -> 100
            else -> ((processedPagesTotal * 100) / totalPagesCataloged).coerceIn(0, 99)
        }
}

object OfficialSourcesPolicy {
    const val CHAP_BASE_URL = "https://chap.sch.ir/"
    const val OERP_BASE_URL = "https://www.oerp.ir/"
    const val UNVERIFIED_ANSWER_NOTICE =
        "این پاسخ در منابع تأییدشده دانایار پیدا نشد و نیازمند بررسی است."
    const val AUTHORED_EXERCISE_LABEL =
        "تمرین هم‌تراز با کتاب درسی (Textbook-Aligned Practice Question)"
    const val AI_SIMPLIFIED_LABEL =
        "توضیح ساده‌شده هوش مصنوعی بر پایه متن کتاب درسی"
    const val DIRECT_TEXTBOOK_LABEL =
        "محتوای مستقیم کتاب درسی رسمی"
}
