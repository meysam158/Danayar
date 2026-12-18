package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.core.ContentVerificationStatus
import com.example.data.local.DanayarDatabase
import com.example.data.local.DiagnosticAttemptEntity
import com.example.data.local.DiagnosticRecommendationEntity
import com.example.data.local.DiagnosticRepository
import com.example.data.local.PausedDiagnosticSessionEntity
import com.example.data.local.TextbookCurriculumRepository
import com.example.domain.assessment.AdaptiveDiagnosticEngine
import com.example.domain.assessment.CognitiveLevel
import com.example.domain.assessment.DiagnosisClassification
import com.example.domain.assessment.DiagnosticMode
import com.example.domain.assessment.DiagnosticQuestion
import com.example.domain.assessment.DiagnosticSessionConfig
import com.example.domain.assessment.MasteryLevel
import com.example.domain.assessment.QuestionResponseRecord
import com.example.domain.assessment.QuestionResponseStatus
import com.example.domain.model.ExerciseType
import com.example.domain.model.MatchingPair
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiagnosticEngineUnitTest {

    private lateinit var context: Context
    private lateinit var curriculumRepo: TextbookCurriculumRepository
    private lateinit var diagnosticRepo: DiagnosticRepository
    private lateinit var db: DanayarDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        curriculumRepo = TextbookCurriculumRepository(context)
        diagnosticRepo = DiagnosticRepository(context, curriculumRepo)
        db = Room.inMemoryDatabaseBuilder(context, DanayarDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `all six grade diagnostic banks load at least 15 dedicated questions per subject with zero cross grade leakage`() {
        var totalSubjectsChecked = 0
        var totalDedicatedQuestions = 0

        for (grade in 7..12) {
            val gradeQuestions = diagnosticRepo.getDedicatedQuestionsForGrade(grade)
            assertTrue("Grade $grade bank should not be empty", gradeQuestions.isNotEmpty())
            assertTrue("Grade $grade should have no cross-grade questions", gradeQuestions.all { it.grade == grade })
            assertEquals("Grade $grade should have unique question IDs", gradeQuestions.size, gradeQuestions.distinctBy { it.id }.size)
            totalDedicatedQuestions += gradeQuestions.size

            val subjects = curriculumRepo.getSubjectsForGrade(grade)
            assertTrue("Grade $grade should have subjects", subjects.isNotEmpty())
            subjects.forEach { subject ->
                totalSubjectsChecked++
                val trackId = subject.trackIds.firstOrNull() ?: "GENERAL"
                val count = diagnosticRepo.getDiagnosticQuestionCount(grade, trackId, subject.id)
                assertTrue(
                    "Subject ${subject.id} (grade $grade, track $trackId) has only $count diagnostic questions",
                    count >= 15
                )

                val pool = diagnosticRepo.getDiagnosticPool(grade, trackId, listOf(subject.id))
                assertTrue("Pool for ${subject.id} should match only grade $grade", pool.all { it.grade == grade })
                assertTrue("Pool for ${subject.id} should match only ${subject.id}", pool.all { it.subjectId == subject.id })
            }
        }

        assertEquals(101, totalSubjectsChecked)
        assertTrue("Expected at least 1515 dedicated questions, got $totalDedicatedQuestions", totalDedicatedQuestions >= 1515)
    }

    @Test
    fun `evaluateAnswer supports all question formats including persian and latin digits`() {
        fun baseQuestion(
            type: ExerciseType,
            correct: String,
            acceptable: List<String> = emptyList(),
            pairs: List<MatchingPair> = emptyList(),
            ordering: List<String> = emptyList()
        ) = DiagnosticQuestion(
            id = "q_${type.name}",
            grade = 10,
            trackIds = listOf("MATH_PHYSICS"),
            subjectId = "math_10",
            subjectTitleFa = "ریاضی ۱",
            chapterId = "math10_ch1",
            chapterTitleFa = "مجموعه",
            lessonId = "math10_ch1_l1",
            lessonTitleFa = "مجموعه‌ها",
            topicFa = "مجموعه‌ها",
            learningObjective = "درک مفهوم",
            cognitiveLevel = CognitiveLevel.CONCEPTUAL,
            type = type,
            difficulty = 2,
            promptFa = "پرسش نمونه",
            matchingPairs = pairs,
            orderingItems = ordering,
            correctAnswer = correct,
            acceptableAnswers = acceptable,
            explanationFa = "توضیح",
            sourceReference = "کتاب درسی"
        )

        assertTrue(AdaptiveDiagnosticEngine.evaluateAnswer(baseQuestion(ExerciseType.MULTIPLE_CHOICE, "گزینه ب"), "گزینه ب"))
        assertFalse(AdaptiveDiagnosticEngine.evaluateAnswer(baseQuestion(ExerciseType.MULTIPLE_CHOICE, "گزینه ب"), "گزینه الف"))
        assertTrue(AdaptiveDiagnosticEngine.evaluateAnswer(baseQuestion(ExerciseType.TRUE_FALSE, "درست"), "درست"))
        assertTrue(AdaptiveDiagnosticEngine.evaluateAnswer(baseQuestion(ExerciseType.FILL_BLANK, "۲۵", listOf("25")), "25"))
        assertTrue(AdaptiveDiagnosticEngine.evaluateAnswer(baseQuestion(ExerciseType.MATH_INPUT, "3/4"), "۰٫۷۵"))
        assertTrue(AdaptiveDiagnosticEngine.evaluateAnswer(baseQuestion(ExerciseType.STEP_BY_STEP, "12", listOf("۱۲")), "۱۲"))
        assertTrue(AdaptiveDiagnosticEngine.evaluateAnswer(baseQuestion(ExerciseType.IMAGE_QUESTION, "8"), "۸"))
        assertTrue(AdaptiveDiagnosticEngine.evaluateAnswer(baseQuestion(ExerciseType.SHORT_ANSWER, "مجموعه تهی", listOf("تهی")), "این یک مجموعه تهی است"))
        assertTrue(AdaptiveDiagnosticEngine.evaluateAnswer(baseQuestion(ExerciseType.ORDERING, "اول|دوم|سوم", ordering = listOf("اول", "دوم", "سوم")), "اول|دوم|سوم"))
        assertFalse(AdaptiveDiagnosticEngine.evaluateAnswer(baseQuestion(ExerciseType.ORDERING, "اول|دوم|سوم"), "سوم|دوم|اول"))

        val matchingQ = baseQuestion(
            ExerciseType.MATCHING,
            "الف=۱|ب=۲",
            pairs = listOf(MatchingPair("الف", "۱"), MatchingPair("ب", "۲"))
        )
        assertTrue(AdaptiveDiagnosticEngine.evaluateAnswer(matchingQ, "ب=۲|الف=۱"))
        assertFalse(AdaptiveDiagnosticEngine.evaluateAnswer(matchingQ, "الف=۲|ب=۱"))
    }

    @Test
    fun `adaptive engine steps difficulty up and down based on performance`() {
        val pool = (1..9).map { idx ->
            val diff = ((idx - 1) / 3) + 1
            DiagnosticQuestion(
                id = "q_$idx",
                grade = 9,
                trackIds = listOf("GENERAL"),
                subjectId = "math_9",
                subjectTitleFa = "ریاضی نهم",
                chapterId = "ch_$diff",
                chapterTitleFa = "فصل $diff",
                lessonId = "l_$diff",
                lessonTitleFa = "درس $diff",
                topicFa = "مبحث $diff",
                learningObjective = "هدف",
                cognitiveLevel = CognitiveLevel.PROBLEM_SOLVING,
                type = ExerciseType.MULTIPLE_CHOICE,
                difficulty = diff,
                promptFa = "سؤال $idx",
                options = listOf("۱", "۲"),
                correctAnswer = "۱",
                explanationFa = "توضیح",
                sourceReference = "منبع"
            )
        }
        val config = DiagnosticSessionConfig(
            sessionId = "sess_adapt",
            titleFa = "تعیین سطح ریاضی نهم",
            mode = DiagnosticMode.SUBJECT_DIAGNOSTIC,
            grade = 9,
            trackId = "GENERAL",
            subjectIds = listOf("math_9"),
            targetQuestionCount = 8
        )

        var session = AdaptiveDiagnosticEngine.createInitialSession(config, pool)
        assertEquals(2, session.currentDifficulty)

        // Two consecutive correct answers should step difficulty up to 3
        val q1 = pool.first { it.id == session.askedQuestionIds[session.currentIndex] }
        session = AdaptiveDiagnosticEngine.submitAnswerAndAdvance(session, pool, q1, "۱", isSkipped = false)
        val q2 = pool.first { it.id == session.askedQuestionIds[session.currentIndex] }
        session = AdaptiveDiagnosticEngine.submitAnswerAndAdvance(session, pool, q2, "۱", isSkipped = false)
        assertEquals(3, session.currentDifficulty)

        // Wrong answer at difficulty 3 should step difficulty down to 2
        val q3 = pool.first { it.id == session.askedQuestionIds[session.currentIndex] }
        session = AdaptiveDiagnosticEngine.submitAnswerAndAdvance(session, pool, q3, "۲", isSkipped = false)
        assertTrue(session.currentDifficulty < 3)
    }

    @Test
    fun `skipped and unanswered items count against score and never inflate to 100 percent`() {
        val pool = (1..4).map { idx ->
            DiagnosticQuestion(
                id = "skip_q_$idx",
                grade = 8,
                trackIds = listOf("GENERAL"),
                subjectId = "math_8",
                subjectTitleFa = "ریاضی هشتم",
                chapterId = "ch_1",
                chapterTitleFa = "فصل ۱",
                lessonId = "l_1",
                lessonTitleFa = "درس ۱",
                topicFa = "اعداد صحیح",
                learningObjective = "هدف",
                cognitiveLevel = CognitiveLevel.CONCEPTUAL,
                type = ExerciseType.MULTIPLE_CHOICE,
                difficulty = 2,
                promptFa = "سؤال $idx",
                options = listOf("درست", "غلط"),
                correctAnswer = "درست",
                explanationFa = "توضیح",
                sourceReference = "منبع"
            )
        }
        val config = DiagnosticSessionConfig(
            sessionId = "sess_skip",
            titleFa = "تعیین سطح",
            mode = DiagnosticMode.SUBJECT_DIAGNOSTIC,
            grade = 8,
            trackId = "GENERAL",
            subjectIds = listOf("math_8"),
            targetQuestionCount = 4
        )

        var session = AdaptiveDiagnosticEngine.createInitialSession(config, pool)
        // Answer 1st correctly, skip 2nd, 3rd, and leave 4th unanswered on submit
        val q1 = pool.first { it.id == session.askedQuestionIds[0] }
        session = AdaptiveDiagnosticEngine.submitAnswerAndAdvance(session, pool, q1, "درست", isSkipped = false)
        val q2 = pool.first { it.id == session.askedQuestionIds[1] }
        session = AdaptiveDiagnosticEngine.submitAnswerAndAdvance(session, pool, q2, "", isSkipped = true)
        val q3 = pool.first { it.id == session.askedQuestionIds[2] }
        session = AdaptiveDiagnosticEngine.submitAnswerAndAdvance(session, pool, q3, "", isSkipped = true)

        val report = AdaptiveDiagnosticEngine.buildDiagnosticReport(
            session = session,
            questionLookup = pool.associateBy { it.id },
            curriculumSubjects = emptyList()
        )
        assertEquals(4, report.totalQuestions)
        assertEquals(1, report.correctCount)
        assertEquals(3, report.unansweredCount)
        assertEquals(25, report.scorePercent)
        assertEquals(100, report.answeredAccuracyPercent)
        assertEquals(MasteryLevel.INCONCLUSIVE.name, report.masteryLevel)
    }

    @Test
    fun `classification distinguishes insufficient data vs mastered vs careless vs real gap`() {
        fun rec(id: String, diff: Int, status: QuestionResponseStatus, prereq: String? = null) =
            QuestionResponseRecord(
                questionId = id,
                subjectId = "math_10",
                subjectTitleFa = "ریاضی ۱",
                chapterId = "ch",
                chapterTitleFa = "فصل",
                lessonId = "l",
                lessonTitleFa = "درس",
                topicFa = "مبحث",
                cognitiveLevel = CognitiveLevel.CONCEPTUAL.name,
                difficulty = diff,
                promptFa = "سؤال",
                userAnswer = "x",
                correctAnswer = "y",
                status = status.name,
                prerequisiteTopic = prereq
            )

        // Single correct item without >= 3 wider subject items should stay INSUFFICIENT_DATA
        val singleRight = listOf(rec("1", 2, QuestionResponseStatus.ANSWERED_CORRECT))
        assertEquals(
            DiagnosisClassification.INSUFFICIENT_DATA,
            AdaptiveDiagnosticEngine.classifyGroupPerformance(singleRight, singleRight)
        )

        // Two correct items -> MASTERED
        val twoRight = listOf(
            rec("1", 2, QuestionResponseStatus.ANSWERED_CORRECT),
            rec("2", 3, QuestionResponseStatus.ANSWERED_CORRECT)
        )
        assertEquals(
            DiagnosisClassification.MASTERED,
            AdaptiveDiagnosticEngine.classifyGroupPerformance(twoRight, twoRight)
        )

        // One difficulty-1 miss paired with difficulty-3 success -> CARELESS_MISTAKE
        val carelessGroup = listOf(
            rec("1", 1, QuestionResponseStatus.ANSWERED_INCORRECT),
            rec("2", 3, QuestionResponseStatus.ANSWERED_CORRECT)
        )
        assertEquals(
            DiagnosisClassification.CARELESS_MISTAKE,
            AdaptiveDiagnosticEngine.classifyGroupPerformance(carelessGroup, carelessGroup)
        )

        // Multiple incorrect items -> REAL_GAP
        val realGap = listOf(
            rec("1", 1, QuestionResponseStatus.ANSWERED_INCORRECT, "پیش‌نیاز جبر"),
            rec("2", 2, QuestionResponseStatus.ANSWERED_INCORRECT, "پیش‌نیاز جبر")
        )
        assertEquals(
            DiagnosisClassification.REAL_GAP,
            AdaptiveDiagnosticEngine.classifyGroupPerformance(realGap, realGap)
        )
    }

    @Test
    fun `personalized plan without diagnostic unlocks standard curriculum without priority locks`() {
        val grade10Subjects = curriculumRepo.getSubjectsForGradeAndTrack(10, "MATH_PHYSICS")
        val plan = AdaptiveDiagnosticEngine.buildPersonalizedPlan(
            grade = 10,
            trackId = "MATH_PHYSICS",
            selectedSubjectIds = grade10Subjects.map { it.id },
            subjects = grade10Subjects,
            latestReport = null,
            lessonProgress = emptyMap()
        )
        assertFalse(plan.isFromDiagnostic)
        assertTrue(plan.steps.isNotEmpty())
        assertTrue(plan.steps.none { it.isPriorityReview })
    }

    @Test
    fun `compareAttempts detects score improvement and newly mastered topics`() {
        val r1 = DiagnosticQuestion(
            id = "cmp_1",
            grade = 10,
            trackIds = listOf("MATH_PHYSICS"),
            subjectId = "math_10",
            subjectTitleFa = "ریاضی ۱",
            chapterId = "math10_ch1",
            chapterTitleFa = "مجموعه و الگو",
            lessonId = "math10_ch1_l1",
            lessonTitleFa = "مجموعه‌ها",
            topicFa = "مجموعه‌ها",
            learningObjective = "هدف",
            cognitiveLevel = CognitiveLevel.CONCEPTUAL,
            type = ExerciseType.MULTIPLE_CHOICE,
            difficulty = 2,
            promptFa = "سؤال ۱",
            options = listOf("۱", "۲"),
            correctAnswer = "۱",
            explanationFa = "توضیح",
            sourceReference = "کتاب درسی"
        )
        val r2 = r1.copy(id = "cmp_2", difficulty = 3, promptFa = "سؤال ۲")
        val pool = listOf(r1, r2)
        val cfg = DiagnosticSessionConfig(
            sessionId = "s_cmp",
            titleFa = "سنجش",
            mode = DiagnosticMode.SUBJECT_DIAGNOSTIC,
            grade = 10,
            trackId = "MATH_PHYSICS",
            subjectIds = listOf("math_10"),
            targetQuestionCount = 2
        )

        var prevSession = AdaptiveDiagnosticEngine.createInitialSession(cfg, pool)
        prevSession = AdaptiveDiagnosticEngine.submitAnswerAndAdvance(prevSession, pool, pool.first { it.id == prevSession.askedQuestionIds[0] }, "۲", false)
        prevSession = AdaptiveDiagnosticEngine.submitAnswerAndAdvance(prevSession, pool, pool.first { it.id == prevSession.askedQuestionIds[1] }, "۲", false)
        val prevReport = AdaptiveDiagnosticEngine.buildDiagnosticReport(prevSession, pool.associateBy { it.id }, emptyList())

        var nextSession = AdaptiveDiagnosticEngine.createInitialSession(cfg.copy(sessionId = "s_cmp2"), pool)
        nextSession = AdaptiveDiagnosticEngine.submitAnswerAndAdvance(nextSession, pool, pool.first { it.id == nextSession.askedQuestionIds[0] }, "۱", false)
        nextSession = AdaptiveDiagnosticEngine.submitAnswerAndAdvance(nextSession, pool, pool.first { it.id == nextSession.askedQuestionIds[1] }, "۱", false)
        val nextReport = AdaptiveDiagnosticEngine.buildDiagnosticReport(nextSession, pool.associateBy { it.id }, emptyList())

        val comparison = AdaptiveDiagnosticEngine.compareAttempts(prevReport, nextReport)
        assertEquals(0, comparison.previousScorePercent)
        assertEquals(100, comparison.latestScorePercent)
        assertEquals(100, comparison.scoreDelta)
        assertTrue(comparison.newlyMasteredTopics.contains("مجموعه‌ها"))
    }

    @Test
    fun `room database migration 1 to 2 creates diagnostic tables and persists paused sessions and recommendations`() = runTest {
        // Test MIGRATION_1_2 SQL execution against a simulated v1 SQLite database
        val factory = FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS guest_profile (id TEXT NOT NULL PRIMARY KEY)")
                    }
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val rawDb = helper.writableDatabase
        DanayarDatabase.MIGRATION_1_2.migrate(rawDb)
        val cursor = rawDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('paused_diagnostic_sessions','diagnostic_attempts','diagnostic_recommendations')")
        assertEquals(3, cursor.count)
        cursor.close()
        helper.close()

        // Test DAO roundtrip persistence
        val dao = db.danayarDao()
        dao.upsertPausedDiagnosticSession(
            PausedDiagnosticSessionEntity(
                sessionId = "paused_1",
                grade = 10,
                trackId = "MATH_PHYSICS",
                mode = DiagnosticMode.SUBJECT_DIAGNOSTIC.name,
                subjectIdsCsv = "math_10",
                titleFa = "تعیین سطح ریاضی ۱",
                sessionJson = "{}",
                updatedAtMillis = 100L
            )
        )
        dao.insertDiagnosticAttempt(
            DiagnosticAttemptEntity(
                attemptId = "att_1",
                mode = DiagnosticMode.SUBJECT_DIAGNOSTIC.name,
                grade = 10,
                trackId = "MATH_PHYSICS",
                subjectIdsCsv = "math_10",
                titleFa = "تعیین سطح ریاضی ۱",
                scorePercent = 80,
                totalQuestions = 10,
                correctCount = 8,
                incorrectCount = 2,
                unansweredCount = 0,
                durationSeconds = 120,
                masteryLevel = MasteryLevel.PROFICIENT.name,
                reportJson = "{}",
                createdAtMillis = 200L
            )
        )
        dao.upsertDiagnosticRecommendations(
            listOf(
                DiagnosticRecommendationEntity(
                    id = "rec_1",
                    attemptId = "att_1",
                    subjectId = "math_10",
                    chapterId = "math10_ch1",
                    lessonId = "math10_ch1_l1",
                    topicFa = "مجموعه‌ها",
                    classification = DiagnosisClassification.REAL_GAP.name,
                    priority = 1,
                    actionType = "REBUILD_FOUNDATION",
                    reasonFa = "نیاز به مرور",
                    completed = false,
                    updatedAtMillis = 200L
                )
            )
        )
        dao.markRecommendationsCompletedForLesson("math10_ch1_l1", true, 300L)

        val pausedList = dao.observePausedDiagnosticSessions().first()
        val attempts = dao.observeDiagnosticAttempts().first()
        val recs = dao.observeDiagnosticRecommendations().first()

        assertEquals(1, pausedList.size)
        assertEquals("paused_1", pausedList.first().sessionId)
        assertEquals(1, attempts.size)
        assertEquals(80, attempts.first().scorePercent)
        assertEquals(1, recs.size)
        assertTrue(recs.first().completed)
        assertNotNull(ContentVerificationStatus.VERIFIED_TEXTBOOK)
    }
}
