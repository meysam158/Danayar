package com.example.data.local

import com.example.core.ContentVerificationStatus
import com.example.core.OfficialSourcesPolicy
import com.example.core.SourceRightsStatus
import com.example.core.TextbookSource
import com.example.domain.model.Chapter
import com.example.domain.model.DefinitionItem
import com.example.domain.model.ExamDefinition
import com.example.domain.model.ExamType
import com.example.domain.model.Exercise
import com.example.domain.model.ExerciseType
import com.example.domain.model.Flashcard
import com.example.domain.model.Lesson
import com.example.domain.model.MatchingPair
import com.example.domain.model.Subject
import com.example.domain.model.TextbookExample
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GradeCurriculumJson(
    val grade: Int,
    val subjects: List<SubjectJson> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SubjectJson(
    val id: String,
    val titleFa: String,
    val grade: Int,
    val trackIds: List<String> = emptyList(),
    val iconKey: String = "menu_book",
    val accentColorHex: Long = 0xFF2878C7,
    val textbookSource: TextbookSourceJson,
    val chapters: List<ChapterJson> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TextbookSourceJson(
    val bookId: String,
    val bookCode: String,
    val title: String,
    val grade: Int,
    val trackId: String,
    val subjectId: String,
    val academicYear: String = "۱۴۰۴-۱۴۰۳",
    val editionYear: String = "چاپ ۱۴۰۳",
    val publisherName: String = "شرکت چاپ و نشر کتاب‌های درسی ایران",
    val officialUrl: String,
    val oerpReferenceUrl: String = OfficialSourcesPolicy.OERP_BASE_URL,
    val sha256Checksum: String = "",
    val totalPages: Int,
    val processedPages: Int,
    val totalChapters: Int,
    val coveredChapters: Int,
    val extractedDiagramsCount: Int = 0,
    val extractedTablesCount: Int = 0,
    val verifiedAnswerKeysCount: Int = 0,
    val pendingReviewItemsCount: Int = 0,
    val rightsStatus: String = SourceRightsStatus.PUBLIC_REFERENCE_INDEXED.name,
    val missingSectionsNote: String? = null
)

@JsonClass(generateAdapter = true)
data class DefinitionItemJson(
    val term: String,
    val definition: String
)

@JsonClass(generateAdapter = true)
data class ChapterJson(
    val id: String,
    val subjectId: String,
    val number: Int,
    val titleFa: String,
    val descriptionFa: String = "",
    val pageRange: String = "",
    val verificationStatus: String = ContentVerificationStatus.VERIFIED_TEXTBOOK.name,
    val introductionFa: String = "",
    val topicsList: List<String> = emptyList(),
    val importantDefinitions: List<DefinitionItemJson> = emptyList(),
    val keyPoints: List<String> = emptyList(),
    val commonMistakes: List<String> = emptyList(),
    val selfAssessmentPrompt: String = "",
    val chapterExamId: String? = null,
    val isContentComplete: Boolean = false,
    val lessons: List<LessonJson> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TextbookExampleJson(
    val titleFa: String,
    val problemText: String,
    val mathFormula: String? = null,
    val solutionSteps: List<String> = emptyList(),
    val pageNumber: Int = 1
)

@JsonClass(generateAdapter = true)
data class LessonJson(
    val id: String,
    val chapterId: String,
    val subjectId: String,
    val grade: Int,
    val orderIndex: Int = 1,
    val titleFa: String,
    val pageNumber: Int = 1,
    val sectionHeading: String = "",
    val verificationStatus: String = ContentVerificationStatus.VERIFIED_TEXTBOOK.name,
    val learningObjectives: List<String> = emptyList(),
    val explanationParagraphs: List<String> = emptyList(),
    val keyFormulas: List<String> = emptyList(),
    val importantDefinitions: List<DefinitionItemJson> = emptyList(),
    val commonMistakes: List<String> = emptyList(),
    val keyPoints: List<String> = emptyList(),
    val examPreparationNotes: List<String> = emptyList(),
    val diagramNotes: List<String> = emptyList(),
    val workedExamples: List<TextbookExampleJson> = emptyList(),
    val revisionSummary: String = "",
    val estimatedMinutes: Int = 10,
    val xpReward: Int = 40,
    val exercises: List<ExerciseJson> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MatchingPairJson(
    val left: String,
    val right: String
)

@JsonClass(generateAdapter = true)
data class ExerciseJson(
    val id: String,
    val lessonId: String,
    val type: String,
    val difficulty: Int = 1,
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
    val explanationFa: String = "",
    val sourceReference: String = "",
    val verificationStatus: String = ContentVerificationStatus.AUTHORED_PRACTICE.name,
    val distractorExplanations: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class FlashcardJson(
    val id: String,
    val subjectId: String,
    val grade: Int,
    val frontFa: String,
    val mathFront: String? = null,
    val backFa: String,
    val mathBack: String? = null,
    val sourceReference: String = "",
    val verificationStatus: String = ContentVerificationStatus.VERIFIED_TEXTBOOK.name
)

@JsonClass(generateAdapter = true)
data class ExamJson(
    val id: String,
    val titleFa: String,
    val examType: String,
    val subjectId: String,
    val grade: Int,
    val durationMinutes: Int = 15,
    val descriptionFa: String = "",
    val sourceNote: String = "",
    val questionIds: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class FlashcardsAndExamsJson(
    val flashcards: List<FlashcardJson> = emptyList(),
    val exams: List<ExamJson> = emptyList()
)

private fun parseVerificationStatus(raw: String): ContentVerificationStatus =
    ContentVerificationStatus.entries.firstOrNull { it.name == raw }
        ?: ContentVerificationStatus.AUTHORED_PRACTICE

private fun parseRightsStatus(raw: String): SourceRightsStatus =
    SourceRightsStatus.entries.firstOrNull { it.name == raw }
        ?: SourceRightsStatus.PUBLIC_REFERENCE_INDEXED

private fun parseExerciseType(raw: String): ExerciseType =
    ExerciseType.entries.firstOrNull { it.name == raw }
        ?: ExerciseType.MULTIPLE_CHOICE

private fun parseExamType(raw: String): ExamType =
    ExamType.entries.firstOrNull { it.name == raw }
        ?: ExamType.PRACTICE

fun SubjectJson.toDomain(): Subject = Subject(
    id = id,
    titleFa = titleFa,
    grade = grade,
    trackIds = trackIds,
    iconKey = iconKey,
    accentColorHex = accentColorHex,
    textbookSource = textbookSource.toDomain(),
    chapters = chapters.map { it.toDomain() }
)

fun TextbookSourceJson.toDomain(): TextbookSource = TextbookSource(
    bookId = bookId,
    bookCode = bookCode,
    title = title,
    grade = grade,
    trackId = trackId,
    subjectId = subjectId,
    academicYear = academicYear,
    editionYear = editionYear,
    publisherName = publisherName,
    officialUrl = officialUrl,
    oerpReferenceUrl = oerpReferenceUrl,
    sha256Checksum = sha256Checksum,
    totalPages = totalPages,
    processedPages = processedPages,
    totalChapters = totalChapters,
    coveredChapters = coveredChapters,
    extractedDiagramsCount = extractedDiagramsCount,
    extractedTablesCount = extractedTablesCount,
    verifiedAnswerKeysCount = verifiedAnswerKeysCount,
    pendingReviewItemsCount = pendingReviewItemsCount,
    rightsStatus = parseRightsStatus(rightsStatus),
    missingSectionsNote = missingSectionsNote
)

fun DefinitionItemJson.toDomain(): DefinitionItem = DefinitionItem(
    term = term,
    definition = definition
)

fun ChapterJson.toDomain(): Chapter = Chapter(
    id = id,
    subjectId = subjectId,
    number = number,
    titleFa = titleFa,
    descriptionFa = descriptionFa,
    pageRange = pageRange,
    verificationStatus = parseVerificationStatus(verificationStatus),
    lessons = lessons.map { it.toDomain() },
    introductionFa = introductionFa,
    topicsList = topicsList,
    importantDefinitions = importantDefinitions.map { it.toDomain() },
    keyPoints = keyPoints,
    commonMistakes = commonMistakes,
    selfAssessmentPrompt = selfAssessmentPrompt,
    chapterExamId = chapterExamId,
    isContentComplete = isContentComplete
)

fun TextbookExampleJson.toDomain(): TextbookExample = TextbookExample(
    titleFa = titleFa,
    problemText = problemText,
    mathFormula = mathFormula,
    solutionSteps = solutionSteps,
    pageNumber = pageNumber
)

fun LessonJson.toDomain(): Lesson = Lesson(
    id = id,
    chapterId = chapterId,
    subjectId = subjectId,
    grade = grade,
    orderIndex = orderIndex,
    titleFa = titleFa,
    pageNumber = pageNumber,
    sectionHeading = sectionHeading,
    verificationStatus = parseVerificationStatus(verificationStatus),
    learningObjectives = learningObjectives,
    explanationParagraphs = explanationParagraphs,
    keyFormulas = keyFormulas,
    workedExamples = workedExamples.map { it.toDomain() },
    revisionSummary = revisionSummary,
    exercises = exercises.map { it.toDomain() },
    estimatedMinutes = estimatedMinutes,
    xpReward = xpReward,
    importantDefinitions = importantDefinitions.map { it.toDomain() },
    commonMistakes = commonMistakes,
    keyPoints = keyPoints,
    examPreparationNotes = examPreparationNotes,
    diagramNotes = diagramNotes
)

fun ExerciseJson.toDomain(): Exercise = Exercise(
    id = id,
    lessonId = lessonId,
    type = parseExerciseType(type),
    difficulty = difficulty,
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
    verificationStatus = parseVerificationStatus(verificationStatus),
    distractorExplanations = distractorExplanations
)

fun FlashcardJson.toDomain(): Flashcard = Flashcard(
    id = id,
    subjectId = subjectId,
    grade = grade,
    frontFa = frontFa,
    mathFront = mathFront,
    backFa = backFa,
    mathBack = mathBack,
    sourceReference = sourceReference,
    verificationStatus = parseVerificationStatus(verificationStatus)
)

fun ExamJson.toDomain(exerciseLookup: Map<String, Exercise>): ExamDefinition = ExamDefinition(
    id = id,
    titleFa = titleFa,
    examType = parseExamType(examType),
    subjectId = subjectId,
    grade = grade,
    durationMinutes = durationMinutes,
    descriptionFa = descriptionFa,
    sourceNote = sourceNote,
    questions = questionIds.mapNotNull { exerciseLookup[it] }
)
