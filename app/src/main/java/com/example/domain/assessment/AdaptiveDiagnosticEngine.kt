package com.example.domain.assessment

import com.example.core.MathExpressionValidator
import com.example.core.PersianUtils
import com.example.domain.model.ExerciseType
import com.example.domain.model.LessonNodeStatus
import com.example.domain.model.LessonProgressDoc
import com.example.domain.model.Subject
import java.util.UUID
import kotlin.math.abs

object AdaptiveDiagnosticEngine {

    fun createInitialSession(
        config: DiagnosticSessionConfig,
        pool: List<DiagnosticQuestion>,
        nowMillis: Long = System.currentTimeMillis()
    ): AdaptiveSessionSnapshot {
        val scoped = filterAndOrderPool(config, pool)
        val firstQuestion = selectAdaptiveCandidate(
            pool = scoped,
            alreadyAskedIds = emptySet(),
            responses = emptyList(),
            targetDifficulty = 2
        )
        val initialAsked = if (firstQuestion != null) listOf(firstQuestion.id) else emptyList()
        return AdaptiveSessionSnapshot(
            sessionId = config.sessionId,
            titleFa = config.titleFa,
            mode = config.mode.name,
            grade = config.grade,
            trackId = config.trackId,
            subjectIds = config.subjectIds,
            targetQuestionCount = config.targetQuestionCount.coerceAtMost(scoped.size.coerceAtLeast(1)),
            currentDifficulty = firstQuestion?.difficulty ?: 2,
            consecutiveCorrect = 0,
            consecutiveIncorrect = 0,
            askedQuestionIds = initialAsked,
            currentIndex = 0,
            responses = emptyList(),
            elapsedSeconds = 0,
            isPaused = false,
            isCompleted = false,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
        )
    }

    fun filterAndOrderPool(
        config: DiagnosticSessionConfig,
        pool: List<DiagnosticQuestion>
    ): List<DiagnosticQuestion> {
        val subjectSet = config.subjectIds.toSet()
        return pool.filter { q ->
            q.grade == config.grade &&
                (config.trackId == "GENERAL" || q.trackIds.contains(config.trackId)) &&
                (subjectSet.isEmpty() || q.subjectId in subjectSet)
        }.distinctBy { it.id }
    }

    fun evaluateAnswer(question: DiagnosticQuestion, rawUserAnswer: String): Boolean {
        val trimmed = rawUserAnswer.trim()
        if (trimmed.isBlank()) return false
        return when (question.type) {
            ExerciseType.MULTIPLE_CHOICE,
            ExerciseType.TRUE_FALSE,
            ExerciseType.AUDIO_EXERCISE -> {
                val normUser = PersianUtils.normalizePersianText(trimmed).lowercase()
                val normCorrect = PersianUtils.normalizePersianText(question.correctAnswer).lowercase()
                normUser == normCorrect || question.acceptableAnswers.any {
                    PersianUtils.normalizePersianText(it).lowercase() == normUser
                }
            }
            ExerciseType.FILL_BLANK -> {
                val normUser = PersianUtils.normalizePersianText(trimmed).lowercase()
                val normCorrect = PersianUtils.normalizePersianText(question.correctAnswer).lowercase()
                normUser == normCorrect ||
                    question.acceptableAnswers.any {
                        PersianUtils.normalizePersianText(it).lowercase() == normUser
                    } ||
                    MathExpressionValidator.isAnswerEquivalent(trimmed, question.correctAnswer)
            }
            ExerciseType.MATH_INPUT,
            ExerciseType.IMAGE_QUESTION,
            ExerciseType.STEP_BY_STEP -> {
                MathExpressionValidator.isAnswerEquivalent(trimmed, question.correctAnswer) ||
                    question.acceptableAnswers.any {
                        PersianUtils.toLatinDigits(it.trim()).equals(PersianUtils.toLatinDigits(trimmed), ignoreCase = true) ||
                            PersianUtils.normalizePersianText(it).lowercase() == PersianUtils.normalizePersianText(trimmed).lowercase()
                    }
            }
            ExerciseType.SHORT_ANSWER -> {
                val normUser = PersianUtils.normalizePersianText(trimmed).lowercase()
                val normCorrect = PersianUtils.normalizePersianText(question.correctAnswer).lowercase()
                normUser == normCorrect ||
                    question.acceptableAnswers.any {
                        val acc = PersianUtils.normalizePersianText(it).lowercase()
                        normUser == acc || (acc.length >= 3 && normUser.contains(acc))
                    } ||
                    MathExpressionValidator.isAnswerEquivalent(trimmed, question.correctAnswer)
            }
            ExerciseType.ORDERING -> {
                val normUser = PersianUtils.normalizePersianText(trimmed)
                val normCorrect = PersianUtils.normalizePersianText(question.correctAnswer)
                normUser == normCorrect
            }
            ExerciseType.MATCHING -> {
                // Canonical format: "left1=right1|left2=right2"
                val userMap = parseMatchingMap(trimmed)
                val expectedMap = question.matchingPairs.associate {
                    PersianUtils.normalizePersianText(it.left) to PersianUtils.normalizePersianText(it.right)
                }
                if (expectedMap.isEmpty()) {
                    PersianUtils.normalizePersianText(trimmed) == PersianUtils.normalizePersianText(question.correctAnswer)
                } else {
                    expectedMap.all { (k, v) -> userMap[k] == v }
                }
            }
        }
    }

