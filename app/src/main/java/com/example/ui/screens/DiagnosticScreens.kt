package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.PersianUtils
import com.example.domain.assessment.AdaptiveSessionSnapshot
import com.example.domain.assessment.DiagnosisClassification
import com.example.domain.assessment.DiagnosticMode
import com.example.domain.assessment.DiagnosticQuestion
import com.example.domain.assessment.DiagnosticReport
import com.example.domain.assessment.MasteryLevel
import com.example.domain.assessment.QuestionResponseStatus
import com.example.domain.model.AcademicTrack
import com.example.domain.model.ExerciseType
import com.example.domain.model.Subject
import com.example.ui.components.AnimatedMasteryBar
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
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmOrange
import com.example.ui.viewmodel.DanayarMainUiState
import kotlinx.coroutines.delay

@Composable
fun DiagnosticHubScreen(
    state: DanayarMainUiState,
    allSubjects: List<Subject>,
    questionCountForSubject: (grade: Int, trackId: String, subjectId: String) -> Int,
    onBack: () -> Unit,
    onStartComprehensive: (grade: Int, trackId: String, subjectIds: List<String>) -> Unit,
    onStartSubjectDiagnostic: (grade: Int, trackId: String, subjectId: String) -> Unit,
    onResumePaused: (sessionId: String) -> Unit,
    onDiscardPaused: (sessionId: String) -> Unit,
    onOpenReport: (attemptId: String) -> Unit,
    onOpenPersonalizedPlan: () -> Unit
) {
    var selectedGrade by remember(state.profile.grade) {
        mutableIntStateOf(state.profile.grade.coerceIn(7, 12))
    }
    var selectedTrackId by remember(state.profile.academicTrack, selectedGrade) {
        mutableStateOf(
            if (selectedGrade <= 9) AcademicTrack.GENERAL.id
            else if (state.profile.academicTrack == AcademicTrack.GENERAL.id) AcademicTrack.MATH_PHYSICS.id
            else state.profile.academicTrack
        )
    }

    val tracksForGrade = remember(selectedGrade) {
        if (selectedGrade <= 9) listOf(AcademicTrack.GENERAL)
        else listOf(
            AcademicTrack.MATH_PHYSICS,
            AcademicTrack.EXPERIMENTAL,
            AcademicTrack.HUMANITIES,
            AcademicTrack.VOCATIONAL
        )
    }

    val scopedSubjects = remember(selectedGrade, selectedTrackId, allSubjects) {
        allSubjects.filter { s ->
            s.grade == selectedGrade &&
                (selectedTrackId == AcademicTrack.GENERAL.id || selectedTrackId in s.trackIds)
        }
    }

    Scaffold(
        topBar = { DanayarTopBar(title = "مرکز آزمون تعیین سطح هوشمند", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DanayarLayeredCard(containerColor = DeepNavy, borderColor = AccentCyan.copy(alpha = 0.5f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DanaMascot(mood = DanaMood.THINKING, size = 64.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "سنجش تطبیقی و برنامه یادگیری شخصی",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "این آزمون کاملاً اختیاری است؛ سطح سؤالات با پاسخ‌های شما تنظیم می‌شود و هر زمان می‌توانید آن را متوقف کرده و بعداً ادامه دهید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = IceBlue
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenPersonalizedPlan,
                        border = BorderStroke(1.dp, SkyBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diag_hub_plan_btn")
                    ) {
                        Text("مشاهده مسیر یادگیری فعلی شما", color = SkyBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (state.diagnostic.pausedSessions.isNotEmpty()) {
                item {
                    Text(
                        text = "آزمون‌های ناتمام (آماده ادامه)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(state.diagnostic.pausedSessions, key = { it.sessionId }) { paused ->
                    DanayarLayeredCard(containerColor = WarmOrange.copy(alpha = 0.12f), borderColor = WarmOrange) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(paused.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "پیشرفت: ${PersianUtils.toPersianInt(paused.responses.size)} از ${PersianUtils.toPersianInt(paused.targetQuestionCount)} سؤال • پایه ${PersianUtils.toPersianInt(paused.grade)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDiscardPaused(paused.sessionId) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف آزمون ناتمام", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onResumePaused(paused.sessionId) },
                            colors = ButtonDefaults.buttonColors(containerColor = WarmOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("diag_resume_${paused.sessionId}")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ادامه از سؤال ${PersianUtils.toPersianInt(paused.currentIndex + 1)}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "انتخاب پایه و رشته برای تعیین سطح",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items((7..12).toList()) { g ->
                        FilterChip(
                            selected = selectedGrade == g,
                            onClick = { selectedGrade = g },
                            modifier = Modifier.testTag("diag_hub_grade_$g"),
                            label = { Text("پایه ${PersianUtils.toPersianInt(g)}", fontWeight = FontWeight.Bold) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tracksForGrade) { track ->
                        FilterChip(
                            selected = selectedTrackId == track.id,
                            onClick = { selectedTrackId = track.id },
                            modifier = Modifier.testTag("diag_hub_track_${track.id}"),
                            label = { Text(track.titleFa) }
                        )
                    }
                }
            }

            item {
                DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.primaryContainer, borderColor = OceanBlue) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = OceanBlue)
                        Text(
                            text = "آزمون جامع تعیین سطح پایه ${PersianUtils.toPersianInt(selectedGrade)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "پوشش ${PersianUtils.toPersianInt(scopedSubjects.size)} کتاب درسی مرتبط با رشته ${AcademicTrack.fromId(selectedTrackId).titleFa} با دشواری تطبیقی.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    GlossyPrimaryButton(
                        text = "شروع آزمون تعیین سطح جامع",
                        enabled = scopedSubjects.isNotEmpty(),
                        onClick = {
                            onStartComprehensive(
                                selectedGrade,
                                selectedTrackId,
                                scopedSubjects.map { it.id }
                            )
                        },
                        testTag = "diag_start_comprehensive_btn"
                    )
                }
            }

            item {
                Text(
                    text = "آزمون تعیین سطح تخصصی هر درس (${PersianUtils.toPersianInt(scopedSubjects.size)} درس)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(scopedSubjects, key = { it.id }) { subject ->
                val bankSize = remember(subject.id, selectedGrade, selectedTrackId) {
                    questionCountForSubject(selectedGrade, selectedTrackId, subject.id)
                }
                DanayarLayeredCard(modifier = Modifier.testTag("diag_subject_card_${subject.id}")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = subject.titleFa,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${PersianUtils.toPersianInt(subject.chapters.size)} فصل کتاب درسی • ${PersianUtils.toPersianInt(bankSize)} سؤال ارزیابی معتبر",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { onStartSubjectDiagnostic(selectedGrade, selectedTrackId, subject.id) },
                            modifier = Modifier.testTag("diag_start_subject_${subject.id}")
                        ) {
                            Text("شروع ارزیابی", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (state.diagnostic.comparisonSummary != null) {
                val cmp = state.diagnostic.comparisonSummary
                item {
                    DanayarLayeredCard(
                        containerColor = if (cmp.scoreDelta >= 0) SuccessGreen.copy(alpha = 0.12f) else WarmOrange.copy(alpha = 0.12f),
                        borderColor = if (cmp.scoreDelta >= 0) SuccessGreen else WarmOrange
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = if (cmp.scoreDelta >= 0) SuccessGreen else WarmOrange)
                            Text(
                                text = "مقایسه روند پیشرفت با آزمون قبلی",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val deltaSign = if (cmp.scoreDelta >= 0) "+" else ""
                        Text(
                            text = "نمره قبلی: ${PersianUtils.toPersianPercent(cmp.previousScorePercent)} ← نمره جدید: ${PersianUtils.toPersianPercent(cmp.latestScorePercent)} ($deltaSign${PersianUtils.toPersianPercent(cmp.scoreDelta)})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (cmp.newlyMasteredTopics.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "مباحث به تسلط‌رسیده: ${cmp.newlyMasteredTopics.joinToString("، ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SuccessGreen
                            )
                        }
                    }
                }
            }

            if (state.diagnostic.diagnosticReports.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = OceanBlue)
                        Text(
                            text = "تاریخچه کارنامه‌های تعیین سطح (${PersianUtils.toPersianInt(state.diagnostic.diagnosticReports.size)})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                items(state.diagnostic.diagnosticReports, key = { it.attemptId }) { rep ->
                    DanayarLayeredCard(
                        onClick = { onOpenReport(rep.attemptId) },
                        modifier = Modifier.testTag("diag_history_${rep.attemptId}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rep.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "پایه ${PersianUtils.toPersianInt(rep.grade)} • صحیح: ${PersianUtils.toPersianInt(rep.correctCount)} | غلط: ${PersianUtils.toPersianInt(rep.incorrectCount)} | بی‌پاسخ: ${PersianUtils.toPersianInt(rep.unansweredCount)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = PersianUtils.toPersianPercent(rep.scorePercent),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (rep.scorePercent >= 70) SuccessGreen else WarmOrange
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdaptiveDiagnosticScreen(
    session: AdaptiveSessionSnapshot?,
    questionPool: Map<String, DiagnosticQuestion>,
    onAnswerAndAdvance: (question: DiagnosticQuestion, rawAnswer: String, isSkipped: Boolean, elapsedSeconds: Int) -> Unit,
    onNavigateIndex: (targetIndex: Int, currentQuestion: DiagnosticQuestion?, draftAnswer: String, elapsedSeconds: Int) -> Unit,
    onPauseAndSave: (currentQuestion: DiagnosticQuestion?, draftAnswer: String, elapsedSeconds: Int) -> Unit,
    onSubmitFinal: (currentQuestion: DiagnosticQuestion?, draftAnswer: String, elapsedSeconds: Int) -> Unit,
    onExitWithoutSaving: () -> Unit
) {
    if (session == null || session.askedQuestionIds.isEmpty()) {
        Scaffold(topBar = { DanayarTopBar("آزمون تعیین سطح", onBack = onExitWithoutSaving) }) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("نشست آزمون یافت نشد.")
            }
        }
        return
    }

    val safeIndex = session.currentIndex.coerceIn(0, session.askedQuestionIds.lastIndex)
    val currentQuestion = questionPool[session.askedQuestionIds[safeIndex]]
    if (currentQuestion == null) {
        Scaffold(topBar = { DanayarTopBar("آزمون تعیین سطح", onBack = onExitWithoutSaving) }) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("سؤال مورد نظر در بانک یافت نشد.")
            }
        }
        return
    }

    var elapsedSeconds by remember(session.sessionId) { mutableIntStateOf(session.elapsedSeconds) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(session.sessionId) {
        while (true) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    BackHandler {
        showExitConfirm = true
    }

    val existingResponse = remember(session.responses, currentQuestion.id) {
        session.responses.firstOrNull { it.questionId == currentQuestion.id }
    }

    var selectedOption by remember(currentQuestion.id, safeIndex) {
        mutableStateOf(
            if (existingResponse != null && existingResponse.userAnswer.isNotBlank()) existingResponse.userAnswer
            else null
        )
    }
    var textAnswer by remember(currentQuestion.id, safeIndex) {
        mutableStateOf(
            if (existingResponse != null && existingResponse.userAnswer.isNotBlank()) existingResponse.userAnswer
            else ""
        )
    }
    val orderingList = remember(currentQuestion.id, safeIndex) {
        mutableStateListOf<String>().apply {
            val saved = existingResponse?.userAnswer?.split("|")?.filter { it.isNotBlank() }.orEmpty()
            if (saved.size == currentQuestion.orderingItems.size && saved.isNotEmpty()) {
                addAll(saved)
            } else {
                addAll(currentQuestion.orderingItems.reversed())
            }
        }
    }
    val matchingSelections = remember(currentQuestion.id, safeIndex) {
        mutableStateMapOf<String, String>().apply {
            existingResponse?.userAnswer?.split("|")?.forEach { seg ->
                val parts = seg.split("=", limit = 2)
                if (parts.size == 2) put(parts[0], parts[1])
            }
        }
    }
    var activeLeftMatch by remember(currentQuestion.id, safeIndex) { mutableStateOf<String?>(null) }
    var stepOneAnswer by remember(currentQuestion.id, safeIndex) { mutableStateOf("") }

    fun currentRawAnswer(): String = when (currentQuestion.type) {
        ExerciseType.MULTIPLE_CHOICE,
        ExerciseType.TRUE_FALSE,
        ExerciseType.AUDIO_EXERCISE -> selectedOption.orEmpty()
        ExerciseType.FILL_BLANK -> if (currentQuestion.options.isNotEmpty()) selectedOption.orEmpty() else textAnswer
        ExerciseType.ORDERING -> if (orderingList.isNotEmpty()) orderingList.joinToString("|") else ""
        ExerciseType.MATCHING -> if (matchingSelections.size == currentQuestion.matchingPairs.size && matchingSelections.isNotEmpty()) {
            currentQuestion.matchingPairs.joinToString("|") { "${it.left}=${matchingSelections[it.left].orEmpty()}" }
        } else ""
        ExerciseType.SHORT_ANSWER,
        ExerciseType.MATH_INPUT,
        ExerciseType.IMAGE_QUESTION,
        ExerciseType.STEP_BY_STEP -> textAnswer
    }

    val diffLabel = when (currentQuestion.difficulty) {
        1 -> "سطح پایه"
        2 -> "سطح استاندارد"
        else -> "سطح چالشی"
    }

    val totalTarget = session.targetQuestionCount.coerceAtLeast(session.askedQuestionIds.size)
    val answeredInResponses = session.responses.count { it.status != QuestionResponseStatus.SKIPPED_UNANSWERED.name }
    val currentDraft = currentRawAnswer()
    val hasDraftForCurrent = currentDraft.isNotBlank() &&
        existingResponse?.status.let { it == null || it == QuestionResponseStatus.SKIPPED_UNANSWERED.name }
    val totalAnsweredForConfirm = (answeredInResponses + if (hasDraftForCurrent) 1 else 0).coerceAtMost(totalTarget)
    val unansweredForConfirm = (session.askedQuestionIds.size - totalAnsweredForConfirm).coerceAtLeast(0)

    if (showSubmitConfirm) {
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("تأیید ثبت نهایی آزمون", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "شما به ${PersianUtils.toPersianInt(totalAnsweredForConfirm)} سؤال از ${PersianUtils.toPersianInt(session.askedQuestionIds.size)} سؤال نمایش‌داده‌شده پاسخ داده‌اید" +
                        if (unansweredForConfirm > 0)
                            " و ${PersianUtils.toPersianInt(unansweredForConfirm)} سؤال بی‌پاسخ مانده است. آیا مایل به ثبت نهایی و مشاهده کارنامه هستید؟"
                        else ". آیا مایل به ثبت نهایی و مشاهده کارنامه تحلیلی هستید؟"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitConfirm = false
                        onSubmitFinal(currentQuestion, currentRawAnswer(), elapsedSeconds)
                    },
                    modifier = Modifier.testTag("diag_confirm_submit_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) {
                    Text("بله، ثبت نهایی", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) {
                    Text("بازگشت به آزمون")
                }
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("توقف یا خروج از آزمون", fontWeight = FontWeight.Bold) },
            text = { Text("می‌توانید پیشرفت فعلی خود را ذخیره کنید تا بعداً از همین سؤال ادامه دهید، یا بدون ذخیره خارج شوید.") },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirm = false
                        onPauseAndSave(currentQuestion, currentRawAnswer(), elapsedSeconds)
                    },
                    modifier = Modifier.testTag("diag_dialog_pause_btn")
                ) {
                    Text("ذخیره و ادامه بعدی")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showExitConfirm = false
                        onExitWithoutSaving()
                    }
                ) {
                    Text("خروج بدون ذخیره")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            DanayarTopBar(
                title = session.titleFa,
                onBack = { showExitConfirm = true },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = OceanBlue, modifier = Modifier.size(16.dp))
                            Text(
                                text = PersianUtils.formatDurationMinutesSeconds(elapsedSeconds),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = { onPauseAndSave(currentQuestion, currentRawAnswer(), elapsedSeconds) },
                        modifier = Modifier.testTag("diag_pause_top_btn")
                    ) {
                        Icon(Icons.Rounded.PauseCircle, contentDescription = "توقف و ذخیره آزمون", tint = OceanBlue)
                    }
                }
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
                progress = { (safeIndex + 1).toFloat() / totalTarget.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )

            // Neutral progress dots (NEVER show green/red correctness spoilers before submit!)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(session.askedQuestionIds) { idx, qId ->
                    val rec = session.responses.firstOrNull { it.questionId == qId }
                    val isAnswered = rec != null && rec.status != QuestionResponseStatus.SKIPPED_UNANSWERED.name
                    val active = idx == safeIndex
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clickable {
                                onNavigateIndex(idx, currentQuestion, currentRawAnswer(), elapsedSeconds)
                            }
                            .testTag("diag_nav_dot_$idx"),
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            active -> OceanBlue
                            isAnswered -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (active || isAnswered) OceanBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = PersianUtils.toPersianInt(idx + 1),
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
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
                Text(
                    text = "سؤال ${PersianUtils.toPersianInt(safeIndex + 1)} از ${PersianUtils.toPersianInt(totalTarget)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${currentQuestion.subjectTitleFa} • $diffLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SourceVerificationChip(status = currentQuestion.verificationStatus)
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        text = currentQuestion.cognitiveLevel.titleFa,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        text = currentQuestion.type.titleFa,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            DanayarLayeredCard {
                Text(
                    text = "${currentQuestion.chapterTitleFa} — ${currentQuestion.topicFa}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                PersianProseWithMath(
                    text = currentQuestion.promptFa,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                if (!currentQuestion.mathExpression.isNullOrBlank() && currentQuestion.type != ExerciseType.MATH_INPUT) {
                    Spacer(modifier = Modifier.height(8.dp))
                    MathExpressionBox(expression = currentQuestion.mathExpression)
                }
                if (currentQuestion.type == ExerciseType.IMAGE_QUESTION && !currentQuestion.diagramDescription.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(14.dp), color = IceBlue, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Canvas(modifier = Modifier.fillMaxWidth().height(80.dp)) {
                                val cx = size.width / 2f
                                drawRect(OceanBlue, Offset(cx - 50f, 10f), Size(100f, size.height - 20f))
                                drawRect(AccentCyan, Offset(cx - 46f, size.height * 0.45f), Size(92f, size.height * 0.42f))
                            }
                            Text(
                                text = currentQuestion.diagramDescription,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Input controls by question type (no answer feedback shown before submit!)
            when (currentQuestion.type) {
                ExerciseType.MULTIPLE_CHOICE,
                ExerciseType.TRUE_FALSE,
                ExerciseType.AUDIO_EXERCISE -> {
                    currentQuestion.options.forEach { opt ->
                        val isSelected = selectedOption == opt
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedOption = opt }
                                .testTag("diag_opt_$opt"),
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
                    if (currentQuestion.options.isNotEmpty()) {
                        currentQuestion.options.forEach { opt ->
                            val isSelected = selectedOption == opt
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedOption = opt }
                                    .testTag("diag_opt_$opt"),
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
                            onValueChange = { textAnswer = it },
                            label = { Text("پاسخ جای خالی را وارد کنید") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("diag_text_input")
                        )
                    }
                }

                ExerciseType.MATH_INPUT,
                ExerciseType.IMAGE_QUESTION,
                ExerciseType.SHORT_ANSWER -> {
                    OutlinedTextField(
                        value = textAnswer,
                        onValueChange = { textAnswer = it },
                        label = {
                            Text(
                                if (currentQuestion.type == ExerciseType.SHORT_ANSWER) "پاسخ کوتاه خود را بنویسید"
                                else "پاسخ عددی یا ریاضی خود را وارد کنید"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diag_text_input")
                    )
                    if (currentQuestion.type != ExerciseType.SHORT_ANSWER) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("-", "/", "^", ".", "(", ")", "sqrt(").forEach { sym ->
                                    OutlinedButton(onClick = { textAnswer += sym }) {
                                        Text(sym, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                ExerciseType.STEP_BY_STEP -> {
                    if (currentQuestion.stepPrompts.isNotEmpty()) {
                        DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                            PersianProseWithMath(text = currentQuestion.stepPrompts.first(), style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = stepOneAnswer,
                                onValueChange = { stepOneAnswer = it },
                                label = { Text("گام میانی (اختیاری)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    OutlinedTextField(
                        value = textAnswer,
                        onValueChange = { textAnswer = it },
                        label = { Text("پاسخ نهایی مسئله") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diag_text_input")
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
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            val tmp = orderingList[idx - 1]
                                            orderingList[idx - 1] = orderingList[idx]
                                            orderingList[idx] = tmp
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "انتقال به بالا")
                                    }
                                    IconButton(
                                        enabled = idx < orderingList.lastIndex,
                                        onClick = {
                                            val tmp = orderingList[idx + 1]
                                            orderingList[idx + 1] = orderingList[idx]
                                            orderingList[idx] = tmp
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "انتقال به پایین")
                                    }
                                }
                            }
                        }
                    }
                }

                ExerciseType.MATCHING -> {
                    Text(
                        text = "روی یک مورد در ستون راست بزنید و سپس معادل آن را در ستون چپ انتخاب کنید:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            currentQuestion.matchingPairs.forEach { pair ->
                                val isActive = activeLeftMatch == pair.left
                                val matchedRight = matchingSelections[pair.left]
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { activeLeftMatch = pair.left },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.5.dp, if (isActive) OceanBlue else MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(pair.left, fontWeight = FontWeight.Bold)
                                        if (matchedRight != null) {
                                            Text("← $matchedRight", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            currentQuestion.matchingPairs.map { it.right }.reversed().forEach { rightOpt ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = activeLeftMatch != null) {
                                            activeLeftMatch?.let { left ->
                                                matchingSelections[left] = rightOpt
                                                activeLeftMatch = null
                                            }
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(rightOpt, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val isLastQuestion = safeIndex + 1 >= totalTarget
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    enabled = safeIndex > 0,
                    onClick = {
                        onNavigateIndex(safeIndex - 1, currentQuestion, currentRawAnswer(), elapsedSeconds)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("diag_prev_btn"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("قبلی")
                }

                OutlinedButton(
                    onClick = {
                        if (isLastQuestion) {
                            showSubmitConfirm = true
                        } else {
                            onAnswerAndAdvance(currentQuestion, "", true, elapsedSeconds)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("diag_skip_btn"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("رد شدن")
                }

                Button(
                    onClick = {
                        val raw = currentRawAnswer()
                        if (isLastQuestion) {
                            showSubmitConfirm = true
                        } else {
                            onAnswerAndAdvance(currentQuestion, raw, raw.isBlank(), elapsedSeconds)
                        }
                    },
                    modifier = Modifier
                        .weight(1.3f)
                        .height(50.dp)
                        .testTag(if (isLastQuestion) "diag_finish_btn" else "diag_next_btn"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isLastQuestion) SuccessGreen else OceanBlue)
                ) {
                    Text(if (isLastQuestion) "ثبت نهایی" else "بعدی", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = { showSubmitConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("diag_early_submit_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("اتمام و دریافت کارنامه در همین مرحله")
            }
        }
    }
}

@Composable
fun DiagnosticReportScreen(
    report: DiagnosticReport?,
    state: DanayarMainUiState,
    onBack: () -> Unit,
    onOpenLesson: (lessonId: String) -> Unit,
    onOpenExercises: (lessonId: String) -> Unit,
    onRetakeDiagnostic: (grade: Int, trackId: String, subjectIds: List<String>, mode: DiagnosticMode) -> Unit,
    onOpenPersonalizedPlan: () -> Unit
) {
    Scaffold(
        topBar = { DanayarTopBar(title = "کارنامه تحلیلی تعیین سطح", onBack = onBack) }
    ) { innerPadding ->
        if (report == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("هنوز کارنامه‌ای برای نمایش ثبت نشده است.")
            }
            return@Scaffold
        }

        val mastery = MasteryLevel.entries.firstOrNull { it.name == report.masteryLevel } ?: MasteryLevel.DEVELOPING
        var showQuestionReviews by remember { mutableStateOf(false) }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DanayarLayeredCard(containerColor = DeepNavy, borderColor = AccentCyan.copy(alpha = 0.5f)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DanaMascot(
                            mood = if (report.scorePercent >= 70) DanaMood.CELEBRATE else DanaMood.THINKING,
                            size = 96.dp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = report.titleFa,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(shape = RoundedCornerShape(50), color = AccentCyan.copy(alpha = 0.2f)) {
                            Text(
                                text = "سطح کلی: ${mastery.titleFa}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = SkyBlue,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = mastery.descriptionFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = IceBlue
                        )
                    }
                }
            }

            item {
                DanayarLayeredCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        MetricBox(
                            value = PersianUtils.toPersianPercent(report.scorePercent),
                            label = "نمره کل",
                            color = if (report.scorePercent >= 70) SuccessGreen else WarmOrange
                        )
                        MetricBox(
                            value = PersianUtils.toPersianInt(report.correctCount),
                            label = "پاسخ صحیح",
                            color = SuccessGreen
                        )
                        MetricBox(
                            value = PersianUtils.toPersianInt(report.incorrectCount),
                            label = "پاسخ غلط",
                            color = MaterialTheme.colorScheme.error
                        )
                        MetricBox(
                            value = PersianUtils.toPersianInt(report.unansweredCount),
                            label = "بی‌پاسخ",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "دقت در سؤالات پاسخ‌داده‌شده: ${PersianUtils.toPersianPercent(report.answeredAccuracyPercent)} • زمان: ${PersianUtils.formatDurationMinutesSeconds(report.durationSeconds)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            state.diagnostic.comparisonSummary?.let { cmp ->
                if (cmp.latestAttemptId == report.attemptId) {
                    item {
                        DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.primaryContainer, borderColor = OceanBlue) {
                            Text(
                                text = "مقایسه با آزمون قبلی",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val sign = if (cmp.scoreDelta >= 0) "+" else ""
                            Text(
                                text = "تغییر نمره: $sign${PersianUtils.toPersianPercent(cmp.scoreDelta)} (از ${PersianUtils.toPersianPercent(cmp.previousScorePercent)} به ${PersianUtils.toPersianPercent(cmp.latestScorePercent)})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (cmp.scoreDelta >= 0) SuccessGreen else WarmOrange
                            )
                            if (cmp.improvedTopics.isNotEmpty()) {
                                Text("پیشرفت در: ${cmp.improvedTopics.joinToString("، ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }
            }

            if (report.subjectBreakdowns.isNotEmpty()) {
                item {
                    DanayarLayeredCard {
                        Text("عملکرد به تفکیک درس", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        report.subjectBreakdowns.forEach { subj ->
                            AnimatedMasteryBar(
                                label = "${subj.subjectTitleFa} (${subj.masteryLabelFa})",
                                percent = subj.scorePercent,
                                accentColor = if (subj.scorePercent >= 70) SuccessGreen else OceanBlue
                            )
                            Text(
                                text = "صحیح: ${PersianUtils.toPersianInt(subj.correct)} | نادرست: ${PersianUtils.toPersianInt(subj.incorrect)} | بی‌پاسخ: ${PersianUtils.toPersianInt(subj.unanswered)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }

            if (report.difficultyBreakdowns.isNotEmpty() || report.cognitiveBreakdowns.isNotEmpty()) {
                item {
                    DanayarLayeredCard {
                        Text("تحلیل بر اساس دشواری و بُعد شناختی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        report.difficultyBreakdowns.forEach { d ->
                            AnimatedMasteryBar(
                                label = "${d.labelFa} (${PersianUtils.toPersianInt(d.correct)} از ${PersianUtils.toPersianInt(d.total)})",
                                percent = d.scorePercent,
                                accentColor = OceanBlue
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        if (report.cognitiveBreakdowns.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            report.cognitiveBreakdowns.forEach { c ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(c.labelFa, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "${PersianUtils.toPersianInt(c.correct)} از ${PersianUtils.toPersianInt(c.total)} (${PersianUtils.toPersianPercent(c.scorePercent)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (report.chapterBreakdowns.isNotEmpty()) {
                item {
                    DanayarLayeredCard {
                        Text("تحلیل فصل‌ها و تفکیک خطا", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        report.chapterBreakdowns.forEach { ch ->
                            val cls = DiagnosisClassification.entries.firstOrNull { it.name == ch.classification }
                                ?: DiagnosisClassification.INSUFFICIENT_DATA
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ch.chapterTitleFa, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text(cls.titleFa, style = MaterialTheme.typography.labelSmall, color = when (cls) {
                                        DiagnosisClassification.MASTERED -> SuccessGreen
                                        DiagnosisClassification.CARELESS_MISTAKE -> WarmOrange
                                        DiagnosisClassification.REAL_GAP -> MaterialTheme.colorScheme.error
                                        DiagnosisClassification.INSUFFICIENT_DATA -> OceanBlue
                                    })
                                }
                                Text(
                                    text = PersianUtils.toPersianPercent(ch.scorePercent),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            item {
                DanayarLayeredCard {
                    Text("جمع‌بندی نقاط قوت، شکاف‌ها و پیش‌نیازها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (report.strengths.isNotEmpty()) {
                        Text("نقاط قوت (تسلط کافی):", fontWeight = FontWeight.Bold, color = SuccessGreen, style = MaterialTheme.typography.labelLarge)
                        report.strengths.forEach {
                            Text("• $it", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    if (report.carelessMistakeTopics.isNotEmpty()) {
                        Text("موارد مشکوک به بی‌دقتی (نیاز به تمرین سرعتی):", fontWeight = FontWeight.Bold, color = WarmOrange, style = MaterialTheme.typography.labelLarge)
                        report.carelessMistakeTopics.forEach {
                            Text("• $it", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    if (report.weaknesses.isNotEmpty()) {
                        Text("مباحث نیازمند آموزش مجدد:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                        report.weaknesses.forEach {
                            Text("• $it", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    if (report.missingPrerequisites.isNotEmpty()) {
                        Text("پیش‌نیازهای پیشنهادی برای مرور:", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                        report.missingPrerequisites.forEach {
                            Text("• $it", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (report.recommendations.isNotEmpty()) {
                item {
                    Text(
                        text = "برنامه پیشنهادی رفع اشکال و تمرین",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(report.recommendations, key = { it.id }) { rec ->
                    DanayarLayeredCard(
                        containerColor = if (rec.completed) SuccessGreen.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                        borderColor = if (rec.completed) SuccessGreen else OceanBlue.copy(alpha = 0.4f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (rec.completed) Icons.Rounded.CheckCircle else Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = if (rec.completed) SuccessGreen else OceanBlue
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.lessonTitleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${rec.subjectTitleFa} • ${rec.chapterTitleFa}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(rec.reasonFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onOpenLesson(rec.lessonId) },
                                modifier = Modifier.weight(1f).testTag("report_open_lesson_${rec.lessonId}")
                            ) {
                                Text("مطالعه درس‌نامه")
                            }
                            Button(
                                onClick = { onOpenExercises(rec.lessonId) },
                                modifier = Modifier.weight(1f).testTag("report_open_ex_${rec.lessonId}"),
                                colors = ButtonDefaults.buttonColors(containerColor = OceanBlue)
                            ) {
                                Text("حل ${PersianUtils.toPersianInt(rec.targetExerciseCount)} تمرین")
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { showQuestionReviews = !showQuestionReviews },
                    modifier = Modifier.fillMaxWidth().testTag("report_toggle_reviews_btn")
                ) {
                    Text(if (showQuestionReviews) "بستن مرور سؤالات و پاسخ‌نامه تشریحی" else "مشاهده پاسخ‌نامه تشریحی سؤالات (${PersianUtils.toPersianInt(report.questionReviews.size)})")
                }
            }

            if (showQuestionReviews) {
                itemsIndexed(report.questionReviews) { idx, q ->
                    val statusEnum = QuestionResponseStatus.entries.firstOrNull { it.name == q.status }
                        ?: QuestionResponseStatus.SKIPPED_UNANSWERED
                    DanayarLayeredCard(
                        containerColor = when (statusEnum) {
                            QuestionResponseStatus.ANSWERED_CORRECT -> SuccessGreen.copy(alpha = 0.08f)
                            QuestionResponseStatus.ANSWERED_INCORRECT -> MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
                            QuestionResponseStatus.SKIPPED_UNANSWERED -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = "سؤال ${PersianUtils.toPersianInt(idx + 1)} — ${statusEnum.titleFa}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = when (statusEnum) {
                                QuestionResponseStatus.ANSWERED_CORRECT -> SuccessGreen
                                QuestionResponseStatus.ANSWERED_INCORRECT -> MaterialTheme.colorScheme.error
                                QuestionResponseStatus.SKIPPED_UNANSWERED -> OceanBlue
                            }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        PersianProseWithMath(text = q.promptFa, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "پاسخ شما: ${q.userAnswer.ifBlank { "بی‌پاسخ" }}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "پاسخ صحیح: ${q.correctAnswer}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SuccessGreen,
                            fontWeight = FontWeight.Bold
                        )
                        if (q.explanationFa.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            PersianProseWithMath(text = "توضیح: ${q.explanationFa}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                GlossyPrimaryButton(
                    text = "مشاهده برنامه یادگیری شخصی من",
                    onClick = onOpenPersonalizedPlan,
                    testTag = "report_open_plan_btn"
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val mode = DiagnosticMode.entries.firstOrNull { it.name == report.mode }
                            ?: DiagnosticMode.SUBJECT_DIAGNOSTIC
                        onRetakeDiagnostic(report.grade, report.trackId, report.subjectIds, mode)
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("شرکت در آزمون مجدد برای سنجش پیشرفت")
                }
            }
        }
    }
}

@Composable
private fun MetricBox(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
