package com.example.core

import com.example.domain.model.Chapter
import com.example.domain.model.Exercise
import com.example.domain.model.ExerciseType
import com.example.domain.model.Lesson
import com.example.domain.model.Subject

data class LessonValidationReport(
    val lessonId: String,
    val lessonTitleFa: String,
    val chapterId: String,
    val subjectId: String,
    val grade: Int,
    val hasCompleteExplanation: Boolean,
    val hasRelevantConcepts: Boolean,
    val hasWorkedExamples: Boolean,
    val hasMinimumTenQuestions: Boolean,
    val allAnswersAvailable: Boolean,
    val allExplanationsValid: Boolean,
    val questionsNonRepetitive: Boolean,
    val linkedToCorrectChapter: Boolean,
    val hasSourceReferences: Boolean,
    val hasSummaryAndExamNotes: Boolean,
    val passedVerification: Boolean,
    val questionCount: Int,
    val verifiedQuestionCount: Int,
    val alignedPracticeCount: Int,
    val missingRequirements: List<String>
) {
    val isComplete: Boolean
        get() = missingRequirements.isEmpty() && passedVerification
}

data class ChapterValidationReport(
    val chapterId: String,
    val subjectId: String,
    val chapterTitleFa: String,
    val totalLessonsCount: Int,
    val completeLessonsCount: Int,
    val lessonReports: List<LessonValidationReport>
) {
    val isComplete: Boolean
        get() = totalLessonsCount > 0 && completeLessonsCount == totalLessonsCount
}

data class SubjectValidationReport(
    val subjectId: String,
    val subjectTitleFa: String,
    val grade: Int,
    val totalChaptersCount: Int,
    val completeChaptersCount: Int,
    val totalLessonsCount: Int,
    val completeLessonsCount: Int,
    val lessonsUnderTenQuestionsCount: Int,
    val lessonsAwaitingReviewCount: Int,
    val chapterReports: List<ChapterValidationReport>
) {
    val isComplete: Boolean
        get() = totalChaptersCount > 0 && completeChaptersCount == totalChaptersCount &&
            lessonsAwaitingReviewCount == 0
}

object LessonCompletenessValidator {

    const val MIN_EXPLANATION_CHARS = 180
    const val MIN_EXPLANATION_PARAGRAPHS = 2
    const val MIN_QUESTIONS_PER_LESSON = 10
    const val MIN_QUESTION_EXPLANATION_CHARS = 15
    const val MIN_REVISION_SUMMARY_CHARS = 30