    private fun parseMatchingMap(raw: String): Map<String, String> =
        raw.split("|")
            .mapNotNull { segment ->
                val parts = segment.split("=", limit = 2)
                if (parts.size == 2) {
                    PersianUtils.normalizePersianText(parts[0]) to PersianUtils.normalizePersianText(parts[1])
                } else null
            }
            .toMap()

    fun submitAnswerAndAdvance(
        session: AdaptiveSessionSnapshot,
        pool: List<DiagnosticQuestion>,
        question: DiagnosticQuestion,
        rawAnswer: String,
        isSkipped: Boolean,
        questionElapsedSeconds: Int = 0,
        nowMillis: Long = System.currentTimeMillis()
    ): AdaptiveSessionSnapshot {
        val cleanAnswer = if (isSkipped) "" else rawAnswer.trim()
        val status = when {
            isSkipped || cleanAnswer.isBlank() -> QuestionResponseStatus.SKIPPED_UNANSWERED
            evaluateAnswer(question, cleanAnswer) -> QuestionResponseStatus.ANSWERED_CORRECT
            else -> QuestionResponseStatus.ANSWERED_INCORRECT
        }

        val record = QuestionResponseRecord(
            questionId = question.id,
            subjectId = question.subjectId,
            subjectTitleFa = question.subjectTitleFa,
            chapterId = question.chapterId,
            chapterTitleFa = question.chapterTitleFa,
            lessonId = question.lessonId,
            lessonTitleFa = question.lessonTitleFa,
            topicFa = question.topicFa,
            cognitiveLevel = question.cognitiveLevel.name,
            difficulty = question.difficulty,
            promptFa = question.promptFa,
            userAnswer = cleanAnswer,
            correctAnswer = question.correctAnswer,
            status = status.name,
            timeSpentSeconds = questionElapsedSeconds.coerceAtLeast(0),
            explanationFa = question.explanationFa,
            sourceReference = question.sourceReference,
            prerequisiteTopic = question.prerequisiteTopic
        )

        val updatedResponses = session.responses.toMutableList()
        val existingIdx = updatedResponses.indexOfFirst { it.questionId == question.id }
        if (existingIdx >= 0) {
            updatedResponses[existingIdx] = record
        } else {
            updatedResponses += record
        }

        // Adapt difficulty only when moving forward cleanly
        var nextConsecutiveCorrect = session.consecutiveCorrect
        var nextConsecutiveIncorrect = session.consecutiveIncorrect
        var nextDifficulty = session.currentDifficulty
        when (status) {
            QuestionResponseStatus.ANSWERED_CORRECT -> {
                nextConsecutiveCorrect += 1
                nextConsecutiveIncorrect = 0
                if (nextConsecutiveCorrect >= 2 || (question.difficulty >= 2 && nextConsecutiveCorrect >= 1 && updatedResponses.size >= 3)) {
                    nextDifficulty = (session.currentDifficulty + 1).coerceAtMost(3)
                    nextConsecutiveCorrect = 0
                }
            }
            QuestionResponseStatus.ANSWERED_INCORRECT -> {
                nextConsecutiveIncorrect += 1
                nextConsecutiveCorrect = 0
                if (nextConsecutiveIncorrect >= 2 || question.difficulty == 3) {
                    nextDifficulty = (session.currentDifficulty - 1).coerceAtLeast(1)
                    nextConsecutiveIncorrect = 0
                }
            }
            QuestionResponseStatus.SKIPPED_UNANSWERED -> {
                nextConsecutiveCorrect = 0
            }
        }

        val nextIndex = session.currentIndex + 1
        val updatedAsked = session.askedQuestionIds.toMutableList()

        if (nextIndex >= updatedAsked.size && updatedAsked.size < session.targetQuestionCount) {
            val scopedPool = filterAndOrderPool(
                DiagnosticSessionConfig(
                    sessionId = session.sessionId,
                    titleFa = session.titleFa,
                    mode = DiagnosticMode.entries.firstOrNull { it.name == session.mode }
                        ?: DiagnosticMode.SUBJECT_DIAGNOSTIC,
                    grade = session.grade,
                    trackId = session.trackId,
                    subjectIds = session.subjectIds,
                    targetQuestionCount = session.targetQuestionCount
                ),
                pool
            )
            val nextCandidate = selectAdaptiveCandidate(
                pool = scopedPool,
                alreadyAskedIds = updatedAsked.toSet(),
                responses = updatedResponses,
                targetDifficulty = nextDifficulty
            )
            if (nextCandidate != null) {
                updatedAsked += nextCandidate.id
            }
        }

        val clampedIndex = nextIndex.coerceAtMost((updatedAsked.size - 1).coerceAtLeast(0))
        return session.copy(
            currentDifficulty = nextDifficulty,
            consecutiveCorrect = nextConsecutiveCorrect,
            consecutiveIncorrect = nextConsecutiveIncorrect,
            askedQuestionIds = updatedAsked,
            currentIndex = clampedIndex,
            responses = updatedResponses,
            updatedAtMillis = nowMillis
        )
    }

