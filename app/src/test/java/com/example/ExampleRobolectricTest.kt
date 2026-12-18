package com.example

import android.content.Context
import androidx.compose.ui.platform.LocalLayoutDirection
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.TextbookCurriculumRepository
import com.example.ui.screens.ChapterDetailScreen
import com.example.ui.screens.CoverageDashboardScreen
import com.example.ui.screens.ExamCenterScreen
import com.example.ui.screens.GradeOverviewScreen
import com.example.ui.screens.InteractiveExerciseScreen
import com.example.ui.screens.LessonDetailScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.DanayarTheme
import com.example.ui.viewmodel.DanayarMainUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name matches danayar branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("دانایار", appName)
    }

    @Test
    fun `android context assets load complete grade 7 to 12 curriculum`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TextbookCurriculumRepository(context)
        val stats = repo.getCoverageStats()
        assertEquals(6, stats.perGradeStats.size)
        assertTrue(stats.totalBooksDiscovered >= 90)
        assertTrue(stats.populatedChaptersCount >= 300)
        assertTrue(stats.totalLessonsCount >= 300)
    }

    @Test
    fun `welcome screen renders in rtl with interactive buttons`() {
        var detectedDir: LayoutDirection? = null
        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                detectedDir = LocalLayoutDirection.current
                WelcomeScreen(
                    onGoLogin = {},
                    onGoRegister = {},
                    onGoGuest = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, detectedDir)
        composeTestRule.onNodeWithTag("welcome_register_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_login_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_guest_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `grade overview screen renders search and track filters`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TextbookCurriculumRepository(context)
        val allSubjects = repo.getAllSubjects()

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                GradeOverviewScreen(
                    initialGrade = 10,
                    allSubjects = allSubjects,
                    onBack = {},
                    onSelectSubject = {},
                    onSearch = { q, g, t -> repo.searchCurriculum(q, g, t) },
                    onOpenCoverageDashboard = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("grade_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_coverage_dashboard_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("track_chip_MATH_PHYSICS").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `chapter detail screen renders lessons and chapter exam button`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TextbookCurriculumRepository(context)
        val samplePair = repo.getChapterById("math10_ch1")!!

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                ChapterDetailScreen(
                    subject = samplePair.first,
                    chapter = samplePair.second,
                    downloadedLessonIds = emptySet(),
                    onBack = {},
                    onOpenLesson = {},
                    onToggleDownload = {},
                    onOpenChapterExam = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("chapter_lesson_math10_ch1_l1"))
        composeTestRule.onNodeWithTag("chapter_lesson_math10_ch1_l1").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("chapter_exam_btn"))
        composeTestRule.onNodeWithTag("chapter_exam_btn").assertIsDisplayed()
    }

    @Test
    fun `coverage dashboard screen renders grade breakdown and complete lessons count`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TextbookCurriculumRepository(context)
        val stats = repo.getCoverageStats()
        assertEquals(358, stats.totalLessonsCount)
        assertEquals(358, stats.completeLessonsCount)
        assertEquals(0, stats.lessonsUnderTenQuestionsCount)

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                CoverageDashboardScreen(
                    stats = stats,
                    sources = repo.getAllSources(),
                    onBack = {},
                    onSelectSubject = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("coverage_grade_7"))
        composeTestRule.onNodeWithTag("coverage_grade_7").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("coverage_grade_12"))
        composeTestRule.onNodeWithTag("coverage_grade_12").assertIsDisplayed()
    }

    @Test
    fun `lesson detail screen renders teaching sections and start exercises button`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TextbookCurriculumRepository(context)
        val subject = repo.getSubjectById("calculus_12")!!
        val chapter = subject.chapters.first()
        val lesson = chapter.lessons.first()
        var startedLessonId: String? = null

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                LessonDetailScreen(
                    lesson = lesson,
                    subject = subject,
                    chapter = chapter,
                    isDownloaded = false,
                    onBack = {},
                    onToggleDownload = {},
                    onStartExercises = { startedLessonId = it },
                    onAskAiTutor = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lesson_completeness_badge").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("lesson_start_exercises_btn"))
        composeTestRule.onNodeWithTag("lesson_start_exercises_btn").assertIsDisplayed().performClick()
        assertEquals(lesson.id, startedLessonId)
    }

    @Test
    fun `interactive exercise screen checks wrong retry and correct answers with distractor feedback`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TextbookCurriculumRepository(context)
        val lesson = repo.getLessonById("calculus_12_ch1_l1")!!
        val firstMc = lesson.exercises.first()
        val wrongOption = firstMc.options.first { it != firstMc.correctAnswer }

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                InteractiveExerciseScreen(
                    lesson = lesson,
                    onBack = {},
                    onExerciseCompleted = { _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exercise_nav_dot_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("exercise_option_$wrongOption").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("exercise_check_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("exercise_retry_btn").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("exercise_option_${firstMc.correctAnswer}").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("exercise_check_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("exercise_next_btn").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        val expectedTitle = "تمرین ۲ از ${com.example.core.PersianUtils.toPersianInt(lesson.exercises.size)}"
        composeTestRule.onNodeWithText(expectedTitle).assertIsDisplayed()
        composeTestRule.onNodeWithTag("exercise_check_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `exam center screen renders random practice generator and filters`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TextbookCurriculumRepository(context)

        composeTestRule.setContent {
            DanayarTheme(darkTheme = false) {
                ExamCenterScreen(
                    exams = repo.getExams(),
                    state = DanayarMainUiState(),
                    onStartExam = {},
                    onViewLatestResult = {},
                    onStartRandomPractice = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("exam_open_diag_hub_btn").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction())[0].performScrollToNode(hasTestTag("exam_random_practice_btn"))
        composeTestRule.onNodeWithTag("exam_random_practice_btn").assertIsDisplayed()
        composeTestRule.onAllNodes(hasScrollToNodeAction())[0].performScrollToNode(hasAnyDescendant(hasTestTag("exam_type_all")))
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodes(hasScrollToNodeAction() and hasAnyDescendant(hasTestTag("exam_type_all")))
            .onLast()
            .performScrollToNode(hasTestTag("exam_type_CUMULATIVE"))
        composeTestRule.onNodeWithTag("exam_type_CUMULATIVE").assertIsDisplayed()
    }

    @Test
    fun `main activity launches cleanly without startup crash`() {
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java)
        val activity = controller.setup().get()
        assertTrue(!activity.isFinishing)
        assertTrue(activity.window.decorView.width >= 0)
        controller.pause().stop().destroy()
    }
}
