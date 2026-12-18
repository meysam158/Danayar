package com.example

import com.example.core.AdPlacement
import com.example.core.AdPlacementConfig
import com.example.core.LessonCompletenessValidator
import com.example.core.MathExpressionValidator
import com.example.core.PersianUtils
import com.example.core.UnconfiguredIranianAdAdapter
import com.example.data.local.TextbookCurriculumRepository
import com.example.domain.model.ExerciseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MathAndPersianValidationTest {

    @Test
    fun `persian digit conversion and normalization work accurately`() {
        assertEquals("۱۴۰۴٫۵", PersianUtils.toPersianDigits("1404.5"))
        assertEquals("1404.5", PersianUtils.toLatinDigits("۱۴۰۴٫۵"))
        assertEquals("ریاضی و فیزیک", PersianUtils.normalizePersianText("رياضي و فيزيك"))
    }

    @Test
    fun `jalali date conversion maps norouz correctly`() {
        val (jy, jm, jd) = PersianUtils.gregorianToJalali(2025, 3, 21)
        assertEquals(1404, jy)
        assertEquals(1, jm)
        assertEquals(1, jd)
    }

    @Test
    fun `bidi isolation wraps math tokens with ltr isolates`() {
        val formatted = PersianUtils.formatMixedPersianMath("مقدار [[math:(-12) + (+5) = -7]] است.")
        assertTrue(formatted.contains("\u2066(-12) + (+5) = -7\u2069"))
    }

    @Test
    fun `math expression validator verifies fractions exponents roots and syntax errors`() {
        assertTrue(MathExpressionValidator.isAnswerEquivalent("3/4", "0.75"))
        assertTrue(MathExpressionValidator.isAnswerEquivalent("۳/۴", "۰٫۷۵"))
        assertTrue(MathExpressionValidator.isAnswerEquivalent("(-12)+(+5)", "-7"))
        assertTrue(MathExpressionValidator.isAnswerEquivalent("2^4", "16"))
        assertTrue(MathExpressionValidator.isAnswerEquivalent("sqrt(16)", "4"))
        assertTrue(MathExpressionValidator.isAnswerEquivalent("25%", "0.25"))

        val badParens = MathExpressionValidator.validateSyntax("(2 + 3")
        assertFalse(badParens.isValid)

        val divZero = MathExpressionValidator.validateSyntax("5 / 0")
        assertFalse(divZero.isValid)
    }

    @Test
    fun `curriculum catalog covers grades 7 to 12 honestly without fake 100 percent coverage`() {
        val repo = TextbookCurriculumRepository()
        val subjects = repo.getAllSubjects()
        val coveredGrades = subjects.map { it.grade }.toSet()
        assertEquals((7..12).toSet(), coveredGrades)
        assertTrue("Expected >= 90 official books, got ${subjects.size}", subjects.size >= 90)

        subjects.forEach { subj ->
            if (subj.textbookSource.processedPages < subj.textbookSource.totalPages) {
                assertFalse(subj.textbookSource.isComplete)
                assertTrue(subj.textbookSource.pageCoveragePercent < 100)
            }
            val seenPrompts = mutableSetOf<String>()
            subj.chapters.flatMap { it.lessons }.flatMap { it.exercises }.forEach { ex ->
                assertTrue("Empty prompt in ${ex.id}", ex.promptFa.isNotBlank())
                assertTrue("Empty answer in ${ex.id}", ex.correctAnswer.isNotBlank())
                assertTrue("Empty explanation in ${ex.id}", ex.explanationFa.isNotBlank())
                assertTrue("Duplicate prompt in ${subj.id}: ${ex.promptFa}", seenPrompts.add(ex.promptFa.trim()))
                if (ex.type == ExerciseType.MATH_INPUT) {
                    val syn = MathExpressionValidator.validateSyntax(ex.correctAnswer)
                    assertTrue("Invalid math answer ${ex.correctAnswer} in ${ex.id}", syn.isValid)
                }
                if (ex.type in listOf(
                        ExerciseType.MULTIPLE_CHOICE,
                        ExerciseType.TRUE_FALSE,
                        ExerciseType.FILL_BLANK,
                        ExerciseType.AUDIO_EXERCISE
                    )
                ) {
                    assertTrue(
                        "Correct answer not in options for ${ex.id}",
                        ex.correctAnswer in ex.options
                    )
                }
            }
        }

        val allExercises = repo.getAllLessons().flatMap { it.exercises }
        val presentTypes = allExercises.map { it.type }.toSet()
        ExerciseType.entries.forEach { expectedType ->
            assertTrue("Missing exercise type $expectedType", expectedType in presentTypes)
        }

        val ragResults = repo.retrieveGroundedPassages("قضیه فیثاغورس", grade = 8)
        assertTrue(ragResults.isNotEmpty())
        assertTrue(ragResults.first().officialUrl.startsWith("https://chap.sch.ir"))
    }

    @Test
    fun `legacy ids tracks search coverage stats and random practice exams work`() {
        val repo = TextbookCurriculumRepository()

        val legacyLessons = listOf(
            "math7_ch2_l1", "math8_ch6_l1", "sci8_ch1_l1", "math9_ch1_l1",
            "math10_ch1_l1", "math10_ch1_l2", "phy10_ch1_l1", "chem10_ch1_l1",
            "bio10_ch1_l1", "fa10_ch1_l1", "math11_ch1_l1", "phy12_ch1_l1",
            "log10_ch1_l1", "voc10_ch1_l1"
        )
        legacyLessons.forEach { lid ->
            assertTrue("Missing legacy lesson $lid", repo.getLessonById(lid) != null)
        }

        listOf("fc_1", "fc_2", "fc_3", "fc_4").forEach { fid ->
            assertTrue("Missing flashcard $fid", repo.getFlashcardsForSubject(null).any { it.id == fid })
        }

        listOf("exam_diag_general", "exam_ch1_math10", "exam_midterm_stem", "exam_final_sim").forEach { eid ->
            val exam = repo.getExamById(eid)
            assertTrue("Missing exam $eid or empty questions", exam != null && exam.questions.isNotEmpty())
        }

        for (grade in 7..9) {
            assertTrue(repo.getSubjectsForGradeAndTrack(grade, "GENERAL").size >= 10)
        }
        for (grade in 10..12) {
            assertTrue(repo.getSubjectsForGradeAndTrack(grade, "MATH_PHYSICS").size >= 7)
            assertTrue(repo.getSubjectsForGradeAndTrack(grade, "EXPERIMENTAL").size >= 7)
            assertTrue(repo.getSubjectsForGradeAndTrack(grade, "HUMANITIES").size >= 7)
            assertTrue(repo.getSubjectsForGradeAndTrack(grade, "VOCATIONAL").isNotEmpty())
        }

        val stats = repo.getCoverageStats()
        assertEquals(repo.getAllSubjects().size, stats.totalBooksDiscovered)
        assertTrue(stats.overallCoveragePercent < 100)
        assertTrue(stats.totalQuestionsCount >= 350)

        val hits = repo.searchCurriculum("فیثاغورس", gradeFilter = 8)
        assertTrue(hits.isNotEmpty())

        val randomExam = repo.buildRandomPracticeExam(grade = 11, trackId = "MATH_PHYSICS", count = 6, seed = 42L)
        assertEquals(6, randomExam.questions.size)
        assertEquals(randomExam.id, repo.getExamById(randomExam.id)?.id)
    }

    @Test
    fun `ad adapter never shows ads during lessons or exams or for vip users`() {
        val adapter = UnconfiguredIranianAdAdapter()
        val config = AdPlacementConfig()

        assertFalse(
            adapter.canShowAd(
                placement = AdPlacement.NON_CRITICAL_BANNER,
                isVipUser = true,
                isLessonOrExamActive = false,
                dailyRewardsUsed = 0,
                config = config
            )
        )
        assertFalse(
            adapter.canShowAd(
                placement = AdPlacement.MISSIONS_REWARDED,
                isVipUser = false,
                isLessonOrExamActive = true,
                dailyRewardsUsed = 0,
                config = config
            )
        )
        assertFalse(
            adapter.canShowAd(
                placement = AdPlacement.MISSIONS_REWARDED,
                isVipUser = false,
                isLessonOrExamActive = false,
                dailyRewardsUsed = 3,
                config = config
            )
        )
        assertTrue(
            adapter.canShowAd(
                placement = AdPlacement.DISCOVERY_NATIVE,
                isVipUser = false,
                isLessonOrExamActive = false,
                dailyRewardsUsed = 0,
                config = config
            )
        )
    }

    @Test
    fun `every single lesson across grades 7 to 12 passes completeness validator with at least 10 questions`() {
        val repo = TextbookCurriculumRepository()
        val subjects = repo.getAllSubjects()
        val stats = repo.getCoverageStats()

        assertEquals(358, stats.totalLessonsCount)
        assertEquals(0, stats.lessonsUnderTenQuestionsCount)
        assertEquals(0, stats.lessonsAwaitingReviewCount)
        assertEquals(stats.totalLessonsCount, stats.completeLessonsCount)
        assertTrue(
            "Expected honest partial page coverage across textbooks, got ${stats.overallCoveragePercent}%",
            stats.overallCoveragePercent < 100
        )

        val failures = mutableListOf<String>()
        subjects.forEach { subject ->
            subject.chapters.forEach { chapter ->
                chapter.lessons.forEach { lesson ->
                    val report = LessonCompletenessValidator.validateLesson(lesson, chapter, subject)
                    if (!report.isComplete) {
                        failures += "${lesson.id} (grade ${subject.grade}): ${report.missingRequirements.joinToString()}"
                    }
                    assertTrue(
                        "Lesson ${lesson.id} has only ${lesson.exercises.size} exercises",
                        lesson.exercises.size >= 10
                    )
                    lesson.exercises.forEach { ex ->
                        if (ex.type == ExerciseType.MULTIPLE_CHOICE || ex.type == ExerciseType.TRUE_FALSE) {
                            assertTrue(
                                "Missing distractor explanations on ${ex.id}",
                                ex.distractorExplanations.isNotEmpty()
                            )
                        }
                    }
                }
            }
        }
        assertTrue("Incomplete lessons found (${failures.size}): ${failures.take(10)}", failures.isEmpty())
    }
}