    fun selectAdaptiveCandidate(
        pool: List<DiagnosticQuestion>,
        alreadyAskedIds: Set<String>,
        responses: List<QuestionResponseRecord>,
        targetDifficulty: Int
    ): DiagnosticQuestion? {
        val remaining = pool.filter { it.id !in alreadyAskedIds }
        if (remaining.isEmpty()) return null

        val subjectCounts = responses.groupingBy { it.subjectId }.eachCount()
        val chapterCounts = responses.groupingBy { it.chapterId }.eachCount()
        val cognitiveCounts = responses.groupingBy { it.cognitiveLevel }.eachCount()
        val typeCounts = mutableMapOf<ExerciseType, Int>()
        val askedLookup = pool.associateBy { it.id }
        alreadyAskedIds.forEach { id ->
            askedLookup[id]?.let { q ->
                typeCounts[q.type] = (typeCounts[q.type] ?: 0) + 1
            }
        }

        return remaining.minWithOrNull(
            compareBy<DiagnosticQuestion>(
                // 1. Ensure breadth across subjects first
                { subjectCounts[it.subjectId] ?: 0 },
                // 2. Ensure breadth across chapters & essential objectives
                { chapterCounts[it.chapterId] ?: 0 },
                // 3. Match adaptive target difficulty closely
                { abs(it.difficulty - targetDifficulty) },
                // 4. Prefer diverse cognitive dimensions
                { cognitiveCounts[it.cognitiveLevel.name] ?: 0 },
                // 5. Prefer diverse interactive question formats
                { typeCounts[it.type] ?: 0 },
                { it.id }
            )
        )
    }

    fun saveCurrentDraftAnswerOnly(
        session: AdaptiveSessionSnapshot,
        question: DiagnosticQuestion,
        rawAnswer: String,
        isSkipped: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): AdaptiveSessionSnapshot {
        val clean = if (isSkipped) "" else rawAnswer.trim()
        val status = when {
            isSkipped || clean.isBlank() -> QuestionResponseStatus.SKIPPED_UNANSWERED
            evaluateAnswer(question, clean) -> QuestionResponseStatus.ANSWERED_CORRECT
            else -> QuestionResponseStatus.ANSWERED_INCORRECT
        }
        val record = QuestionResponseRecord(
            questionId = question.id,
            subjectId = question.subjectId,
            subjectTitleFa = question.subjectTitleFa,
            chapterId = question.chapterId,
            chapterTitleFa = question.chapterTitleFa,
            lessonId = question.lessonId,
            lessonTitleFa = question.lessonTitleFa,
            topicFa = question.topicFa,
            cognitiveLevel = question.cognitiveLevel.name,
            difficulty = question.difficulty,
            promptFa = question.promptFa,
            userAnswer = clean,
            correctAnswer = question.correctAnswer,
            status = status.name,
            explanationFa = question.explanationFa,
            sourceReference = question.sourceReference,
            prerequisiteTopic = question.prerequisiteTopic
        )
        val updated = session.responses.toMutableList()
        val idx = updated.indexOfFirst { it.questionId == question.id }
        if (idx >= 0) updated[idx] = record else updated += record
        return session.copy(responses = updated, updatedAtMillis = nowMillis)
    }

