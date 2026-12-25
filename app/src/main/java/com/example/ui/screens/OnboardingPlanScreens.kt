package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.PersianUtils
import com.example.domain.model.AcademicTrack
import com.example.domain.model.LearningStyle
import com.example.domain.model.Subject
import com.example.ui.components.DanaMascot
import com.example.ui.components.DanaMood
import com.example.ui.components.DanayarLayeredCard
import com.example.ui.components.DanayarTopBar
import com.example.ui.components.GlossyPrimaryButton
import com.example.ui.components.PersianProseWithMath
import com.example.ui.theme.IceBlue
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.SuccessGreen

@Composable
fun GradeSelectionScreen(
    selectedGrade: Int,
    onBack: () -> Unit,
    onGradeSelected: (Int) -> Unit
) {
    var grade by remember { mutableIntStateOf(selectedGrade.coerceIn(7, 12)) }
    val gradeDescriptions = mapOf(
        7 to "پایه هفتم — دوره متوسطه اول",
        8 to "پایه هشتم — دوره متوسطه اول",
        9 to "پایه نهم — آمادگی انتخاب رشته",
        10 to "پایه دهم — آغاز دوره متوسطه دوم",
        11 to "پایه یازدهم — تثبیت دروس تخصصی",
        12 to "پایه دوازدهم — آمادگی امتحان نهایی"
    )

    Scaffold(
        topBar = { DanayarTopBar(title = "انتخاب پایه تحصیلی", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "در کدام پایه تحصیل می‌کنید؟",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "محتوای کتاب‌های درسی، آزمون‌ها و تمرین‌های دانایار دقیقاً بر اساس پایه شما تنظیم می‌شود.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            (7..12).forEach { g ->
                val isSelected = grade == g
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { grade = g }
                        .testTag("grade_option_$g"),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) OceanBlue else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "پایه ${PersianUtils.toPersianInt(g)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = gradeDescriptions[g].orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) OceanBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            GlossyPrimaryButton(
                text = "ادامه",
                onClick = { onGradeSelected(grade) },
                testTag = "grade_next_button"
            )
        }
    }
}