    fun validateLesson(
        lesson: Lesson,
        parentChapter: Chapter,
        parentSubject: Subject
    ): LessonValidationReport {
        val missing = mutableListOf<String>()

        val explanationTextLen = lesson.explanationParagraphs.sumOf { it.trim().length }
        val hasCompleteExplanation =
            lesson.explanationParagraphs.size >= MIN_EXPLANATION_PARAGRAPHS &&
                explanationTextLen >= MIN_EXPLANATION_CHARS
        if (!hasCompleteExplanation) {
            missing += "شرح کامل آموزشی درس (حداقل ۲ بند تحلیلی)"
        }

        val hasRelevantConcepts =
            lesson.learningObjectives.isNotEmpty() &&
                (lesson.importantDefinitions.isNotEmpty() || lesson.keyPoints.isNotEmpty())
        if (!hasRelevantConcepts) {
            missing += "تعاریف، اهداف یادگیری و مفاهیم کلیدی"
        }

        val hasWorkedExamples =
            lesson.workedExamples.isNotEmpty() &&
                lesson.workedExamples.all { ex ->
                    ex.titleFa.isNotBlank() &&
                        ex.problemText.isNotBlank() &&
                        ex.solutionSteps.size >= 2
                }
        if (!hasWorkedExamples) {
            missing += "مثال حل‌شده با راه‌حل گام‌به‌گام"
        }

        val hasMinimumTenQuestions = lesson.exercises.size >= MIN_QUESTIONS_PER_LESSON
        if (!hasMinimumTenQuestions) {
            missing += "حداقل ۱۰ پرسش تمرینی معتبر (فعلی: ${lesson.exercises.size})"
        }

        val allAnswersAvailable =
            lesson.exercises.isNotEmpty() &&
                lesson.exercises.all { isExerciseAnswerValid(it) }
        if (!allAnswersAvailable) {
            missing += "پاسخ صحیح تأییدشده برای همه پرسش‌ها"
        }

        val allExplanationsValid =
            lesson.exercises.isNotEmpty() &&
                lesson.exercises.all { it.explanationFa.trim().length >= MIN_QUESTION_EXPLANATION_CHARS }
        if (!allExplanationsValid) {
            missing += "توضیح تشریحی کامل برای پاسخ همه سؤالات"
        }

        val normalizedPrompts = lesson.exercises.map {
            PersianUtils.normalizePersianText(it.promptFa).trim().lowercase()
        }
        val distinctIds = lesson.exercises.map { it.id }.toSet()
        val questionsNonRepetitive =
            lesson.exercises.isNotEmpty() &&
                normalizedPrompts.toSet().size == lesson.exercises.size &&
                distinctIds.size == lesson.exercises.size
        if (!questionsNonRepetitive) {
            missing += "سؤالات غیرتکراری با شناسه یکتا"
        }

        val linkedToCorrectChapter =
            lesson.chapterId == parentChapter.id &&
                lesson.subjectId == parentSubject.id &&
                lesson.grade == parentSubject.grade &&
                lesson.pageNumber > 0
        if (!linkedToCorrectChapter) {
            missing += "اتصال دقیق به فصل، کتاب درسی و شماره صفحه"
        }

        val hasSourceReferences =
            lesson.sectionHeading.isNotBlank() &&
                parentSubject.textbookSource.officialUrl.isNotBlank() &&
                lesson.exercises.all { it.sourceReference.isNotBlank() }
        if (!hasSourceReferences) {
            missing += "ارجاع معتبر به منبع رسمی کتاب درسی"
        }

        val hasSummaryAndExamNotes =
            lesson.revisionSummary.trim().length >= MIN_REVISION_SUMMARY_CHARS &&
                lesson.examPreparationNotes.isNotEmpty()
        if (!hasSummaryAndExamNotes) {
            missing += "خلاصه درس و نکات آمادگی امتحان"
        }

        val passedVerification =
            lesson.verificationStatus != ContentVerificationStatus.PENDING_EXPERT_REVIEW &&
                lesson.verificationStatus != ContentVerificationStatus.INCOMPLETE_COVERAGE &&
                lesson.exercises.none {
                    it.verificationStatus == ContentVerificationStatus.PENDING_EXPERT_REVIEW ||
                        it.verificationStatus == ContentVerificationStatus.INCOMPLETE_COVERAGE
                }
        if (!passedVerification) {
            missing += "تأیید نهایی کیفیت علمی و محتوایی"
        }

        val verifiedCount = lesson.exercises.count {
            it.verificationStatus == ContentVerificationStatus.VERIFIED_TEXTBOOK
        }
        val alignedCount = lesson.exercises.count {
            it.verificationStatus == ContentVerificationStatus.AUTHORED_PRACTICE
        }

        return LessonValidationReport(
            lessonId = lesson.id,
            lessonTitleFa = lesson.titleFa,
            chapterId = parentChapter.id,
            subjectId = parentSubject.id,
            grade = parentSubject.grade,
            hasCompleteExplanation = hasCompleteExplanation,
            hasRelevantConcepts = hasRelevantConcepts,
            hasWorkedExamples = hasWorkedExamples,
            hasMinimumTenQuestions = hasMinimumTenQuestions,
            allAnswersAvailable = allAnswersAvailable,
            allExplanationsValid = allExplanationsValid,
            questionsNonRepetitive = questionsNonRepetitive,
            linkedToCorrectChapter = linkedToCorrectChapter,
            hasSourceReferences = hasSourceReferences,
            hasSummaryAndExamNotes = hasSummaryAndExamNotes,
            passedVerification = passedVerification,
            questionCount = lesson.exercises.size,
            verifiedQuestionCount = verifiedCount,
            alignedPracticeCount = alignedCount,
            missingRequirements = missing
        )
    }

    private fun isExerciseAnswerValid(ex: Exercise): Boolean {
        if (ex.correctAnswer.isBlank()) return false
        return when (ex.type) {
            ExerciseType.MULTIPLE_CHOICE,
            ExerciseType.TRUE_FALSE,
            ExerciseType.AUDIO_EXERCISE -> ex.options.size >= 2 && ex.correctAnswer in ex.options
            ExerciseType.FILL_BLANK -> ex.options.isEmpty() || ex.correctAnswer in ex.options
            ExerciseType.MATCHING -> ex.matchingPairs.size >= 2
            ExerciseType.ORDERING -> ex.orderingItems.size >= 2
            ExerciseType.MATH_INPUT -> MathExpressionValidator.validateSyntax(ex.correctAnswer).isValid
            ExerciseType.SHORT_ANSWER,
            ExerciseType.IMAGE_QUESTION,
            ExerciseType.STEP_BY_STEP -> true
        }
    }

    fun validateChapter(chapter: Chapter, parentSubject: Subject): ChapterValidationReport {
        val reports = chapter.lessons.map { validateLesson(it, chapter, parentSubject) }
        return ChapterValidationReport(
            chapterId = chapter.id,
            subjectId = parentSubject.id,
            chapterTitleFa = chapter.titleFa,
            totalLessonsCount = reports.size,
            completeLessonsCount = reports.count { it.isComplete },
            lessonReports = reports
        )
    }