    fun buildDiagnosticReport(
        session: AdaptiveSessionSnapshot,
        questionLookup: Map<String, DiagnosticQuestion>,
        curriculumSubjects: List<Subject>,
        nowMillis: Long = System.currentTimeMillis()
    ): DiagnosticReport {
        val attemptId = "diag_${UUID.randomUUID().toString().take(12)}"
        val responseById = session.responses.associateBy { it.questionId }

        // Ensure every asked question has an explicit status (unanswered if never answered)
        val finalizedReviews = session.askedQuestionIds.mapNotNull { qId ->
            responseById[qId] ?: questionLookup[qId]?.let { q ->
                QuestionResponseRecord(
                    questionId = q.id,
                    subjectId = q.subjectId,
                    subjectTitleFa = q.subjectTitleFa,
                    chapterId = q.chapterId,
                    chapterTitleFa = q.chapterTitleFa,
                    lessonId = q.lessonId,
                    lessonTitleFa = q.lessonTitleFa,
                    topicFa = q.topicFa,
                    cognitiveLevel = q.cognitiveLevel.name,
                    difficulty = q.difficulty,
                    promptFa = q.promptFa,
                    userAnswer = "",
                    correctAnswer = q.correctAnswer,
                    status = QuestionResponseStatus.SKIPPED_UNANSWERED.name,
                    explanationFa = q.explanationFa,
                    sourceReference = q.sourceReference,
                    prerequisiteTopic = q.prerequisiteTopic
                )
            }
        }

        val total = finalizedReviews.size.coerceAtLeast(1)
        val correctCount = finalizedReviews.count { it.status == QuestionResponseStatus.ANSWERED_CORRECT.name }
        val incorrectCount = finalizedReviews.count { it.status == QuestionResponseStatus.ANSWERED_INCORRECT.name }
        val unansweredCount = finalizedReviews.count { it.status == QuestionResponseStatus.SKIPPED_UNANSWERED.name }
        val answeredCount = correctCount + incorrectCount
        val scorePercent = ((correctCount * 100) / total).coerceIn(0, 100)
        val answeredAccuracy = if (answeredCount > 0) ((correctCount * 100) / answeredCount).coerceIn(0, 100) else 0

        val masteryLevel = when {
            answeredCount == 0 || (unansweredCount * 100 / total) >= 60 -> MasteryLevel.INCONCLUSIVE
            scorePercent >= 85 && finalizedReviews.any { it.difficulty == 3 && it.status == QuestionResponseStatus.ANSWERED_CORRECT.name } ->
                MasteryLevel.ADVANCED
            scorePercent >= 70 -> MasteryLevel.PROFICIENT
            scorePercent >= 45 -> MasteryLevel.DEVELOPING
            else -> MasteryLevel.FOUNDATIONAL
        }

        val subjectBreakdowns = finalizedReviews.groupBy { it.subjectId }.map { (sid, list) ->
            val corr = list.count { it.status == QuestionResponseStatus.ANSWERED_CORRECT.name }
            val inc = list.count { it.status == QuestionResponseStatus.ANSWERED_INCORRECT.name }
            val unans = list.count { it.status == QuestionResponseStatus.SKIPPED_UNANSWERED.name }
            val pct = ((corr * 100) / list.size.coerceAtLeast(1)).coerceIn(0, 100)
            val ansInSubj = corr + inc
            val label = when {
                ansInSubj == 0 -> "ارزیابی‌نشده"
                pct >= 80 && list.size >= 2 -> "مسلط"
                pct >= 55 -> "نیازمند مرور تکمیلی"
                else -> "نیازمند تقویت اساسی"
            }
            SubjectDiagnosticBreakdown(
                subjectId = sid,
                subjectTitleFa = list.first().subjectTitleFa,
                total = list.size,
                correct = corr,
                incorrect = inc,
                unanswered = unans,
                scorePercent = pct,
                masteryLabelFa = label
            )
        }

        // Group chapter-level stats and distinguish careless mistakes vs real gaps
        val chapterBreakdowns = finalizedReviews.groupBy { it.chapterId }.map { (cid, list) ->
            val corr = list.count { it.status == QuestionResponseStatus.ANSWERED_CORRECT.name }
            val inc = list.count { it.status == QuestionResponseStatus.ANSWERED_INCORRECT.name }
            val unans = list.count { it.status == QuestionResponseStatus.SKIPPED_UNANSWERED.name }
            val ans = corr + inc
            val pct = ((corr * 100) / list.size.coerceAtLeast(1)).coerceIn(0, 100)
            val sid = list.first().subjectId
            val sameSubjectItems = finalizedReviews.filter { it.subjectId == sid }
            val classification = classifyGroupPerformance(
                items = list,
                sameSubjectItems = sameSubjectItems
            )
            ChapterDiagnosticBreakdown(
                subjectId = sid,
                chapterId = cid,
                chapterTitleFa = list.first().chapterTitleFa,
                total = list.size,
                correct = corr,
                incorrect = inc,
                unanswered = unans,
                scorePercent = pct,
                classification = classification.name
            )
        }

        val topicBreakdowns = finalizedReviews.groupBy { "${it.lessonId}::${it.topicFa}" }.map { (_, list) ->
            val corr = list.count { it.status == QuestionResponseStatus.ANSWERED_CORRECT.name }
            val inc = list.count { it.status == QuestionResponseStatus.ANSWERED_INCORRECT.name }
            val unans = list.count { it.status == QuestionResponseStatus.SKIPPED_UNANSWERED.name }
            val pct = ((corr * 100) / list.size.coerceAtLeast(1)).coerceIn(0, 100)
            val sid = list.first().subjectId
            val sameSubjectItems = finalizedReviews.filter { it.subjectId == sid }
            val classification = classifyGroupPerformance(list, sameSubjectItems)
            TopicDiagnosticBreakdown(
                subjectId = sid,
                chapterId = list.first().chapterId,
                lessonId = list.first().lessonId,
                topicFa = list.first().topicFa,
                total = list.size,
                correct = corr,
                incorrect = inc,
                unanswered = unans,
                scorePercent = pct,
                classification = classification.name
            )
        }

        val difficultyBreakdowns = (1..3).map { diff ->
            val list = finalizedReviews.filter { it.difficulty == diff }
            val corr = list.count { it.status == QuestionResponseStatus.ANSWERED_CORRECT.name }
            val inc = list.count { it.status == QuestionResponseStatus.ANSWERED_INCORRECT.name }
            val unans = list.count { it.status == QuestionResponseStatus.SKIPPED_UNANSWERED.name }
            val label = when (diff) {
                1 -> "ساده و پایه"
                2 -> "متوسط و استاندارد"
                else -> "چالشی و پیشرفته"
            }
            DifficultyBreakdown(
                difficulty = diff,
                labelFa = label,
                total = list.size,
                correct = corr,
                incorrect = inc,
                unanswered = unans,
                scorePercent = if (list.isNotEmpty()) (corr * 100) / list.size else 0
            )
        }.filter { it.total > 0 }

        val cognitiveBreakdowns = CognitiveLevel.entries.mapNotNull { level ->
            val list = finalizedReviews.filter { it.cognitiveLevel == level.name }
            if (list.isEmpty()) null
            else {
                val corr = list.count { it.status == QuestionResponseStatus.ANSWERED_CORRECT.name }
                CognitiveBreakdown(
                    cognitiveLevel = level.name,
                    labelFa = level.titleFa,
                    total = list.size,
                    correct = corr,
                    scorePercent = (corr * 100) / list.size
                )
            }
        }

        val strengths = topicBreakdowns
            .filter { it.classification == DiagnosisClassification.MASTERED.name }
            .map { "${it.topicFa} (${PersianUtils.toPersianPercent(it.scorePercent)})" }
            .ifEmpty {
                subjectBreakdowns.filter { it.scorePercent >= 75 && it.correct >= 2 }
                    .map { "${it.subjectTitleFa} (${PersianUtils.toPersianPercent(it.scorePercent)})" }
            }

        val carelessTopics = topicBreakdowns
            .filter { it.classification == DiagnosisClassification.CARELESS_MISTAKE.name }
            .map { it.topicFa }
            .distinct()

        val weaknesses = topicBreakdowns
            .filter {
                it.classification == DiagnosisClassification.REAL_GAP.name ||
                    it.classification == DiagnosisClassification.INSUFFICIENT_DATA.name && it.unanswered > 0 && it.correct == 0
            }
            .map { it.topicFa }
            .distinct()

        val missingPrerequisites = finalizedReviews
            .filter { it.status != QuestionResponseStatus.ANSWERED_CORRECT.name && !it.prerequisiteTopic.isNullOrBlank() }
            .mapNotNull { it.prerequisiteTopic }
            .distinct()

        val lessonExerciseCountMap = curriculumSubjects
            .flatMap { it.chapters }
            .flatMap { it.lessons }
            .associate { it.id to it.exercises.size }

        val subjectTitleMap = curriculumSubjects.associate { it.id to it.titleFa }
        val chapterTitleMap = curriculumSubjects.flatMap { it.chapters }.associate { it.id to it.titleFa }

        val recommendations = topicBreakdowns
            .mapNotNull { topic ->
                val cls = DiagnosisClassification.entries.firstOrNull { it.name == topic.classification }
                    ?: DiagnosisClassification.INSUFFICIENT_DATA
                val matchingReview = finalizedReviews.firstOrNull { it.lessonId == topic.lessonId }
                val subjTitle = subjectTitleMap[topic.subjectId] ?: matchingReview?.subjectTitleFa ?: "درس هدف"
                val chTitle = chapterTitleMap[topic.chapterId] ?: matchingReview?.chapterTitleFa ?: "فصل هدف"
                val lessonTitle = matchingReview?.lessonTitleFa ?: topic.topicFa
                val exCount = (lessonExerciseCountMap[topic.lessonId] ?: 12).coerceAtLeast(10)

                when (cls) {
                    DiagnosisClassification.REAL_GAP -> DiagnosticRecommendation(
                        id = "rec_${attemptId}_${topic.lessonId}",
                        attemptId = attemptId,
                        subjectId = topic.subjectId,
                        subjectTitleFa = subjTitle,
                        chapterId = topic.chapterId,
                        chapterTitleFa = chTitle,
                        lessonId = topic.lessonId,
                        lessonTitleFa = lessonTitle,
                        topicFa = topic.topicFa,
                        classification = cls.name,
                        priority = 1,
                        actionType = if (!matchingReview?.prerequisiteTopic.isNullOrBlank())
                            RecommendationActionType.PREREQUISITE_REFRESHER.name
                        else RecommendationActionType.REBUILD_FOUNDATION.name,
                        reasonFa = "پاسخ‌های نادرست یا نیازمند تقویت در مبحث «${topic.topicFa}» مشاهده شد؛ مطالعه کامل درس‌نامه و حل حداقل ۱۰ تمرین توصیه می‌شود.",
                        targetExerciseCount = exCount,
                        completed = false,
                        reassessmentLabelFa = "ارزیابی مجدد $subjTitle پس از تکمیل درس"
                    )
                    DiagnosisClassification.CARELESS_MISTAKE -> DiagnosticRecommendation(
                        id = "rec_${attemptId}_${topic.lessonId}",
                        attemptId = attemptId,
                        subjectId = topic.subjectId,
                        subjectTitleFa = subjTitle,
                        chapterId = topic.chapterId,
                        chapterTitleFa = chTitle,
                        lessonId = topic.lessonId,
                        lessonTitleFa = lessonTitle,
                        topicFa = topic.topicFa,
                        classification = cls.name,
                        priority = 2,
                        actionType = RecommendationActionType.TARGETED_PRACTICE.name,
                        reasonFa = "در سؤالات هم‌تراز یا دشوارتر عملکرد خوبی داشتید؛ این خطا احتمالاً ناشی از بی‌دقتی بوده و با تمرین سریع برطرف می‌شود.",
                        targetExerciseCount = exCount,
                        completed = false,
                        reassessmentLabelFa = "سنجش دقت در $subjTitle"
                    )
                    DiagnosisClassification.INSUFFICIENT_DATA -> {
                        if (topic.unanswered > 0 || topic.incorrect > 0) {
                            DiagnosticRecommendation(
                                id = "rec_${attemptId}_${topic.lessonId}",
                                attemptId = attemptId,
                                subjectId = topic.subjectId,
                                subjectTitleFa = subjTitle,
                                chapterId = topic.chapterId,
                                chapterTitleFa = chTitle,
                                lessonId = topic.lessonId,
                                lessonTitleFa = lessonTitle,
                                topicFa = topic.topicFa,
                                classification = cls.name,
                                priority = 2,
                                actionType = RecommendationActionType.CONCEPT_REVIEW.name,
                                reasonFa = "به دلیل کمبود شواهد یا رد شدن سؤال در «${topic.topicFa}»، مرور کوتاه درس و ارزیابی تکمیلی پیشنهاد می‌شود.",
                                targetExerciseCount = exCount,
                                completed = false,
                                reassessmentLabelFa = "تکمیل ارزیابی $subjTitle"
                            )
                        } else null
                    }
                    DiagnosisClassification.MASTERED -> null // Do NOT force mastered topics into basic repetition!
                }
            }
            .sortedBy { it.priority }

        return DiagnosticReport(
            attemptId = attemptId,
            titleFa = session.titleFa,
            mode = session.mode,
            grade = session.grade,
            trackId = session.trackId,
            subjectIds = session.subjectIds,
            totalQuestions = finalizedReviews.size,
            answeredCount = answeredCount,
            correctCount = correctCount,
            incorrectCount = incorrectCount,
            unansweredCount = unansweredCount,
            scorePercent = scorePercent,
            answeredAccuracyPercent = answeredAccuracy,
            durationSeconds = session.elapsedSeconds.coerceAtLeast(1),
            masteryLevel = masteryLevel.name,
            subjectBreakdowns = subjectBreakdowns,
            chapterBreakdowns = chapterBreakdowns,
            topicBreakdowns = topicBreakdowns,
            difficultyBreakdowns = difficultyBreakdowns,
            cognitiveBreakdowns = cognitiveBreakdowns,
            strengths = strengths,
            weaknesses = weaknesses,
            carelessMistakeTopics = carelessTopics,
            missingPrerequisites = missingPrerequisites,
            recommendations = recommendations,
            questionReviews = finalizedReviews,
            createdAtMillis = nowMillis
        )
    }

