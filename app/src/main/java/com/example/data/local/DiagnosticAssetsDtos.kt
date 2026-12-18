package com.example.data.local

import com.example.core.ContentVerificationStatus
import com.example.domain.assessment.CognitiveLevel
import com.example.domain.assessment.DiagnosticQuestion
import com.example.domain.model.ExerciseType
import com.example.domain.model.MatchingPair
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DiagnosticGradeBankJson(
    val grade: Int,
    val questions: List<DiagnosticQuestionJson> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DiagnosticQuestionJson(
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
    val cognitiveLevel: String = CognitiveLevel.CONCEPTUAL.name,
    val type: String = ExerciseType.MULTIPLE_CHOICE.name,
    val difficulty: Int = 2,
    val promptFa: String,
    val mathExpression: String? = null,
    val diagramDescription: String? = null,
    val audioTranscriptFa: String? = null,
    val options: List<String> = emptyList(),
    val matchingPairs: List<MatchingPairJson> = emptyList(),
    val orderingItems: List<String> = emptyList(),
    val stepPrompts: List<String> = emptyList(),
    val correctAnswer: String,
    val acceptableAnswers: List<String> = emptyList(),
    val hintFa: String = "",
    val explanationFa: String,
    val sourceReference: String,
    val verificationStatus: String = ContentVerificationStatus.VERIFIED_TEXTBOOK.name
)

fun DiagnosticQuestionJson.toDomain(): DiagnosticQuestion = DiagnosticQuestion(
    id = id,
    grade = grade,
    trackIds = trackIds,
    subjectId = subjectId,
    subjectTitleFa = subjectTitleFa,
    chapterId = chapterId,
    chapterTitleFa = chapterTitleFa,
    lessonId = lessonId,
    lessonTitleFa = lessonTitleFa,
    topicFa = topicFa,
    learningObjective = learningObjective,
    prerequisiteTopic = prerequisiteTopic,
    cognitiveLevel = CognitiveLevel.fromRaw(cognitiveLevel),
    type = ExerciseType.entries.firstOrNull { it.name == type } ?: ExerciseType.MULTIPLE_CHOICE,
    difficulty = difficulty.coerceIn(1, 3),
    promptFa = promptFa,
    mathExpression = mathExpression,
    diagramDescription = diagramDescription,
    audioTranscriptFa = audioTranscriptFa,
    options = options,
    matchingPairs = matchingPairs.map { MatchingPair(it.left, it.right) },
    orderingItems = orderingItems,
    stepPrompts = stepPrompts,
    correctAnswer = correctAnswer,
    acceptableAnswers = acceptableAnswers,
    hintFa = hintFa,
    explanationFa = explanationFa,
    sourceReference = sourceReference,
    verificationStatus = ContentVerificationStatus.entries.firstOrNull { it.name == verificationStatus }
        ?: ContentVerificationStatus.VERIFIED_TEXTBOOK
)
