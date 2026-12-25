package com.example.data.local

import android.content.Context
import com.example.core.ContentVerificationStatus
import com.example.core.CoverageSummaryStats
import com.example.core.GradeCoverageStat
import com.example.core.PersianUtils
import com.example.core.TextbookSource
import com.example.domain.model.AcademicTrack
import com.example.domain.model.Chapter
import com.example.domain.model.CurriculumSearchHit
import com.example.domain.model.ExamDefinition
import com.example.domain.model.ExamType
import com.example.domain.model.Exercise
import com.example.domain.model.Flashcard
import com.example.domain.model.Lesson
import com.example.domain.model.SearchHitKind
import com.example.domain.model.Subject
import com.squareup.moshi.Moshi
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

class TextbookCurriculumRepository(
    private val context: Context? = null
) {

    private val moshi: Moshi = Moshi.Builder().build()
    private val gradeCache = ConcurrentHashMap<Int, List<Subject>>()

    private val subjects: List<Subject>
        get() = (7..12).flatMap { getSubjectsForGrade(it) }

    private val exerciseById: Map<String, Exercise> by lazy {
        subjects.asSequence()
            .flatMap { it.chapters.asSequence() }
            .flatMap { it.lessons.asSequence() }
            .flatMap { it.exercises.asSequence() }
            .associateBy { it.id }
    }
    private val flashcardsAndExams: Pair<List<Flashcard>, List<ExamDefinition>> by lazy {
        loadFlashcardsAndExams()
    }
    private val flashcards: List<Flashcard> by lazy { flashcardsAndExams.first }
    private val examDefinitions: List<ExamDefinition> by lazy { flashcardsAndExams.second }
    private val MIN_EXAM_QUESTIONS = 15
    private val dynamicPracticeExams = ConcurrentHashMap<String, ExamDefinition>()

    suspend fun warmUpAll() = withContext(Dispatchers.IO) {
        for (grade in 7..12) {
            getSubjectsForGrade(grade)
        }
        flashcardsAndExams
    }

    private fun openAssetText(relativePath: String): String? {
        val ctx = context
        if (ctx != null) {
            runCatching {
                ctx.assets.open(relativePath).bufferedReader(Charsets.UTF_8).use { return it.readText() }
            }
        }
        val fileCandidates = listOf(
            File("src/main/assets/$relativePath"),
            File("app/src/main/assets/$relativePath"),
            File("../app/src/main/assets/$relativePath")
        )
        for (candidate in fileCandidates) {
            if (candidate.exists() && candidate.isFile) {
                return candidate.readText(Charsets.UTF_8)
            }
        }
        javaClass.classLoader?.getResourceAsStream("assets/$relativePath")?.use { stream ->
            return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        return null
    }

    private fun loadSubjectsForGrade(grade: Int): List<Subject> {
        val fileName = "curriculum/grade_${grade.toString().padStart(2, '0')}.json"
        val json = openAssetText(fileName) ?: return emptyList()
        val adapter = moshi.adapter(GradeCurriculumJson::class.java)
        val parsed = adapter.fromJson(json) ?: return emptyList()
        return parsed.subjects.map { it.toDomain() }
    }

    private fun loadFlashcardsAndExams(): Pair<List<Flashcard>, List<ExamDefinition>> {
        val adapter = moshi.adapter(FlashcardsAndExamsJson::class.java)
        val json = openAssetText("curriculum/flashcards_and_exams.json")
            ?: return emptyList<Flashcard>() to emptyList()
        val parsed = adapter.fromJson(json) ?: return emptyList<Flashcard>() to emptyList()
        val cards = parsed.flashcards.map { it.toDomain() }
        val exams = parsed.exams.map { it.toDomain(exerciseById) }
            .filter { it.questions.isNotEmpty() }
            .map { fillExam(it) }
        return cards to exams
    }

    /** Tops up short exams to 15 questions from the same subject, keeping the authored ones first. */
    private fun fillExam(exam: ExamDefinition): ExamDefinition {
        if (exam.questions.size >= MIN_EXAM_QUESTIONS) return exam
        val subject = subjects.firstOrNull { it.id == exam.subjectId } ?: return exam
        val usedIds = exam.questions.map { it.id }.toSet()
        // Math 7 chapter exams draw only from their own chapter.
        val chapters = if (exam.examType == ExamType.CHAPTER && subject.id == "math_7") {
            subject.chapters.filter { c -> c.lessons.any { l -> l.exercises.any { it.id in usedIds } } }
        } else {
            subject.chapters
        }
        val extra = chapters
            .flatMap { it.lessons }
            .flatMap { it.exercises }
            .distinctBy { it.id }
            .filterNot { it.id in usedIds }
            .shuffled(Random(exam.id.hashCode()))
            .take(MIN_EXAM_QUESTIONS - exam.questions.size)
        val questions = exam.questions + extra
        return exam.copy(
            questions = questions,
            durationMinutes = maxOf(exam.durationMinutes, questions.size * 2)
        )
    }

    fun getAllSubjects(): List<Subject> = subjects

    fun getAllSources(): List<TextbookSource> = subjects.map { it.textbookSource }

    fun getSubjectsForGrade(grade: Int): List<Subject> {
        val validGrade = grade.coerceIn(7, 12)
        return gradeCache.getOrPut(validGrade) { loadSubjectsForGrade(validGrade) }
    }

    fun getSubjectsForGradeAndTrack(grade: Int, trackId: String): List<Subject> {
        val gradeSubjects = getSubjectsForGrade(grade)
        val exact = gradeSubjects.filter { s ->
            trackId == AcademicTrack.GENERAL.id || trackId in s.trackIds
        }
        // Never leak subjects from another academic track when this track has no entries.
        return exact
    }

    fun getSubjectById(subjectId: String): Subject? =
        subjects.firstOrNull { it.id == subjectId }

    fun getChapterById(chapterId: String): Pair<Subject, Chapter>? {
        for (subject in subjects) {
            val ch = subject.chapters.firstOrNull { it.id == chapterId }
            if (ch != null) return subject to ch
        }
        return null
    }

    fun getLessonById(lessonId: String): Lesson? =
        subjects.asSequence()
            .flatMap { it.chapters.asSequence() }
            .flatMap { it.lessons.asSequence() }
            .firstOrNull { it.id == lessonId }

    fun getAllLessons(): List<Lesson> =
        subjects.flatMap { it.chapters }.flatMap { it.lessons }

    fun getFlashcardsForSubject(subjectId: String?): List<Flashcard> =
        if (subjectId.isNullOrBlank()) flashcards
        else flashcards.filter { it.subjectId == subjectId }

    fun getFlashcardsForGrade(grade: Int?): List<Flashcard> =
        if (grade == null) flashcards
        else flashcards.filter { it.grade == grade }

    fun getExams(): List<ExamDefinition> = examDefinitions

    fun getExamById(examId: String): ExamDefinition? =
        dynamicPracticeExams[examId] ?: examDefinitions.firstOrNull { it.id == examId }

    fun buildRandomPracticeExam(
        grade: Int? = null,
        trackId: String? = null,
        subjectId: String? = null,
        count: Int = 8,
        seed: Long = System.currentTimeMillis()
    ): ExamDefinition {
        val candidateSubjects = subjects.filter { s ->
            (grade == null || s.grade == grade) &&
                (trackId.isNullOrBlank() || trackId == AcademicTrack.GENERAL.id || trackId in s.trackIds) &&
                (subjectId.isNullOrBlank() || s.id == subjectId)
        }.ifEmpty { subjects.filter { grade == null || it.grade == grade }.ifEmpty { subjects } }

        val pool = candidateSubjects
            .flatMap { it.chapters }
            .flatMap { it.lessons }
            .flatMap { it.exercises }
            .distinctBy { it.id }

        val rng = Random(seed)
        val picked = pool.shuffled(rng).take(count.coerceIn(1, pool.size.coerceAtLeast(1)))
        val targetGrade = grade ?: candidateSubjects.firstOrNull()?.grade ?: 10
        val targetSubject = candidateSubjects.firstOrNull()
        val examId = "exam_practice_${targetGrade}_${seed}"
        val exam = ExamDefinition(
            id = examId,
            titleFa = when {
                subjectId != null && targetSubject != null -> "آزمون تمرینی هوشمند ${targetSubject.titleFa}"
                grade != null -> "آزمون تمرینی هوشمند پایه ${PersianUtils.toPersianInt(grade)}"
                else -> "آزمون تمرینی هوشمند جامع"
            },
            examType = ExamType.PRACTICE,
            subjectId = targetSubject?.id ?: "math_10",
            grade = targetGrade,
            durationMinutes = (picked.size * 2).coerceIn(5, 30),
            descriptionFa = "مجموعه تصادفی منتخب از بانک سؤالات کتاب‌های درسی برای سنجش آمادگی شما.",
            sourceNote = "ترکیب تصادفی تمرین‌های کتاب درسی و تمرین‌های تألیفی هم‌تراز",
            questions = picked
        )
        dynamicPracticeExams[examId] = exam
        return exam
    }

    fun searchCurriculum(
        query: String,
        gradeFilter: Int? = null,
        trackFilter: String? = null
    ): List<CurriculumSearchHit> {
        val cleanQuery = PersianUtils.normalizePersianText(query).lowercase().trim()
        if (cleanQuery.isBlank()) return emptyList()
        val hits = mutableListOf<Pair<Int, CurriculumSearchHit>>()

        val scopedSubjects = subjects.filter { s ->
            (gradeFilter == null || s.grade == gradeFilter) &&
                (trackFilter.isNullOrBlank() || trackFilter == AcademicTrack.GENERAL.id || trackFilter in s.trackIds)
        }

        for (subject in scopedSubjects) {
            val normSubj = PersianUtils.normalizePersianText(subject.titleFa).lowercase()
            if (normSubj.contains(cleanQuery) || subject.textbookSource.bookCode.contains(cleanQuery)) {
                hits += 100 to CurriculumSearchHit(
                    kind = SearchHitKind.SUBJECT,
                    grade = subject.grade,
                    subjectId = subject.id,
                    subjectTitleFa = subject.titleFa,
                    titleFa = subject.titleFa,
                    subtitleFa = "پایه ${PersianUtils.toPersianInt(subject.grade)} • کد ${PersianUtils.toPersianDigits(subject.textbookSource.bookCode)} • ${PersianUtils.toPersianInt(subject.chapters.size)} فصل",
                    verificationStatus = if (subject.textbookSource.isComplete)
                        ContentVerificationStatus.VERIFIED_TEXTBOOK
                    else ContentVerificationStatus.INCOMPLETE_COVERAGE
                )
            }
            for (chapter in subject.chapters) {
                val normCh = PersianUtils.normalizePersianText("${chapter.titleFa} ${chapter.descriptionFa}").lowercase()
                if (normCh.contains(cleanQuery)) {
                    hits += 80 to CurriculumSearchHit(
                        kind = SearchHitKind.CHAPTER,
                        grade = subject.grade,
                        subjectId = subject.id,
                        subjectTitleFa = subject.titleFa,
                        chapterId = chapter.id,
                        titleFa = "فصل ${PersianUtils.toPersianInt(chapter.number)}: ${chapter.titleFa}",
                        subtitleFa = "${subject.titleFa} • صفحات ${chapter.pageRange}",
                        verificationStatus = chapter.verificationStatus
                    )
                }
                for (def in chapter.importantDefinitions) {
                    val normDef = PersianUtils.normalizePersianText("${def.term} ${def.definition}").lowercase()
                    if (normDef.contains(cleanQuery)) {
                        hits += 70 to CurriculumSearchHit(
                            kind = SearchHitKind.DEFINITION,
                            grade = subject.grade,
                            subjectId = subject.id,
                            subjectTitleFa = subject.titleFa,
                            chapterId = chapter.id,
                            titleFa = def.term,
                            subtitleFa = "${subject.titleFa} • فصل ${PersianUtils.toPersianInt(chapter.number)}: ${def.definition}",
                            verificationStatus = chapter.verificationStatus
                        )
                    }
                }
                for (lesson in chapter.lessons) {
                    val normLesson = PersianUtils.normalizePersianText(
                        "${lesson.titleFa} ${lesson.revisionSummary} ${lesson.keyFormulas.joinToString(" ")} ${lesson.keyPoints.joinToString(" ")} ${lesson.examPreparationNotes.joinToString(" ")}"
                    ).lowercase()
                    if (normLesson.contains(cleanQuery)) {
                        hits += 90 to CurriculumSearchHit(
                            kind = SearchHitKind.LESSON,
                            grade = subject.grade,
                            subjectId = subject.id,
                            subjectTitleFa = subject.titleFa,
                            chapterId = chapter.id,
                            lessonId = lesson.id,
                            titleFa = lesson.titleFa,
                            subtitleFa = "${subject.titleFa} • فصل ${PersianUtils.toPersianInt(chapter.number)} • صفحه ${PersianUtils.toPersianInt(lesson.pageNumber)}",
                            verificationStatus = lesson.verificationStatus
                        )
                    }
                }
            }
        }
        return hits.sortedByDescending { it.first }.take(40).map { it.second }
    }

    fun getCoverageStats(): CoverageSummaryStats =
        com.example.core.LessonCompletenessValidator.buildCoverageSummaryStats(subjects)

    /**
     * Retrieves verified textbook passages relevant to a student's question for RAG grounding.
     */
    fun retrieveGroundedPassages(query: String, grade: Int, subjectId: String? = null): List<GroundedPassage> {
        val normalizedQuery = PersianUtils.normalizePersianText(query).lowercase()
        val keywords = normalizedQuery.split(" ", "،", "؟", "?")
            .map { it.trim() }
            .filter { it.length >= 2 }

        val candidates = mutableListOf<Pair<Int, GroundedPassage>>()
        for (subject in subjects) {
            // Ground answers only in the selected grade and, when provided, exact subject.
            if (subject.grade != grade || (subjectId != null && subject.id != subjectId)) continue
            for (chapter in subject.chapters) {
                for (lesson in chapter.lessons) {
                    val fullText = buildString {
                        append(chapter.titleFa).append(' ')
                        append(lesson.titleFa).append(' ')
                        append(lesson.explanationParagraphs.joinToString(" ")).append(' ')
                        append(lesson.keyFormulas.joinToString(" ")).append(' ')
                        append(lesson.keyPoints.joinToString(" ")).append(' ')
                        append(lesson.importantDefinitions.joinToString(" ") { "${it.term} ${it.definition}" }).append(' ')
                        append(chapter.importantDefinitions.joinToString(" ") { "${it.term} ${it.definition}" }).append(' ')
                        append(lesson.revisionSummary)
                    }
                    val normText = PersianUtils.normalizePersianText(fullText).lowercase()
                    var score = if (subject.grade == grade) 2 else 0
                    if (subject.id == subjectId) score += 3
                    for (kw in keywords) {
                        if (normText.contains(kw)) score += 3
                    }
                    if (score > 2) {
                        candidates += score to GroundedPassage(
                            bookTitle = subject.textbookSource.title,
                            editionYear = subject.textbookSource.editionYear,
                            officialUrl = subject.textbookSource.officialUrl,
                            chapterTitle = chapter.titleFa,
                            lessonTitle = lesson.titleFa,
                            pageNumber = lesson.pageNumber,
                            excerpt = lesson.explanationParagraphs.joinToString("\n") +
                                if (lesson.keyFormulas.isNotEmpty())
                                    "\nفرمول‌های کلیدی: ${lesson.keyFormulas.joinToString(" | ")}"
                                else ""
                        )
                    }
                }
            }
        }
        return candidates.sortedByDescending { it.first }.take(3).map { it.second }
    }
}

data class GroundedPassage(
    val bookTitle: String,
    val editionYear: String,
    val officialUrl: String,
    val chapterTitle: String,
    val lessonTitle: String,
    val pageNumber: Int,
    val excerpt: String
)