    /**
     * Classifies mastery without drawing overconfident conclusions from a single question or speed alone.
     */
    fun classifyGroupPerformance(
        items: List<QuestionResponseRecord>,
        sameSubjectItems: List<QuestionResponseRecord>
    ): DiagnosisClassification {
        val answered = items.filter { it.status != QuestionResponseStatus.SKIPPED_UNANSWERED.name }
        val correct = items.count { it.status == QuestionResponseStatus.ANSWERED_CORRECT.name }
        val incorrect = items.count { it.status == QuestionResponseStatus.ANSWERED_INCORRECT.name }

        if (answered.isEmpty()) return DiagnosisClassification.INSUFFICIENT_DATA

        // If >= 2 questions answered in this group with >=75% accuracy -> MASTERED
        if (answered.size >= 2 && (correct * 100 / items.size) >= 75) {
            return DiagnosisClassification.MASTERED
        }

        // Single question answered correctly -> do NOT claim permanent mastery without wider subject support
        if (items.size == 1 && correct == 1) {
            val subjectCorrect = sameSubjectItems.count { it.status == QuestionResponseStatus.ANSWERED_CORRECT.name }
            val subjectAnswered = sameSubjectItems.count { it.status != QuestionResponseStatus.SKIPPED_UNANSWERED.name }
            return if (subjectAnswered >= 3 && (subjectCorrect * 100 / subjectAnswered) >= 75) {
                DiagnosisClassification.MASTERED
            } else {
                DiagnosisClassification.INSUFFICIENT_DATA
            }
        }

        // Careless mistake check: isolated miss on easy/medium item while proving higher/same-topic mastery
        if (incorrect == 1 && (correct >= 1 || sameSubjectItems.count {
                it.status == QuestionResponseStatus.ANSWERED_CORRECT.name && it.difficulty >= 2
            } >= 2)
        ) {
            val missedItem = items.firstOrNull { it.status == QuestionResponseStatus.ANSWERED_INCORRECT.name }
            val hasHarderSuccessInSameSubject = sameSubjectItems.any {
                it.status == QuestionResponseStatus.ANSWERED_CORRECT.name &&
                    it.difficulty > (missedItem?.difficulty ?: 1)
            }
            if (missedItem != null && missedItem.difficulty <= 2 && hasHarderSuccessInSameSubject) {
                return DiagnosisClassification.CARELESS_MISTAKE
            }
        }

        if (incorrect >= 1) return DiagnosisClassification.REAL_GAP
        return DiagnosisClassification.INSUFFICIENT_DATA
    }

