package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.MathExpressionValidator
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.text.style.TextOverflow
import com.example.core.ContentVerificationStatus
import com.example.core.LessonCompletenessValidator
import com.example.core.OfficialSourcesPolicy
import com.example.core.PersianUtils
import com.example.domain.model.Chapter
import com.example.domain.model.Exercise
import com.example.domain.model.ExerciseType
import com.example.domain.model.Lesson
import com.example.domain.model.Subject
import com.example.ui.components.AnswerFeedbackEffect
import com.example.ui.components.DanaMascot
import com.example.ui.components.DanaMood
import com.example.ui.components.DanayarLayeredCard
import com.example.ui.components.DanayarTopBar
import com.example.ui.components.GlossyPrimaryButton
import com.example.ui.components.MathExpressionBox
import com.example.ui.components.PersianProseWithMath
import com.example.ui.components.SourceVerificationChip
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.IceBlue
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmOrange
import java.util.Locale

@Composable
fun LessonDetailScreen(
    lesson: Lesson?,
    subject: Subject?,
    chapter: Chapter? = null,
    isDownloaded: Boolean,
    onBack: () -> Unit,
    onToggleDownload: (Lesson) -> Unit,
    onStartExercises: (String) -> Unit,
    onAskAiTutor: () -> Unit
) {
    val resolvedChapter = remember(lesson, subject, chapter) {
        chapter ?: subject?.chapters?.firstOrNull { it.id == lesson?.chapterId }
    }
    val validationReport = remember(lesson, subject, resolvedChapter) {
        if (lesson != null && subject != null && resolvedChapter != null) {
            LessonCompletenessValidator.validateLesson(lesson, resolvedChapter, subject)
        } else null
    }

    Scaffold(
        topBar = {
            DanayarTopBar(
                title = lesson?.titleFa ?: "جزئیات درس",
                onBack = onBack,
                actions = {
                    if (lesson != null) {
                        IconButton(onClick = { onToggleDownload(lesson) }) {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Downloading,
                                contentDescription = "ذخیره آفلاین درس",
                                tint = if (isDownloaded) SuccessGreen else OceanBlue
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (lesson == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("محتوای این درس یافت نشد.")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DanayarLayeredCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SourceVerificationChip(status = lesson.verificationStatus)
                        Text(
                            text = "صفحه ${PersianUtils.toPersianInt(lesson.pageNumber)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = lesson.titleFa,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (subject != null) {
                        Text(
                            text = "${subject.textbookSource.title} (${subject.textbookSource.editionYear}) • ${lesson.sectionHeading}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (validationReport != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (validationReport.isComplete) SuccessGreen.copy(alpha = 0.14f)
                            else WarmOrange.copy(alpha = 0.15f),
                            border = BorderStroke(
                                1.dp,
                                if (validationReport.isComplete) SuccessGreen else WarmOrange
                            ),
                            modifier = Modifier.testTag("lesson_completeness_badge")
                        ) {
                            Text(
                                text = if (validationReport.isComplete) {
                                    "درس کامل و تأییدشده • ${PersianUtils.toPersianInt(validationReport.questionCount)} پرسش تمرینی با پاسخ تشریحی"
                                } else {
                                    "وضعیت درس: نیازمند تکمیل (${validationReport.missingRequirements.firstOrNull().orEmpty()})"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (validationReport.isComplete) SuccessGreen else WarmOrange,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            item {
                DanayarLayeredCard {
                    Text("اهداف یادگیری", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    lesson.learningObjectives.forEach { obj ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(vertical = 3.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                            PersianProseWithMath(text = obj, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item {
                DanayarLayeredCard {
                    Text("شرح مفهوم بر پایه کتاب درسی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    lesson.explanationParagraphs.forEach { para ->
                        PersianProseWithMath(text = para)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (lesson.keyFormulas.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        lesson.keyFormulas.forEach { formula ->
                            MathExpressionBox(expression = formula, label = "رابطه و فرمول کلیدی")
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }

            if (lesson.importantDefinitions.isNotEmpty()) {
                item {
                    DanayarLayeredCard {
                        Text("تعاریف و مفاهیم کلیدی درس", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        lesson.importantDefinitions.forEach { def ->
                            Text(def.term, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
                            PersianProseWithMath(text = def.definition, style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }

            if (lesson.keyPoints.isNotEmpty()) {
                item {
                    DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                        Text("نکات کلیدی و اصطلاحات مهم", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        lesson.keyPoints.forEach { point ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                                PersianProseWithMath(text = point, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            if (lesson.workedExamples.isNotEmpty()) {
                item {
                    lesson.workedExamples.forEach { example ->
                        DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(
                                text = "${example.titleFa} (صفحه ${PersianUtils.toPersianInt(example.pageNumber)})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            PersianProseWithMath(text = example.problemText)
                            if (!example.mathFormula.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                MathExpressionBox(expression = example.mathFormula)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            example.solutionSteps.forEachIndexed { idx, step ->
                                PersianProseWithMath(
                                    text = "${PersianUtils.toPersianInt(idx + 1)}. $step",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }

            if (lesson.diagramNotes.isNotEmpty()) {
                item {
                    DanayarLayeredCard {
                        Text("جدول، نمودار و تصویر آموزشی درس", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        lesson.diagramNotes.forEach { note ->
                            PersianProseWithMath(text = "• $note", style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(3.dp))
                        }
                    }
                }
            }

            if (lesson.commonMistakes.isNotEmpty()) {
                item {
                    DanayarLayeredCard(containerColor = WarmOrange.copy(alpha = 0.12f), borderColor = WarmOrange) {
                        Text("نکات دام‌دار و اشتباهات رایج", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = WarmOrange)
                        Spacer(modifier = Modifier.height(4.dp))
                        lesson.commonMistakes.forEach { mistake ->
                            PersianProseWithMath(text = "• $mistake", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.primaryContainer, borderColor = SkyBlue) {
                    Text("خلاصه سریع مرور", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(4.dp))
                    PersianProseWithMath(text = lesson.revisionSummary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }

            if (lesson.examPreparationNotes.isNotEmpty()) {
                item {
                    DanayarLayeredCard(containerColor = DeepNavy, borderColor = AccentCyan.copy(alpha = 0.5f)) {
                        Text("نکات آمادگی امتحان", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SkyBlue)
                        Spacer(modifier = Modifier.height(6.dp))
                        lesson.examPreparationNotes.forEach { note ->
                            PersianProseWithMath(
                                text = "• $note",
                                style = MaterialTheme.typography.bodySmall,
                                color = IceBlue
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                        }
                    }
                }
            }

            item {
                GlossyPrimaryButton(
                    text = "شروع تمرین‌های تعاملی (${PersianUtils.toPersianInt(lesson.exercises.size)} سؤال)",
                    onClick = { onStartExercises(lesson.id) },
                    testTag = "lesson_start_exercises_btn"
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onAskAiTutor,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("سؤال از معلم هوشمند دانا درباره این درس")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveExerciseScreen(
    lesson: Lesson?,
    onBack: () -> Unit,
    onExerciseCompleted: (lesson: Lesson, scorePercent: Int, mistakesCount: Int) -> Unit
) {
    val context = LocalContext.current
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsEngine?.language = Locale("fa", "IR")
            }
        }
        ttsEngine = tts
        onDispose { tts.shutdown() }
    }

    if (lesson == null || lesson.exercises.isEmpty()) {
        Scaffold(topBar = { DanayarTopBar("تمرین تعاملی", onBack = onBack) }) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("تمرینی برای این درس ثبت نشده است.")
            }
        }
        return
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var mistakesCount by remember { mutableIntStateOf(0) }
    var showHint by remember { mutableStateOf(false) }
    var feedbackState by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    val questionResults = remember { mutableStateMapOf<Int, Boolean>() }
    var reviewWrongOnly by remember { mutableStateOf(false) }

    val exercise = lesson.exercises[currentIndex]

    // Per-question user input states
    var textAnswer by remember(currentIndex, reviewWrongOnly) { mutableStateOf("") }
    var selectedOption by remember(currentIndex, reviewWrongOnly) { mutableStateOf<String?>(null) }
    val orderingList = remember(currentIndex, reviewWrongOnly) {
        mutableStateListOf<String>().apply {
            addAll(exercise.orderingItems.shuffled())
        }
    }
    val matchingSelections = remember(currentIndex, reviewWrongOnly) { mutableStateMapOf<String, String>() }
    var activeLeftMatch by remember(currentIndex, reviewWrongOnly) { mutableStateOf<String?>(null) }
    var stepOneAnswer by remember(currentIndex, reviewWrongOnly) { mutableStateOf("") }

    fun evaluateCurrentAnswer(): Boolean {
        return when (exercise.type) {
            ExerciseType.MULTIPLE_CHOICE,
            ExerciseType.TRUE_FALSE,
            ExerciseType.AUDIO_EXERCISE -> {
                selectedOption?.trim() == exercise.correctAnswer.trim()
            }
            ExerciseType.FILL_BLANK -> {
                if (exercise.options.isNotEmpty()) {
                    selectedOption?.trim() == exercise.correctAnswer.trim()
                } else {
                    val norm = PersianUtils.normalizePersianText(textAnswer).lowercase()
                    norm == PersianUtils.normalizePersianText(exercise.correctAnswer).lowercase() ||
                        exercise.acceptableAnswers.any {
                            PersianUtils.normalizePersianText(it).lowercase() == norm
                        } ||
                        MathExpressionValidator.isAnswerEquivalent(textAnswer, exercise.correctAnswer)
                }
            }
            ExerciseType.MATH_INPUT,
            ExerciseType.IMAGE_QUESTION,
            ExerciseType.STEP_BY_STEP -> {
                MathExpressionValidator.isAnswerEquivalent(textAnswer, exercise.correctAnswer) ||
                    exercise.acceptableAnswers.any {
                        PersianUtils.toLatinDigits(it).equals(PersianUtils.toLatinDigits(textAnswer.trim()), true)
                    }
            }
            ExerciseType.SHORT_ANSWER -> {
                val norm = PersianUtils.normalizePersianText(textAnswer).lowercase()
                norm.isNotBlank() && (
                    norm == PersianUtils.normalizePersianText(exercise.correctAnswer).lowercase() ||
                        exercise.acceptableAnswers.any {
                            val normAcc = PersianUtils.normalizePersianText(it).lowercase()
                            norm == normAcc || (normAcc.length >= 3 && norm.contains(normAcc))
                        } ||
                        MathExpressionValidator.isAnswerEquivalent(textAnswer, exercise.correctAnswer)
                    )
            }
            ExerciseType.ORDERING -> {
                orderingList.joinToString("|") == exercise.correctAnswer
            }
            ExerciseType.MATCHING -> {
                exercise.matchingPairs.all { pair ->
                    matchingSelections[pair.left] == pair.right
                }
            }
        }
    }

    val wrongIndices = remember(questionResults.size, questionResults.values.toList()) {
        questionResults.filterValues { !it }.keys.sorted()
    }
    val difficultyLabel = when (exercise.difficulty) {
        1 -> "سطح ساده"
        2 -> "سطح متوسط"
        else -> "سطح چالشی"
    }

    Scaffold(
        topBar = {
            DanayarTopBar(
                title = "تمرین ${PersianUtils.toPersianInt(currentIndex + 1)} از ${PersianUtils.toPersianInt(lesson.exercises.size)}",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LinearProgressIndicator(
                progress = { (currentIndex + 1).toFloat() / lesson.exercises.size.toFloat() },
                modifier = Modifier.fillMaxWidth().height(8.dp)
            )

            // Interactive question navigator strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(lesson.exercises) { idx, _ ->
                    val status = questionResults[idx]
                    val isCurrent = idx == currentIndex
                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .clickable {
                                currentIndex = idx
                                showHint = false
                                feedbackState = null
                            }
                            .testTag("exercise_nav_dot_$idx"),
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            isCurrent -> OceanBlue
                            status == true -> SuccessGreen.copy(alpha = 0.2f)
                            status == false -> MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isCurrent -> OceanBlue
                                status == true -> SuccessGreen
                                status == false -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            }
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = PersianUtils.toPersianInt(idx + 1),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SourceVerificationChip(status = exercise.verificationStatus)
                Text(
                    text = "${exercise.type.titleFa} • $difficultyLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            DanayarLayeredCard {
                PersianProseWithMath(
                    text = exercise.promptFa,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                if (!exercise.mathExpression.isNullOrBlank() && exercise.type != ExerciseType.MATH_INPUT) {
                    Spacer(modifier = Modifier.height(8.dp))
                    MathExpressionBox(expression = exercise.mathExpression)
                }
                if (exercise.type == ExerciseType.IMAGE_QUESTION && !exercise.diagramDescription.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Canvas(modifier = Modifier.fillMaxWidth().height(90.dp)) {
                                // Clean schematic graduated cylinder illustration
                                val cx = size.width / 2f
                                drawRect(
                                    color = MaterialTheme.colorScheme.primary,
                                    topLeft = Offset(cx - 35f, 10f),
                                    size = Size(70f, size.height - 20f)
                                )
                                drawRect(
                                    color = AccentCyan,
                                    topLeft = Offset(cx - 32f, size.height * 0.42f),
                                    size = Size(64f, size.height * 0.46f)
                                )
                            }
                            Text(
                                text = exercise.diagramDescription,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (exercise.type == ExerciseType.AUDIO_EXERCISE) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            val spoken = exercise.audioTranscriptFa ?: exercise.promptFa
                            ttsEngine?.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "ex_tts")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("پخش صوتی عبارت (${exercise.audioTranscriptFa.orEmpty()})")
                    }
                }
            }

            // Exercise Input Body by Type
            when (exercise.type) {
                ExerciseType.MULTIPLE_CHOICE,
                ExerciseType.TRUE_FALSE,
                ExerciseType.AUDIO_EXERCISE -> {
                    exercise.options.forEach { opt ->
                        val isSelected = selectedOption == opt
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = feedbackState == null) { selectedOption = opt }
                                .testTag("exercise_option_$opt"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) OceanBlue else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            PersianProseWithMath(
                                text = opt,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                ExerciseType.FILL_BLANK -> {
                    if (exercise.options.isNotEmpty()) {
                        exercise.options.forEach { opt ->
                            val isSelected = selectedOption == opt
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = feedbackState == null) { selectedOption = opt }
                                    .testTag("exercise_option_$opt"),
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) OceanBlue else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                PersianProseWithMath(
                                    text = opt,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = textAnswer,
                            onValueChange = { if (feedbackState == null) textAnswer = it },
                            label = { Text("عبارت جای خالی را بنویسید") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("exercise_text_input")
                        )
                    }
                }

                ExerciseType.MATH_INPUT,
                ExerciseType.IMAGE_QUESTION,
                ExerciseType.SHORT_ANSWER -> {
                    OutlinedTextField(
                        value = textAnswer,
                        onValueChange = { if (feedbackState == null) textAnswer = it },
                        label = {
                            Text(
                                if (exercise.type == ExerciseType.SHORT_ANSWER) "پاسخ کوتاه خود را بنویسید"
                                else "پاسخ عددی یا ریاضی را وارد کنید"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("exercise_text_input")
                    )
                    if (exercise.type != ExerciseType.SHORT_ANSWER) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("-", "/", "^", ".", "(", ")", "sqrt(").forEach { sym ->
                                    OutlinedButton(onClick = { if (feedbackState == null) textAnswer += sym }) {
                                        Text(sym, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                ExerciseType.STEP_BY_STEP -> {
                    if (exercise.stepPrompts.isNotEmpty()) {
                        DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                            PersianProseWithMath(text = exercise.stepPrompts.first(), style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = stepOneAnswer,
                                onValueChange = { stepOneAnswer = it },
                                label = { Text("پاسخ گام میانی (اختیاری)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (exercise.stepPrompts.size > 1) {
                                Spacer(modifier = Modifier.height(8.dp))
                                PersianProseWithMath(text = exercise.stepPrompts[1], style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = textAnswer,
                        onValueChange = { if (feedbackState == null) textAnswer = it },
                        label = { Text("پاسخ نهایی مسئله") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("exercise_step_final_input")
                    )
                }

                ExerciseType.ORDERING -> {
                    orderingList.forEachIndexed { idx, item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${PersianUtils.toPersianInt(idx + 1)}. $item",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(
                                        enabled = idx > 0 && feedbackState == null,
                                        onClick = {
                                            val tmp = orderingList[idx - 1]
                                            orderingList[idx - 1] = orderingList[idx]
                                            orderingList[idx] = tmp
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "بالا")
                                    }
                                    IconButton(
                                        enabled = idx < orderingList.lastIndex && feedbackState == null,
                                        onClick = {
                                            val tmp = orderingList[idx + 1]
                                            orderingList[idx + 1] = orderingList[idx]
                                            orderingList[idx] = tmp
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "پایین")
                                    }
                                }
                            }
                        }
                    }
                }

                ExerciseType.MATCHING -> {
                    Text(
                        text = "روی یک مورد از ستون راست بزنید و سپس معادل آن را در ستون چپ انتخاب کنید:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            exercise.matchingPairs.forEach { pair ->
                                val isActive = activeLeftMatch == pair.left
                                val matchedRight = matchingSelections[pair.left]
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = feedbackState == null) { activeLeftMatch = pair.left },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.5.dp, if (isActive) OceanBlue else MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(pair.left, fontWeight = FontWeight.Bold)
                                        if (matchedRight != null) {
                                            Text("← $matchedRight", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                        }
                                    }
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            exercise.matchingPairs.map { it.right }.reversed().forEach { rightOption ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = feedbackState == null && activeLeftMatch != null) {
                                            activeLeftMatch?.let { left ->
                                                matchingSelections[left] = rightOption
                                                activeLeftMatch = null
                                            }
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = rightOption,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Hint toggle
            TextButton(onClick = { showHint = !showHint }) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = WarmOrange)
                Spacer(modifier = Modifier.size(6.dp))
                Text(if (showHint) "بستن راهنما" else "نمایش راهنمای حل")
            }
            if (showHint) {
                DanayarLayeredCard(containerColor = WarmOrange.copy(alpha = 0.14f), borderColor = WarmOrange) {
                    PersianProseWithMath(text = exercise.hintFa, style = MaterialTheme.typography.bodyMedium)
                }
            }

            // Feedback Panel
            feedbackState?.let { (isCorrect, explanation) ->
                AnswerFeedbackEffect(isCorrect)
                DanayarLayeredCard(
                    containerColor = if (isCorrect) SuccessGreen.copy(alpha = 0.14f)
                    else MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    borderColor = if (isCorrect) SuccessGreen else MaterialTheme.colorScheme.error
                ) {
                    Text(
                        text = if (isCorrect) "آفرین! پاسخ کاملاً درست است." else "نیاز به بررسی دوباره — پاسخ صحیح: ${exercise.correctAnswer}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isCorrect) SuccessGreen else MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    PersianProseWithMath(text = explanation, style = MaterialTheme.typography.bodyMedium)
                    if (exercise.distractorExplanations.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "تحلیل گزینه‌های نادرست:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        exercise.distractorExplanations.forEach { (opt, reason) ->
                            PersianProseWithMath(
                                text = "• $opt: $reason",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val alignedSuffix = if (exercise.verificationStatus == ContentVerificationStatus.AUTHORED_PRACTICE) {
                        " (${OfficialSourcesPolicy.AUTHORED_EXERCISE_LABEL})"
                    } else ""
                    Text(
                        text = "منبع: ${exercise.sourceReference}$alignedSuffix",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Action Buttons
            if (feedbackState == null) {
                GlossyPrimaryButton(
                    text = "بررسی پاسخ",
                    onClick = {
                        val ok = evaluateCurrentAnswer()
                        questionResults[currentIndex] = ok
                        if (!ok) mistakesCount++
                        feedbackState = ok to exercise.explanationFa
                    },
                    testTag = "exercise_check_btn"
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (feedbackState?.first == false) {
                        OutlinedButton(
                            onClick = {
                                feedbackState = null
                                textAnswer = ""
                                selectedOption = null
                            },
                            modifier = Modifier.weight(1f).height(52.dp).testTag("exercise_retry_btn"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("تلاش مجدد")
                        }
                    }
                    Button(
                        onClick = {
                            val nextWrong = wrongIndices.firstOrNull { it > currentIndex } ?: wrongIndices.firstOrNull()
                            if (reviewWrongOnly && nextWrong != null) {
                                currentIndex = nextWrong
                                showHint = false
                                feedbackState = null
                            } else if (!reviewWrongOnly && currentIndex < lesson.exercises.lastIndex) {
                                currentIndex++
                                showHint = false
                                feedbackState = null
                            } else {
                                val finalCorrect = questionResults.values.count { it }
                                val pct = ((finalCorrect * 100) / lesson.exercises.size).coerceIn(0, 100)
                                onExerciseCompleted(lesson, pct, mistakesCount)
                            }
                        },
                        modifier = Modifier.weight(1f).height(52.dp).testTag("exercise_next_btn"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OceanBlue)
                    ) {
                        Text(
                            text = when {
                                reviewWrongOnly && wrongIndices.isNotEmpty() -> "اشتباه بعدی"
                                currentIndex == lesson.exercises.lastIndex -> "ثبت نتیجه نهایی"
                                else -> "تمرین بعدی"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (wrongIndices.isNotEmpty() && !reviewWrongOnly && currentIndex == lesson.exercises.lastIndex) {
                    OutlinedButton(
                        onClick = {
                            reviewWrongOnly = true
                            currentIndex = wrongIndices.first()
                            showHint = false
                            feedbackState = null
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("exercise_review_mistakes_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("مرور و اصلاح اشتباهات (${PersianUtils.toPersianInt(wrongIndices.size)} سؤال)")
                    }
                }
            }
        }
    }
}

@Composable
fun LessonResultsScreen(
    lessonTitle: String,
    scorePercent: Int,
    xpEarned: Int,
    mistakesCount: Int,
    onContinuePath: () -> Unit,
    onPracticeMore: () -> Unit
) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DanaMascot(
                mood = if (scorePercent >= 70) DanaMood.CELEBRATE else DanaMood.THINKING,
                size = 128.dp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (scorePercent == 100) "فوق‌العاده! نمره کامل" else if (scorePercent >= 60) "آفرین! درس تکمیل شد" else "نیاز به مرور بیشتر",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = lessonTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))

            DanayarLayeredCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(PersianUtils.toPersianPercent(scorePercent), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = SuccessGreen)
                        Text("دقت پاسخ", style = MaterialTheme.typography.labelMedium)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("+${PersianUtils.toPersianInt(xpEarned)}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        Text("امتیاز XP", style = MaterialTheme.typography.labelMedium)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(PersianUtils.toPersianInt(mistakesCount), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = WarmOrange)
                        Text("تعداد خطا", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            GlossyPrimaryButton(
                text = "بازگشت به مسیر یادگیری",
                onClick = onContinuePath,
                testTag = "lesson_results_continue_btn"
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onPracticeMore,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("حل مجدد برای تمرین بیشتر")
            }
        }
    }
}
