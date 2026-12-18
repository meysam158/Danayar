package com.example.data.local

import android.content.Context
import com.example.core.PersianUtils
import com.example.domain.assessment.AdaptiveDiagnosticEngine
import com.example.domain.assessment.AdaptiveSessionSnapshot
import com.example.domain.assessment.CognitiveLevel
import com.example.domain.assessment.DiagnosticMode
import com.example.domain.assessment.DiagnosticQuestion
import com.example.domain.assessment.DiagnosticReport
import com.example.domain.assessment.DiagnosticSessionConfig
import com.example.domain.model.AcademicTrack
import com.example.domain.model.ExerciseType
import com.squareup.moshi.Moshi
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class DiagnosticRepository(
    private val context: Context?,
    private val curriculumRepo: TextbookCurriculumRepository
) {
    private val moshi: Moshi = Moshi.Builder().build()
    private val sessionAdapter = moshi.adapter(AdaptiveSessionSnapshot::class.java)
    private val reportAdapter = moshi.adapter(DiagnosticReport::class.java)
    private val gradeBankCache = ConcurrentHashMap<Int, List<DiagnosticQuestion>>()

    private fun openAssetText(relativePath: String): String? {
        val ctx = context
        if (ctx != null) {
            runCatching {
                ctx.assets.open(relativePath).bufferedReader(Charsets.UTF_8).use { return it.readText() }
            }
        }
        val candidates = listOf(
            File("src/main/assets/$relativePath"),
            File("app/src/main/assets/$relativePath"),
            File("../app/src/main/assets/$relativePath")
        )
        for (c in candidates) {
            if (c.exists() && c.isFile) return c.readText(Charsets.UTF_8)
        }
        javaClass.classLoader?.getResourceAsStream("assets/$relativePath")?.use { stream ->
            return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        return null
    }

    fun getDedicatedQuestionsForGrade(grade: Int): List<DiagnosticQuestion> {
        val validGrade = grade.coerceIn(7, 12)
        return gradeBankCache.getOrPut(validGrade) {
            val fileName = "curriculum/diagnostic_grade_${validGrade.toString().padStart(2, '0')}.json"
            val json = openAssetText(fileName) ?: return@getOrPut emptyList()
            val adapter = moshi.adapter(DiagnosticGradeBankJson::class.java)
            val parsed = adapter.fromJson(json) ?: return@getOrPut emptyList()
            parsed.questions.map { it.toDomain() }
        }
    }

    /**
     * Returns dedicated diagnostic questions PLUS grade/track-verified curriculum questions
     * strictly matching the specified grade and academic track (never cross-grade).
     */
    fun getDiagnosticPool(
        grade: Int,
        trackId: String,
        subjectIds: List<String> = emptyList()
    ): List<DiagnosticQuestion> {
        val dedicated = getDedicatedQuestionsForGrade(grade)
        val subjectSet = subjectIds.toSet()

        val dedicatedFiltered = dedicated.filter { q ->
            q.grade == grade &&
                (trackId == AcademicTrack.GENERAL.id || trackId in q.trackIds) &&
                (subjectSet.isEmpty() || q.subjectId in subjectSet)
        }

        val dedicatedIds = dedicatedFiltered.map { it.id }.toSet()
        val curriculumSubjects = curriculumRepo.getSubjectsForGradeAndTrack(grade, trackId)
            .filter { subjectSet.isEmpty() || it.id in subjectSet }

        val mappedFromLessons = curriculumSubjects.flatMap { subject ->
            subject.chapters.flatMap { chapter ->
                chapter.lessons.flatMap { lesson ->
                    lesson.exercises.mapNotNull { ex ->
                        val diagId = "curr_${ex.id}"
                        if (diagId in dedicatedIds || ex.id in dedicatedIds) null
                        else DiagnosticQuestion(
                            id = diagId,
                            grade = subject.grade,
                            trackIds = subject.trackIds,
                            subjectId = subject.id,
                            subjectTitleFa = subject.titleFa,
                            chapterId = chapter.id,
                            chapterTitleFa = chapter.titleFa,
                            lessonId = lesson.id,
                            lessonTitleFa = lesson.titleFa,
                            topicFa = lesson.titleFa,
                            learningObjective = lesson.learningObjectives.firstOrNull() ?: lesson.titleFa,
                            prerequisiteTopic = if (chapter.number > 1) {
                                subject.chapters.firstOrNull { it.number == chapter.number - 1 }?.titleFa
                            } else null,
                            cognitiveLevel = inferCognitiveLevel(ex.type, ex.difficulty),
                            type = ex.type,
                            difficulty = ex.difficulty.coerceIn(1, 3),
                            promptFa = ex.promptFa,
                            mathExpression = ex.mathExpression,
                            diagramDescription = ex.diagramDescription,
                            audioTranscriptFa = ex.audioTranscriptFa,
                            options = ex.options,
                            matchingPairs = ex.matchingPairs,
                            orderingItems = ex.orderingItems,
                            stepPrompts = ex.stepPrompts,
                            correctAnswer = ex.correctAnswer,
                            acceptableAnswers = ex.acceptableAnswers,
                            hintFa = ex.hintFa,
                            explanationFa = ex.explanationFa,
                            sourceReference = ex.sourceReference,
                            verificationStatus = ex.verificationStatus
                        )
                    }
                }
            }
        }

        return (dedicatedFiltered + mappedFromLessons).distinctBy { it.id }
    }

    private fun inferCognitiveLevel(type: ExerciseType, difficulty: Int): CognitiveLevel = when {
        type == ExerciseType.STEP_BY_STEP || type == ExerciseType.MATH_INPUT && difficulty >= 3 -> CognitiveLevel.PROBLEM_SOLVING
        type == ExerciseType.IMAGE_QUESTION || type == ExerciseType.ORDERING -> CognitiveLevel.ANALYTICAL
        type == ExerciseType.MATCHING || type == ExerciseType.SHORT_ANSWER && difficulty >= 2 -> CognitiveLevel.CONCEPTUAL
        difficulty == 3 -> CognitiveLevel.CRITICAL_REASONING
        type == ExerciseType.TRUE_FALSE || difficulty == 1 -> CognitiveLevel.BASIC_KNOWLEDGE
        else -> CognitiveLevel.PRACTICAL_APPLICATION
    }

    fun buildSessionConfig(
        grade: Int,
        trackId: String,
        subjectIds: List<String>,
        mode: DiagnosticMode
    ): DiagnosticSessionConfig {
        val scopedSubjects = curriculumRepo.getSubjectsForGradeAndTrack(grade, trackId)
        val activeIds = subjectIds.ifEmpty { scopedSubjects.map { it.id } }
        val targetCount = if (mode == DiagnosticMode.SUBJECT_DIAGNOSTIC) {
            12
        } else {
            (activeIds.size * 3).coerceIn(10, 18)
        }
        val title = if (mode == DiagnosticMode.SUBJECT_DIAGNOSTIC && activeIds.size == 1) {
            val subjTitle = scopedSubjects.firstOrNull { it.id == activeIds.first() }?.titleFa ?: "درس منتخب"
            "آزمون تعیین سطح تخصصی: $subjTitle"
        } else {
            "آزمون تعیین سطح جامع پایه ${PersianUtils.toPersianInt(grade)}"
        }
        return DiagnosticSessionConfig(
            sessionId = "diag_sess_${UUID.randomUUID().toString().take(10)}",
            titleFa = title,
            mode = mode,
            grade = grade,
            trackId = trackId,
            subjectIds = activeIds,
            targetQuestionCount = targetCount
        )
    }

    fun createNewSession(
        grade: Int,
        trackId: String,
        subjectIds: List<String>,
        mode: DiagnosticMode
    ): AdaptiveSessionSnapshot {
        val config = buildSessionConfig(grade, trackId, subjectIds, mode)
        val pool = getDiagnosticPool(grade, trackId, config.subjectIds)
        return AdaptiveDiagnosticEngine.createInitialSession(config, pool)
    }

    fun getPoolMap(grade: Int, trackId: String, subjectIds: List<String>): Map<String, DiagnosticQuestion> =
        getDiagnosticPool(grade, trackId, subjectIds).associateBy { it.id }

    fun getDiagnosticQuestionCount(grade: Int, trackId: String, subjectId: String): Int {
        val dedicated = getDedicatedQuestionsForGrade(grade).count { q ->
            q.grade == grade &&
                (trackId == AcademicTrack.GENERAL.id || trackId in q.trackIds) &&
                q.subjectId == subjectId
        }
        if (dedicated > 0) return dedicated
        return curriculumRepo.getSubjectsForGradeAndTrack(grade, trackId)
            .firstOrNull { it.id == subjectId }
            ?.chapters?.sumOf { ch -> ch.lessons.sumOf { it.exercises.size } }
            ?: 0
    }

    fun encodeSession(snapshot: AdaptiveSessionSnapshot): String = sessionAdapter.toJson(snapshot)

    fun decodeSession(json: String): AdaptiveSessionSnapshot? =
        runCatching { sessionAdapter.fromJson(json) }.getOrNull()

    fun encodeReport(report: DiagnosticReport): String = reportAdapter.toJson(report)

    fun decodeReport(json: String): DiagnosticReport? =
        runCatching { reportAdapter.fromJson(json) }.getOrNull()
}