    fun buildPersonalizedPlan(
        grade: Int,
        trackId: String,
        selectedSubjectIds: List<String>,
        subjects: List<Subject>,
        latestReport: DiagnosticReport?,
        lessonProgress: Map<String, LessonProgressDoc>
    ): PersonalizedPlanOverview {
        val scopedSubjects = subjects.filter {
            selectedSubjectIds.isEmpty() || it.id in selectedSubjectIds
        }.ifEmpty { subjects }

        if (latestReport == null) {
            // Standard curriculum-ordered path when diagnostic was skipped (never claims mastery or blocks access!)
            val standardSteps = scopedSubjects.flatMap { subject ->
                subject.chapters.take(2).flatMap { chapter ->
                    chapter.lessons.take(2).map { lesson ->
                        val prog = lessonProgress[lesson.id]
                        val completed = prog?.status == LessonNodeStatus.COMPLETED.name ||
                            prog?.status == LessonNodeStatus.PERFECT.name
                        PersonalizedPathStep(
                            stepId = "std_${lesson.id}",
                            subjectId = subject.id,
                            subjectTitleFa = subject.titleFa,
                            chapterId = chapter.id,
                            chapterTitleFa = chapter.titleFa,
                            lessonId = lesson.id,
                            lessonTitleFa = lesson.titleFa,
                            reasonFa = "مسیر استاندارد کتاب درسی پایه ${PersianUtils.toPersianInt(grade)} (بدون آزمون تعیین سطح — دسترسی آزاد)",
                            statusBadgeFa = if (completed) "تکمیل‌شده ✓" else "آماده یادگیری",
                            isPriorityReview = false,
                            isMasteredTopic = completed,
                            exerciseCount = lesson.exercises.size
                        )
                    }
                }
            }
            return PersonalizedPlanOverview(
                isFromDiagnostic = false,
                headerTitleFa = "برنامه استاندارد کتاب‌های درسی پایه ${PersianUtils.toPersianInt(grade)}",
                headerSubtitleFa = "تمام درس‌ها و تمرین‌ها بدون نیاز به آزمون تعیین سطح در دسترس شما هستند. هر زمان بخواهید می‌توانید ارزیابی سطح اختیاری بدهید.",
                latestReport = null,
                steps = standardSteps,
                masteredTopics = emptyList(),
                reviewTopics = emptyList(),
                nextReassessmentSubjectId = scopedSubjects.firstOrNull()?.id
            )
        }

        val masteredTopicSet = latestReport.topicBreakdowns
            .filter { it.classification == DiagnosisClassification.MASTERED.name }
            .map { it.lessonId }
            .toSet()

        val lessonLookup = subjects.flatMap { s ->
            s.chapters.flatMap { c ->
                c.lessons.map { l -> Triple(s, c, l) }
            }
        }.associateBy { it.third.id }

        val gapSteps = latestReport.recommendations.map { rec ->
            val prog = lessonProgress[rec.lessonId]
            val done = rec.completed || prog?.status == LessonNodeStatus.COMPLETED.name ||
                prog?.status == LessonNodeStatus.PERFECT.name
            PersonalizedPathStep(
                stepId = rec.id,
                subjectId = rec.subjectId,
                subjectTitleFa = rec.subjectTitleFa,
                chapterId = rec.chapterId,
                chapterTitleFa = rec.chapterTitleFa,
                lessonId = rec.lessonId,
                lessonTitleFa = rec.lessonTitleFa,
                reasonFa = rec.reasonFa,
                statusBadgeFa = if (done) "مرور انجام شد ✓" else RecommendationActionType.entries.firstOrNull { it.name == rec.actionType }?.titleFa ?: "توصیه اولویت‌دار",
                isPriorityReview = !done,
                isMasteredTopic = done,
                exerciseCount = rec.targetExerciseCount
            )
        }

        // Next advancement lessons in subjects where basics are already mastered (skip basic repetition!)
        val advancementSteps = scopedSubjects.flatMap { subject ->
            subject.chapters.flatMap { chapter ->
                chapter.lessons.filter { it.id !in masteredTopicSet && gapSteps.none { g -> g.lessonId == it.id } }
                    .take(1)
                    .map { lesson ->
                        val prog = lessonProgress[lesson.id]
                        val completed = prog?.status == LessonNodeStatus.COMPLETED.name ||
                            prog?.status == LessonNodeStatus.PERFECT.name
                        PersonalizedPathStep(
                            stepId = "adv_${lesson.id}",
                            subjectId = subject.id,
                            subjectTitleFa = subject.titleFa,
                            chapterId = chapter.id,
                            chapterTitleFa = chapter.titleFa,
                            lessonId = lesson.id,
                            lessonTitleFa = lesson.titleFa,
                            reasonFa = "گام بعدی پیشرفته متناسب با مباحث تسلط‌یافته در ${subject.titleFa}",
                            statusBadgeFa = if (completed) "تکمیل‌شده ✓" else "پیشروی در مسیر",
                            isPriorityReview = false,
                            isMasteredTopic = completed,
                            exerciseCount = lesson.exercises.size
                        )
                    }
            }
        }.take(6)

        val masteredLabels = latestReport.topicBreakdowns
            .filter { it.classification == DiagnosisClassification.MASTERED.name }
            .map { topic ->
                val title = lessonLookup[topic.lessonId]?.third?.titleFa ?: topic.topicFa
                "$title (${PersianUtils.toPersianPercent(topic.scorePercent)})"
            }

        return PersonalizedPlanOverview(
            isFromDiagnostic = true,
            headerTitleFa = "مسیر یادگیری شخصی‌سازی‌شده بر اساس کارنامه",
            headerSubtitleFa = "تسلط کلی: ${PersianUtils.toPersianPercent(latestReport.scorePercent)} (${MasteryLevel.entries.firstOrNull { it.name == latestReport.masteryLevel }?.titleFa ?: ""}) • مباحث تسلط‌یافته بدون تکرار اضافی علامت‌گذاری شده‌اند.",
            latestReport = latestReport,
            steps = gapSteps + advancementSteps,
            masteredTopics = masteredLabels,
            reviewTopics = latestReport.weaknesses,
            nextReassessmentSubjectId = latestReport.recommendations.firstOrNull { !it.completed }?.subjectId
                ?: latestReport.subjectIds.firstOrNull()
        )
    }