@Composable
fun AcademicTrackSelectionScreen(
    grade: Int,
    initialTrackId: String,
    onBack: () -> Unit,
    onTrackSelected: (AcademicTrack) -> Unit
) {
    val availableTracks = if (grade <= 9) {
        listOf(AcademicTrack.GENERAL)
    } else {
        listOf(
            AcademicTrack.MATH_PHYSICS,
            AcademicTrack.EXPERIMENTAL,
            AcademicTrack.HUMANITIES,
            AcademicTrack.VOCATIONAL
        )
    }
    var selectedTrack by remember {
        mutableStateOf(
            availableTracks.firstOrNull { it.id == initialTrackId } ?: availableTracks.first()
        )
    }

    Scaffold(
        topBar = { DanayarTopBar(title = "انتخاب رشته تحصیلی", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "رشته یا شاخه تحصیلی پایه ${PersianUtils.toPersianInt(grade)}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )

            availableTracks.forEach { track ->
                val isSelected = selectedTrack == track
                DanayarLayeredCard(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    borderColor = if (isSelected) OceanBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    onClick = { selectedTrack = track },
                    modifier = Modifier.testTag("track_${track.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.titleFa,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = track.descriptionFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        RadioButton(selected = isSelected, onClick = { selectedTrack = track })
                    }
                }
            }

            GlossyPrimaryButton(
                text = "تأیید و انتخاب درس‌ها",
                onClick = { onTrackSelected(selectedTrack) },
                testTag = "track_next_button"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectSelectionScreen(
    subjects: List<Subject>,
    initialSelectedIds: List<String>,
    initialDailyMinutes: Int,
    initialStyle: LearningStyle,
    initialParentPinEnabled: Boolean,
    onBack: () -> Unit,
    onStartLearningDirectly: (
        selectedIds: List<String>,
        dailyMinutes: Int,
        style: LearningStyle,
        parentLink: Boolean
    ) -> Unit = { _, _, _, _ -> },
    onContinueToDiagnostic: (
        selectedIds: List<String>,
        dailyMinutes: Int,
        style: LearningStyle,
        parentLink: Boolean
    ) -> Unit
) {
    val chosen = remember {
        mutableStateListOf<String>().apply {
            val defaults = initialSelectedIds.ifEmpty { subjects.map { it.id } }
            addAll(defaults)
        }
    }
    var dailyMinutes by remember { mutableIntStateOf(initialDailyMinutes.coerceIn(15, 120)) }
    var style by remember { mutableStateOf(initialStyle) }
    var linkParent by remember { mutableStateOf(initialParentPinEnabled) }

    Scaffold(
        topBar = { DanayarTopBar(title = "تنظیم هدف و دروس", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "دروس مورد نظر خود را انتخاب کنید",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subjects.forEach { subject ->
                    val isSelected = subject.id in chosen
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (isSelected && chosen.size > 1) chosen.remove(subject.id)
                            else if (!isSelected) chosen.add(subject.id)
                        },
                        label = { Text(subject.titleFa, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("subject_chip_${subject.id}")
                    )
                }
            }

            DanayarLayeredCard {
                Text(
                    text = "هدف مطالعه روزانه: ${PersianUtils.toPersianInt(dailyMinutes)} دقیقه",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Slider(
                    value = dailyMinutes.toFloat(),
                    onValueChange = { dailyMinutes = (it.toInt() / 5) * 5 },
                    valueRange = 15f..120f
                )
                Text(
                    text = "روش یادگیری ترجیحی شما:",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                LearningStyle.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { style = option }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = style == option, onClick = { style = option })
                        Column {
                            Text(option.titleFa, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(option.descriptionFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            DanayarLayeredCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("اتصال اختیاری حساب والدین", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "فعال‌سازی قفل پین برای گزارش پیشرفت و محدودیت خرید",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = linkParent, onCheckedChange = { linkParent = it })
                }
            }

            DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.primaryContainer, borderColor = OceanBlue) {
                Text(
                    text = "نحوه شروع یادگیری خود را انتخاب کنید",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "آزمون تعیین سطح کاملاً اختیاری است؛ حتی بدون آزمون، به تمام کتاب‌های درسی، فصل‌ها و تمرین‌ها دسترسی آزاد دارید.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlossyPrimaryButton(
                    text = "شروع یادگیری (ورود مستقیم به داشبورد)",
                    onClick = { onStartLearningDirectly(chosen.toList(), dailyMinutes, style, linkParent) },
                    testTag = "subject_skip_diagnostic_button"
                )
                Spacer(modifier = Modifier.height(8.dp))
                androidx.compose.material3.OutlinedButton(
                    onClick = { onContinueToDiagnostic(chosen.toList(), dailyMinutes, style, linkParent) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("subject_next_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, OceanBlue)
                ) {
                    Text("شرکت در آزمون تعیین سطح اختیاری", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun DiagnosticAssessmentScreen(
    grade: Int,
    onBack: () -> Unit,
    onDiagnosticFinished: (correctCount: Int, total: Int) -> Unit
) {
    // Kept for backwards compatibility in tests; main app uses AdaptiveDiagnosticScreen
    val questions = remember(grade) {
        listOf(
            Triple(
                "اگر [[math:2x - 5 = 9]] باشد، مقدار [[math:x]] چند است؟",
                listOf("۵", "۷", "۶", "۴"),
                "۷"
            ),
            Triple(
                "یکای استاندارد چگالی در دستگاه بین‌المللی SI کدام است؟",
                listOf("گرم بر سانتی‌مترمکعب", "کیلوگرم بر مترمکعب", "نیوتن بر متر", "لیتر بر ثانیه"),
                "کیلوگرم بر مترمکعب"
            ),
            Triple(
                "تعداد زیرمجموعه‌های یک مجموعه سه‌عضوی چند است؟",
                listOf("۶", "۸", "۹", "۳"),
                "۸"
            )
        )
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<String?>(null) }
    val current = questions[currentIndex]

    Scaffold(
        topBar = { DanayarTopBar(title = "ارزیابی اولیه سطح علمی", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LinearProgressIndicator(
                progress = { (currentIndex + 1).toFloat() / questions.size.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )
            Text(
                text = "پرسش ${PersianUtils.toPersianInt(currentIndex + 1)} از ${PersianUtils.toPersianInt(questions.size)}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            DanayarLayeredCard {
                PersianProseWithMath(
                    text = current.first,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            current.second.forEach { opt ->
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
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            GlossyPrimaryButton(
                text = if (currentIndex == questions.lastIndex) "مشاهده برنامه شخصی من" else "سؤال بعدی",
                enabled = selectedOption != null,
                onClick = {
                    val isRight = selectedOption == current.third
                    val updatedCorrect = if (isRight) correctCount + 1 else correctCount
                    if (currentIndex < questions.lastIndex) {
                        correctCount = updatedCorrect
                        selectedOption = null
                        currentIndex++
                    } else {
                        onDiagnosticFinished(updatedCorrect, questions.size)
                    }
                },
                testTag = "diag_submit_button"
            )
        }
    }
}

@Composable
fun PersonalizedPlanScreen(
    studentName: String,
    grade: Int,
    dailyGoalMinutes: Int,
    planOverview: com.example.domain.assessment.PersonalizedPlanOverview? = null,
    diagnosticCorrect: Int = 0,
    diagnosticTotal: Int = 0,
    onOpenLesson: (String) -> Unit = {},
    onOpenDiagnosticHub: () -> Unit = {},
    onOpenDiagnosticReport: () -> Unit = {},
    onFinishOnboarding: () -> Unit
) {
    Scaffold(
        topBar = { DanayarTopBar(title = "مسیر یادگیری شخصی‌سازی‌شده", onBack = onFinishOnboarding) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DanaMascot(mood = DanaMood.CELEBRATE, size = 104.dp)
            Text(
                text = planOverview?.headerTitleFa ?: "برنامه یادگیری $studentName آماده است!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )

            DanayarLayeredCard {
                if (planOverview != null && planOverview.isFromDiagnostic && planOverview.latestReport != null) {
                    val rep = planOverview.latestReport
                    Text(
                        text = "نتیجه تعیین سطح: ${PersianUtils.toPersianInt(rep.correctCount)} از ${PersianUtils.toPersianInt(rep.totalQuestions)} (${PersianUtils.toPersianPercent(rep.scorePercent)})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SuccessGreen
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = planOverview.headerSubtitleFa, style = MaterialTheme.typography.bodyMedium)
                } else if (diagnosticTotal > 0) {
                    Text(
                        text = "نتیجه تعیین سطح: ${PersianUtils.toPersianInt(diagnosticCorrect)} از ${PersianUtils.toPersianInt(diagnosticTotal)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SuccessGreen
                    )
                } else {
                    Text(
                        text = planOverview?.headerSubtitleFa
                            ?: "برنامه استاندارد پایه ${PersianUtils.toPersianInt(grade)} فعال است و تمام دروس و تمرین‌ها بدون محدودیت باز هستند.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• هدف روزانه: ${PersianUtils.toPersianInt(dailyGoalMinutes)} دقیقه مطالعه پیوسته",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "• پایه هدف: پایه ${PersianUtils.toPersianInt(grade)} بر اساس کتب رسمی chap.sch.ir",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (planOverview != null && planOverview.masteredTopics.isNotEmpty()) {
                DanayarLayeredCard(containerColor = SuccessGreen.copy(alpha = 0.1f), borderColor = SuccessGreen) {
                    Text("مباحث تسلط‌یافته (نیازی به تکرار پایه ندارند):", fontWeight = FontWeight.Bold, color = SuccessGreen)
                    Spacer(modifier = Modifier.height(4.dp))
                    planOverview.masteredTopics.take(5).forEach { topic ->
                        Text("✓ $topic", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (planOverview != null && planOverview.steps.isNotEmpty()) {
                Text(
                    text = "گام‌های پیشنهادی مسیر یادگیری",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                planOverview.steps.take(10).forEach { step ->
                    DanayarLayeredCard(
                        onClick = { onOpenLesson(step.lessonId) },
                        modifier = Modifier.testTag("plan_step_${step.lessonId}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(step.lessonTitleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${step.subjectTitleFa} • ${step.chapterTitleFa} (${PersianUtils.toPersianInt(step.exerciseCount)} تمرین)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (step.isPriorityReview) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = step.statusBadgeFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (step.isPriorityReview) OceanBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(step.reasonFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (planOverview?.latestReport != null) {
                androidx.compose.material3.OutlinedButton(
                    onClick = onOpenDiagnosticReport,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("مشاهده کارنامه کامل تعیین سطح", fontWeight = FontWeight.Bold)
                }
            } else {
                androidx.compose.material3.OutlinedButton(
                    onClick = onOpenDiagnosticHub,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("انجام آزمون تعیین سطح اختیاری برای شخصی‌سازی بیشتر")
                }
            }

            GlossyPrimaryButton(
                text = "ورود به صفحه اصلی دانایار",
                onClick = onFinishOnboarding,
                testTag = "plan_start_button"
            )
        }
    }
}
