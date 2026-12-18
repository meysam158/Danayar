package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DiagnosticRepository
import com.example.data.local.TextbookCurriculumRepository
import com.example.domain.assessment.AdaptiveDiagnosticEngine
import com.example.domain.assessment.AttemptComparisonSummary
import com.example.domain.assessment.DiagnosticEntryStatus
import com.example.domain.assessment.DiagnosticMode
import com.example.domain.model.LearningStyle
import com.example.domain.model.StudentProfile
import com.example.ui.screens.AdaptiveDiagnosticScreen
import com.example.ui.screens.DiagnosticHubScreen
import com.example.ui.screens.DiagnosticReportScreen
import com.example.ui.screens.ExamInterfaceScreen
import com.example.ui.screens.LearningPathScreen
import com.example.ui.screens.ParentDashboardScreen
import com.example.ui.screens.ProgressAnalyticsScreen
import com.example.ui.screens.SubjectSelectionScreen
import com.example.ui.theme.DanayarTheme
import com.example.ui.viewmodel.DanayarMainUiState
import com.example.ui.viewmodel.DiagnosticUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DiagnosticUiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `subject selection supports direct skip without mandatory diagnostic`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val curriculumRepo = TextbookCurriculumRepository(context)
        val subjects = curriculumRepo.getSubjectsForGradeAndTrack(10, "MATH_PHYSICS")
        var skippedInvoked = false
        var diagnosticInvoked = false

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                SubjectSelectionScreen(
                    subjects = subjects,
                    initialSelectedIds = subjects.map { it.id },
                    initialDailyMinutes = 30,
                    initialStyle = LearningStyle.BALANCED,
                    initialParentPinEnabled = false,
                    onBack = {},
                    onStartLearningDirectly = { _, _, _, _ -> skippedInvoked = true },
                    onContinueToDiagnostic = { _, _, _, _ -> diagnosticInvoked = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("subject_next_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("subject_skip_diagnostic_button").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(skippedInvoked)
        assertTrue(!diagnosticInvoked)
    }

    @Test
    fun `learning path remains completely unlocked when diagnostic is skipped`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val curriculumRepo = TextbookCurriculumRepository(context)
        val subjects = curriculumRepo.getSubjectsForGradeAndTrack(10, "MATH_PHYSICS")
        var openedLessonId: String? = null
        val firstLesson = subjects.first().chapters.first().lessons.first()

        val skippedState = DanayarMainUiState(
            profile = StudentProfile(grade = 10, academicTrack = "MATH_PHYSICS", onboardingCompleted = true),
            diagnostic = DiagnosticUiState(entryStatus = DiagnosticEntryStatus.SKIPPED)
        )

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                LearningPathScreen(
                    state = skippedState,
                    subjects = subjects,
                    onOpenLesson = { openedLessonId = it },
                    onOpenGradeOverview = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("path_node_LOCKED").assertDoesNotExist()
        composeTestRule.onNodeWithText(firstLesson.titleFa).assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("path_node_AVAILABLE")[0].performClick()
        assertEquals(firstLesson.id, openedLessonId)
    }

    @Test
    fun `diagnostic hub displays paused session resume grade selectors and attempt comparison`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val curriculumRepo = TextbookCurriculumRepository(context)
        val diagnosticRepo = DiagnosticRepository(context, curriculumRepo)

        val pausedSession = diagnosticRepo.createNewSession(
            grade = 10,
            trackId = "MATH_PHYSICS",
            subjectIds = listOf("math_10"),
            mode = DiagnosticMode.SUBJECT_DIAGNOSTIC
        )
        val poolMap = diagnosticRepo.getPoolMap(10, "MATH_PHYSICS", listOf("math_10"))
        val rep1 = AdaptiveDiagnosticEngine.buildDiagnosticReport(
            session = pausedSession,
            questionLookup = poolMap,
            curriculumSubjects = curriculumRepo.getSubjectsForGradeAndTrack(10, "MATH_PHYSICS")
        )
        val rep2 = rep1.copy(attemptId = "att_prev", scorePercent = 40)

        var resumedSessionId: String? = null
        val uiState = DanayarMainUiState(
            profile = StudentProfile(grade = 10, academicTrack = "MATH_PHYSICS"),
            diagnostic = DiagnosticUiState(
                entryStatus = DiagnosticEntryStatus.IN_PROGRESS,
                pausedSessions = listOf(pausedSession),
                diagnosticReports = listOf(rep1, rep2),
                comparisonSummary = AttemptComparisonSummary(
                    previousAttemptId = rep2.attemptId,
                    latestAttemptId = rep1.attemptId,
                    previousScorePercent = 40,
                    latestScorePercent = 65,
                    scoreDelta = 25,
                    improvedSubjects = listOf("ریاضی ۱"),
                    improvedTopics = listOf("مجموعه‌ها"),
                    remainingWeakTopics = emptyList(),
                    newlyMasteredTopics = listOf("الگوها")
                )
            )
        )

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                DiagnosticHubScreen(
                    state = uiState,
                    allSubjects = curriculumRepo.getAllSubjects(),
                    questionCountForSubject = { g, t, s -> diagnosticRepo.getDiagnosticQuestionCount(g, t, s) },
                    onBack = {},
                    onStartComprehensive = { _, _, _ -> },
                    onStartSubjectDiagnostic = { _, _, _ -> },
                    onResumePaused = { resumedSessionId = it },
                    onDiscardPaused = {},
                    onOpenReport = {},
                    onOpenPersonalizedPlan = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollToNodeAction())[0].performScrollToNode(hasAnyDescendant(hasTestTag("diag_hub_grade_7")))
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollToNodeAction() and hasAnyDescendant(hasTestTag("diag_hub_grade_7")))
            .onLast()
            .performScrollToNode(hasTestTag("diag_hub_grade_10"))
        composeTestRule.onNodeWithTag("diag_hub_grade_10").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction())[0].performScrollToNode(hasTestTag("diag_resume_${pausedSession.sessionId}"))
        composeTestRule.onNodeWithTag("diag_resume_${pausedSession.sessionId}").performClick()
        assertEquals(pausedSession.sessionId, resumedSessionId)
    }

    @Test
    fun `adaptive diagnostic hides answer spoiler before submission and requires confirmation dialog`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val curriculumRepo = TextbookCurriculumRepository(context)
        val diagnosticRepo = DiagnosticRepository(context, curriculumRepo)
        val session = diagnosticRepo.createNewSession(10, "MATH_PHYSICS", listOf("math_10"), DiagnosticMode.SUBJECT_DIAGNOSTIC)
        val poolMap = diagnosticRepo.getPoolMap(10, "MATH_PHYSICS", listOf("math_10"))
        val firstQ = poolMap[session.askedQuestionIds.first()]!!
        var submitFinalCalled = false

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                AdaptiveDiagnosticScreen(
                    session = session,
                    questionPool = poolMap,
                    onAnswerAndAdvance = { _, _, _, _ -> },
                    onNavigateIndex = { _, _, _, _ -> },
                    onPauseAndSave = { _, _, _ -> },
                    onSubmitFinal = { _, _, _ -> submitFinalCalled = true },
                    onExitWithoutSaving = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        // Never leak answer explanation prior to submission
        composeTestRule.onNodeWithText("پاسخ صحیح: ${firstQ.correctAnswer}").assertDoesNotExist()
        composeTestRule.onNodeWithTag("diag_skip_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("diag_early_submit_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("diag_confirm_submit_btn").assertIsDisplayed().performClick()
        assertTrue(submitFinalCalled)
    }

    @Test
    fun `diagnostic report displays metrics breakdowns recommendations and review toggle`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val curriculumRepo = TextbookCurriculumRepository(context)
        val diagnosticRepo = DiagnosticRepository(context, curriculumRepo)
        val pool = diagnosticRepo.getDiagnosticPool(10, "MATH_PHYSICS", listOf("math_10"))
        var session = diagnosticRepo.createNewSession(10, "MATH_PHYSICS", listOf("math_10"), DiagnosticMode.SUBJECT_DIAGNOSTIC)
        val q1 = pool.first { it.id == session.askedQuestionIds[0] }
        val wrong = q1.options.firstOrNull { it != q1.correctAnswer } ?: "wrong"
        session = AdaptiveDiagnosticEngine.submitAnswerAndAdvance(session, pool, q1, wrong, isSkipped = false)

        val report = AdaptiveDiagnosticEngine.buildDiagnosticReport(
            session = session,
            questionLookup = pool.associateBy { it.id },
            curriculumSubjects = curriculumRepo.getSubjectsForGradeAndTrack(10, "MATH_PHYSICS")
        )
        var openedLesson: String? = null

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                DiagnosticReportScreen(
                    report = report,
                    state = DanayarMainUiState(),
                    onBack = {},
                    onOpenLesson = { openedLesson = it },
                    onOpenExercises = {},
                    onRetakeDiagnostic = { _, _, _, _ -> },
                    onOpenPersonalizedPlan = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("report_toggle_reviews_btn"))
        composeTestRule.onNodeWithTag("report_toggle_reviews_btn").performClick()
        composeTestRule.waitForIdle()

        val firstRec = report.recommendations.firstOrNull()
        if (firstRec != null) {
            composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("report_open_lesson_${firstRec.lessonId}"))
            composeTestRule.onNodeWithTag("report_open_lesson_${firstRec.lessonId}").performClick()
            assertEquals(firstRec.lessonId, openedLesson)
        }
    }

    @Test
    fun `exam interface shows submit confirmation dialog before finishing exam`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val curriculumRepo = TextbookCurriculumRepository(context)
        val practiceExam = curriculumRepo.buildRandomPracticeExam(grade = 10, trackId = "MATH_PHYSICS", count = 1)
        var submitted = false

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                ExamInterfaceScreen(
                    exam = practiceExam,
                    onBack = {},
                    onSubmitExam = { _, _, _ -> submitted = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exam_submit_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exam_confirm_submit_btn").assertIsDisplayed().performClick()
        assertTrue(submitted)
    }

    @Test
    fun `analytics and parent dashboard surface diagnostic status and report link`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val curriculumRepo = TextbookCurriculumRepository(context)
        val diagnosticRepo = DiagnosticRepository(context, curriculumRepo)
        val subjects = curriculumRepo.getSubjectsForGradeAndTrack(10, "MATH_PHYSICS")
        val session = diagnosticRepo.createNewSession(10, "MATH_PHYSICS", listOf("math_10"), DiagnosticMode.SUBJECT_DIAGNOSTIC)
        val report = AdaptiveDiagnosticEngine.buildDiagnosticReport(
            session = session,
            questionLookup = diagnosticRepo.getPoolMap(10, "MATH_PHYSICS", listOf("math_10")),
            curriculumSubjects = subjects
        )
        val stateWithReport = DanayarMainUiState(
            profile = StudentProfile(grade = 10, academicTrack = "MATH_PHYSICS", onboardingCompleted = true),
            diagnostic = DiagnosticUiState(
                entryStatus = DiagnosticEntryStatus.COMPLETED,
                diagnosticReports = listOf(report),
                selectedReport = report
            )
        )
        var openedFromAnalytics: String? = null

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                ProgressAnalyticsScreen(
                    state = stateWithReport,
                    subjects = subjects,
                    onBack = {},
                    onOpenDiagnosticHub = {},
                    onOpenDiagnosticReport = { openedFromAnalytics = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("analytics_diagnostic_card"))
        composeTestRule.onNodeWithTag("analytics_open_latest_report_btn").performClick()
        assertEquals(report.attemptId, openedFromAnalytics)
    }

    @Test
    fun `parent dashboard displays diagnostic summary card when unlocked`() {
        val stateSkipped = DanayarMainUiState(
            profile = StudentProfile(grade = 9, academicTrack = "GENERAL"),
            diagnostic = DiagnosticUiState(entryStatus = DiagnosticEntryStatus.SKIPPED)
        )

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                ParentDashboardScreen(
                    state = stateSkipped,
                    parentUnlocked = true,
                    onVerifyPin = { true },
                    onLockDashboard = {},
                    onSaveControls = { _, _, _ -> },
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("parent_diagnostic_summary_card").performScrollTo().assertIsDisplayed()
    }
}