    fun validateSubject(subject: Subject): SubjectValidationReport {
        val chReports = subject.chapters.map { validateChapter(it, subject) }
        val allLessons = chReports.flatMap { it.lessonReports }
        return SubjectValidationReport(
            subjectId = subject.id,
            subjectTitleFa = subject.titleFa,
            grade = subject.grade,
            totalChaptersCount = chReports.size,
            completeChaptersCount = chReports.count { it.isComplete },
            totalLessonsCount = allLessons.size,
            completeLessonsCount = allLessons.count { it.isComplete },
            lessonsUnderTenQuestionsCount = allLessons.count { !it.hasMinimumTenQuestions },
            lessonsAwaitingReviewCount = allLessons.count { !it.passedVerification },
            chapterReports = chReports
        )
    }

    fun buildCoverageSummaryStats(subjects: List<Subject>): CoverageSummaryStats {
        val subjectReports = subjects.map { it to validateSubject(it) }
        val perGrade = (7..12).map { grade ->
            val scoped = subjectReports.filter { it.first.grade == grade }
            val gs = scoped.map { it.first }
            val reps = scoped.map { it.second }
            val chaptersAll = gs.flatMap { it.chapters }
            val lessonsAll = chaptersAll.flatMap { it.lessons }
            val exercisesAll = lessonsAll.flatMap { it.exercises }
            val completeBooks = scoped.count { (subj, rep) ->
                subj.textbookSource.isComplete && rep.isComplete
            }
            GradeCoverageStat(
                grade = grade,
                booksCount = gs.size,
                completeBooksCount = completeBooks,
                totalChaptersIdentified = gs.sumOf { it.textbookSource.totalChapters },
                populatedChaptersCount = chaptersAll.count { it.lessons.isNotEmpty() },
                completeChaptersCount = reps.sumOf { it.completeChaptersCount },
                totalLessonsCount = lessonsAll.size,
                completeLessonsCount = reps.sumOf { it.completeLessonsCount },
                lessonsUnderTenQuestionsCount = reps.sumOf { it.lessonsUnderTenQuestionsCount },
                lessonsAwaitingReviewCount = reps.sumOf { it.lessonsAwaitingReviewCount },
                verifiedQuestionsCount = exercisesAll.count {
                    it.verificationStatus == ContentVerificationStatus.VERIFIED_TEXTBOOK
                },
                authoredQuestionsCount = exercisesAll.count {
                    it.verificationStatus == ContentVerificationStatus.AUTHORED_PRACTICE
                },
                pendingReviewItemsCount = gs.sumOf { it.textbookSource.pendingReviewItemsCount },
                totalPages = gs.sumOf { it.textbookSource.totalPages },
                processedPages = gs.sumOf { it.textbookSource.processedPages }
            )
        }

        val allLessonReports = subjectReports.flatMap { it.second.chapterReports }.flatMap { it.lessonReports }
        val incompleteLessonSummaries = allLessonReports
            .filter { !it.isComplete }
            .take(25)
            .map { "${it.lessonTitleFa} (پایه ${PersianUtils.toPersianInt(it.grade)}): ${it.missingRequirements.firstOrNull().orEmpty()}" }

        val missingTextbookTitles = subjects
            .filter { !it.textbookSource.isComplete || !it.textbookSource.missingSectionsNote.isNullOrBlank() }
            .take(20)
            .map { "${it.titleFa}: ${it.textbookSource.missingSectionsNote ?: "پوشش ${PersianUtils.toPersianPercent(it.textbookSource.pageCoveragePercent)}"}" }

        return CoverageSummaryStats(
            totalBooksDiscovered = subjects.size,
            totalGradesCount = (7..12).count { g -> subjects.any { it.grade == g } },
            totalSubjectsCount = subjects.size,
            completeBooksCount = perGrade.sumOf { it.completeBooksCount },
            totalChaptersIdentified = perGrade.sumOf { it.totalChaptersIdentified },
            populatedChaptersCount = perGrade.sumOf { it.populatedChaptersCount },
            completeChaptersCount = perGrade.sumOf { it.completeChaptersCount },
            totalLessonsCount = perGrade.sumOf { it.totalLessonsCount },
            completeLessonsCount = perGrade.sumOf { it.completeLessonsCount },
            lessonsUnderTenQuestionsCount = perGrade.sumOf { it.lessonsUnderTenQuestionsCount },
            lessonsAwaitingReviewCount = perGrade.sumOf { it.lessonsAwaitingReviewCount },
            totalPagesCataloged = perGrade.sumOf { it.totalPages },
            processedPagesTotal = perGrade.sumOf { it.processedPages },
            verifiedTextbookQuestionsCount = perGrade.sumOf { it.verifiedQuestionsCount },
            authoredPracticeQuestionsCount = perGrade.sumOf { it.authoredQuestionsCount },
            pendingReviewItemsTotal = perGrade.sumOf { it.pendingReviewItemsCount },
            missingTextbookTitles = missingTextbookTitles,
            incompleteLessonSummaries = incompleteLessonSummaries,
            perGradeStats = perGrade
        )
    }
}