    fun compareAttempts(
        previous: DiagnosticReport,
        latest: DiagnosticReport
    ): AttemptComparisonSummary {
        val prevSubjects = previous.subjectBreakdowns.associateBy { it.subjectId }
        val improvedSubjects = latest.subjectBreakdowns.mapNotNull { cur ->
            val prev = prevSubjects[cur.subjectId]
            if (prev != null && cur.scorePercent > prev.scorePercent) {
                "${cur.subjectTitleFa}: ${PersianUtils.toPersianPercent(prev.scorePercent)} ← ${PersianUtils.toPersianPercent(cur.scorePercent)}"
            } else null
        }

        val prevTopics = previous.topicBreakdowns.associateBy { it.topicFa }
        val improvedTopics = mutableListOf<String>()
        val newlyMastered = mutableListOf<String>()
        latest.topicBreakdowns.forEach { cur ->
            val prev = prevTopics[cur.topicFa]
            if (prev != null && cur.scorePercent > prev.scorePercent) {
                improvedTopics += "${cur.topicFa} (+${PersianUtils.toPersianPercent(cur.scorePercent - prev.scorePercent)})"
            }
            if (prev != null &&
                prev.classification != DiagnosisClassification.MASTERED.name &&
                cur.classification == DiagnosisClassification.MASTERED.name
            ) {
                newlyMastered += cur.topicFa
            }
        }

        return AttemptComparisonSummary(
            previousAttemptId = previous.attemptId,
            latestAttemptId = latest.attemptId,
            previousScorePercent = previous.scorePercent,
            latestScorePercent = latest.scorePercent,
            scoreDelta = latest.scorePercent - previous.scorePercent,
            improvedSubjects = improvedSubjects,
            improvedTopics = improvedTopics,
            remainingWeakTopics = latest.weaknesses,
            newlyMasteredTopics = newlyMastered
        )
    }
}
