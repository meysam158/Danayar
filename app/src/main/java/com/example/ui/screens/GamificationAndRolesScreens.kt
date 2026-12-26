package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.PersianUtils
import com.example.core.RewardedUnlockType
import com.example.domain.assessment.DiagnosticEntryStatus
import com.example.domain.assessment.MasteryLevel
import com.example.domain.model.DailyMission
import com.example.domain.model.Flashcard
import com.example.domain.model.LeagueTier
import com.example.domain.model.LessonNodeStatus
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
import com.example.ui.components.WeeklyStudyBarChart
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IceBlue
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmOrange
import com.example.ui.viewmodel.DanayarMainUiState

@Composable
fun FlashcardsScreen(
    flashcards: List<Flashcard>,
    state: DanayarMainUiState,
    onBack: () -> Unit,
    onRateCard: (flashcardId: String, level: Int) -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = tween(durationMillis = 400),
        label = "flashcard_flip"
    )

    Scaffold(
        topBar = { DanayarTopBar(title = "فلش‌کارت‌های مرور هوشمند", onBack = onBack) }
    ) { innerPadding ->
        if (flashcards.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("فلش‌کارتی یافت نشد.")
            }
            return@Scaffold
        }

        val card = flashcards[index % flashcards.size]
        val confidence = state.flashcardMastery[card.id]?.confidenceLevel ?: 0

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SourceVerificationChip(status = card.verificationStatus)
                Text(
                    text = "کارت ${PersianUtils.toPersianInt((index % flashcards.size) + 1)} از ${PersianUtils.toPersianInt(flashcards.size)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            DanayarLayeredCard(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        rotationY = rotation
                        cameraDistance = 12f * density
                    }
                    .testTag("flashcard_card"),
                containerColor = if (rotation <= 90f) MaterialTheme.colorScheme.surface else DeepNavy,
                onClick = { flipped = !flipped }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (rotation > 90f) rotationY = 180f
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (rotation <= 90f) {
                            Text(
                                text = "پرسش / مفهوم (برای مشاهده پاسخ ضربه بزنید)",
                                style = MaterialTheme.typography.labelMedium,
                                color = OceanBlue
                            )
                            PersianProseWithMath(
                                text = card.frontFa,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            if (!card.mathFront.isNullOrBlank()) {
                                MathExpressionBox(expression = card.mathFront)
                            }
                        } else {
                            Text(
                                text = "پاسخ و نکته کلیدی",
                                style = MaterialTheme.typography.labelMedium,
                                color = SkyBlue
                            )
                            PersianProseWithMath(
                                text = card.backFa,
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            if (!card.mathBack.isNullOrBlank()) {
                                MathExpressionBox(expression = card.mathBack)
                            }
                            Text(
                                text = "منبع: ${card.sourceReference}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IceBlue
                            )
                        }
                    }
                }
            }

            Text(
                text = when (confidence) {
                    3 -> "وضعیت تسلط: مسلط ✓"
                    2 -> "وضعیت تسلط: متوسط"
                    1 -> "وضعیت تسلط: نیازمند تکرار"
                    else -> "میزان تسلط خود روی این کارت را ثبت کنید:"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        onRateCard(card.id, 1)
                        flipped = false
                        index = (index + 1) % flashcards.size
                    },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, WarmOrange)
                ) {
                    Text("سخت بود", color = WarmOrange, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        onRateCard(card.id, 2)
                        flipped = false
                        index = (index + 1) % flashcards.size
                    },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, OceanBlue)
                ) {
                    Text("متوسط", color = OceanBlue, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        onRateCard(card.id, 3)
                        flipped = false
                        index = (index + 1) % flashcards.size
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) {
                    Text("بلدم ✓", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ProgressAnalyticsScreen(
    state: DanayarMainUiState,
    subjects: List<Subject>,
    onBack: () -> Unit,
    onOpenDiagnosticHub: () -> Unit = {},
    onOpenDiagnosticReport: (String) -> Unit = {}
) {
    val completed = state.lessonProgress.values.count {
        it.status == LessonNodeStatus.COMPLETED.name || it.status == LessonNodeStatus.PERFECT.name
    }
    val weeklyData = remember(state.dailyStudyMinutesDone) {
        listOf(
            "شنبه" to 22,
            "یک‌شنبه" to 30,
            "دوشنبه" to 18,
            "سه‌شنبه" to 35,
            "چهارشنبه" to 25,
            "پنج‌شنبه" to 15,
            "امروز" to state.dailyStudyMinutesDone
        )
    }

    Scaffold(
        topBar = { DanayarTopBar(title = "نمودار پیشرفت و تحلیل یادگیری", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DanayarLayeredCard {
                    Text("عملکرد مطالعه هفتگی (دقیقه)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    WeeklyStudyBarChart(dayMinutes = weeklyData)
                }
            }

            item {
                DanayarLayeredCard {
                    Text("شاخص‌های کلیدی دانش‌آموز", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(PersianUtils.toPersianInt(state.profile.xp.toInt()), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = OceanBlue)
                            Text("کل XP", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(PersianUtils.toPersianInt(completed), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = SuccessGreen)
                            Text("درس‌های تکمیل‌شده", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(PersianUtils.toPersianInt(state.examAttempts.size), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = WarmOrange)
                            Text("آزمون‌های ثبت‌شده", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            item {
                val diagState = state.diagnostic
                val latestReport = diagState.diagnosticReports.firstOrNull()
                val cmp = diagState.comparisonSummary
                DanayarLayeredCard(
                    modifier = Modifier.testTag("analytics_diagnostic_card"),
                    containerColor = if (latestReport != null) MaterialTheme.colorScheme.surface else IceBlue,
                    borderColor = OceanBlue.copy(alpha = 0.45f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Assessment, contentDescription = null, tint = OceanBlue)
                        Text(
                            text = "روند تعیین سطح و آمادگی پایه",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "وضعیت ارزیابی: ${diagState.entryStatus.titleFa}",
                        style = MaterialTheme.typography.labelLarge,
                        color = OceanBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (latestReport != null) {
                        val mastery = MasteryLevel.entries.firstOrNull { it.name == latestReport.masteryLevel }
                            ?: MasteryLevel.DEVELOPING
                        AnimatedMasteryBar(
                            label = "آخرین نمره تعیین سطح (${mastery.titleFa})",
                            percent = latestReport.scorePercent,
                            accentColor = if (latestReport.scorePercent >= 70) SuccessGreen else WarmOrange
                        )
                        if (cmp != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            val sign = if (cmp.scoreDelta >= 0) "+" else ""
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = if (cmp.scoreDelta >= 0) SuccessGreen else WarmOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "روند تغییر نسبت به ارزیابی قبلی: $sign${PersianUtils.toPersianPercent(cmp.scoreDelta)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (cmp.scoreDelta >= 0) SuccessGreen else WarmOrange
                                )
                            }
                        }
                        if (latestReport.strengths.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "نقاط قوت: ${latestReport.strengths.take(3).joinToString("، ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SuccessGreen
                            )
                        }
                        if (latestReport.weaknesses.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "نیازمند تقویت: ${latestReport.weaknesses.take(3).joinToString("، ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onOpenDiagnosticReport(latestReport.attemptId) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("analytics_open_latest_report_btn")
                            ) {
                                Text("کارنامه تحلیلی", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onOpenDiagnosticHub,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("analytics_open_diag_hub_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = OceanBlue)
                            ) {
                                Text("مرکز سنجش", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Text(
                            text = if (diagState.entryStatus == DiagnosticEntryStatus.SKIPPED) {
                                "آزمون تعیین سطح اولیه رد شده و تمام درس‌ها به صورت استاندارد باز هستند. در صورت تمایل می‌توانید هر زمان ارزیابی اختیاری بدهید."
                            } else {
                                "هنوز کارنامه تعیین سطحی ثبت نشده است. با انجام یک آزمون کوتاه، نقاط قوت و مباحث نیازمند مرور در این بخش نمایش داده می‌شوند."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = RoyalNavy
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenDiagnosticHub,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("analytics_open_diag_hub_btn"),
                            border = BorderStroke(1.dp, OceanBlue)
                        ) {
                            Text("ورود به مرکز آزمون تعیین سطح اختیاری", fontWeight = FontWeight.Bold, color = OceanBlue)
                        }
                    }
                }
            }

            item {
                DanayarLayeredCard {
                    Text("پیشرفت به تفکیک درس‌های پایه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    subjects.forEach { subj ->
                        val totalLessons = subj.chapters.sumOf { it.lessons.size }.coerceAtLeast(1)
                        val doneInSubj = state.lessonProgress.values.count {
                            it.subjectId == subj.id &&
                                (it.status == LessonNodeStatus.COMPLETED.name || it.status == LessonNodeStatus.PERFECT.name)
                        }
                        val pct = ((doneInSubj * 100) / totalLessons).coerceIn(0, 100)
                        AnimatedMasteryBar(
                            label = subj.titleFa,
                            percent = pct,
                            accentColor = Color(subj.accentColorHex)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardScreen(
    state: DanayarMainUiState,
    onBack: () -> Unit
) {
    val tier = LeagueTier.fromRaw(state.profile.leagueTier)
    Scaffold(
        topBar = { DanayarTopBar(title = "جدول رده‌بندی و لیگ هفتگی", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                DanayarLayeredCard(containerColor = DeepNavy, borderColor = GoldAccent.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(40.dp))
                        Column {
                            Text(tier.titleFa, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Text(
                                text = "امتیاز هفتگی شما: ${PersianUtils.toPersianInt(state.profile.weeklyXp.toInt())} XP",
                                style = MaterialTheme.typography.bodySmall,
                                color = IceBlue
                            )
                        }
                    }
                }
            }

            items(state.leaderboard) { entry ->
                DanayarLayeredCard(
                    containerColor = if (entry.isCurrentUser) IceBlue else MaterialTheme.colorScheme.surface,
                    borderColor = if (entry.isCurrentUser) OceanBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (entry.rank <= 3) GoldAccent else OceanBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = PersianUtils.toPersianInt(entry.rank),
                                    color = if (entry.rank <= 3) DeepNavy else Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column {
                                Text(
                                    text = if (entry.isCurrentUser) "${entry.displayName} (شما)" else entry.displayName,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(entry.gradeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            text = "${PersianUtils.toPersianInt(entry.weeklyXp)} XP",
                            fontWeight = FontWeight.ExtraBold,
                            color = OceanBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MissionsScreen(
    state: DanayarMainUiState,
    onBack: () -> Unit,
    onClaimMission: (DailyMission) -> Unit,
    onRequestRewardedAd: (RewardedUnlockType) -> Unit
) {
    Scaffold(
        topBar = { DanayarTopBar(title = "مأموریت‌های روزانه و جوایز", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.missions) { mission ->
                val ready = mission.currentProgress >= mission.targetProgress && !mission.claimed
                DanayarLayeredCard {
                    Text(mission.titleFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (mission.currentProgress.toFloat() / mission.targetProgress).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "پاداش: +${PersianUtils.toPersianInt(mission.rewardXp)} XP و +${PersianUtils.toPersianInt(mission.rewardDiamonds)} الماس",
                            style = MaterialTheme.typography.labelMedium,
                            color = WarmOrange,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            enabled = ready,
                            onClick = { onClaimMission(mission) },
                            modifier = Modifier.testTag("claim_mission_${mission.id}")
                        ) {
                            Text(if (mission.claimed) "دریافت شد" else if (ready) "دریافت جایزه" else "در جریان")
                        }
                    }
                }
            }

            if (!state.isVip) {
                item {
                    DanayarLayeredCard(containerColor = IceBlue, borderColor = OceanBlue) {
                        Text(
                            text = "دریافت سهمیه اضافی اختیاری (تبلیغ جایزه‌دار)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DeepNavy
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "تماشای تبلیغ کاملاً اختیاری است و هرگز وسط درس یا آزمون نمایش داده نمی‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RoyalNavy
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onRequestRewardedAd(RewardedUnlockType.EXTRA_AI_QUESTION) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.PlayCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(RewardedUnlockType.EXTRA_AI_QUESTION.titleFa)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementsScreen(
    state: DanayarMainUiState,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = { DanayarTopBar(title = "نشان‌ها و دستاوردهای سه‌بعدی", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.achievements) { badge ->
                val accent = Color(badge.tierColorHex)
                DanayarLayeredCard(
                    containerColor = if (badge.unlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                    borderColor = if (badge.unlocked) accent else MaterialTheme.colorScheme.outline
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(if (badge.unlocked) accent else Color.Gray.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (badge.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(badge.titleFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(badge.descriptionFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (badge.unlocked) "بازشده ✓ (${badge.progressLabel})" else "پیشرفت: ${badge.progressLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (badge.unlocked) SuccessGreen else OceanBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ParentDashboardScreen(
    state: DanayarMainUiState,
    parentUnlocked: Boolean,
    onVerifyPin: (String) -> Boolean,
    onLockDashboard: () -> Unit,
    onSaveControls: (dailyLimitMinutes: Int, spendingBlocked: Boolean, notificationsEnabled: Boolean) -> Unit,
    onBack: () -> Unit,
    onOpenDiagnosticReport: (String) -> Unit = {}
) {
    var pinInput by remember { mutableStateOf("") }
    var pinConfirmation by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    val isPinSetup = state.settings.parentPinCode.isBlank()

    Scaffold(
        topBar = {
            DanayarTopBar(
                title = "پنل نظارت و کنترل والدین",
                onBack = onBack,
                actions = {
                    if (parentUnlocked) {
                        OutlinedButton(onClick = onLockDashboard, modifier = Modifier.padding(end = 8.dp)) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("قفل")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (!parentUnlocked) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.FamilyRestroom, contentDescription = null, tint = OceanBlue, modifier = Modifier.size(56.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("ورود به بخش والدین", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isPinSetup) {
                        "برای فعال‌سازی پنل والدین، یک رمز ۴ رقمی انتخاب و دوباره وارد کنید."
                    } else {
                        "برای مشاهده گزارش تحصیلی و مدیریت محدودیت خرید، رمز ۴ رقمی والدین را وارد کنید."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.take(4) },
                    label = { Text(if (isPinSetup) "رمز جدید ۴ رقمی" else "رمز ۴ رقمی والدین") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("parent_pin_input")
                )
                if (isPinSetup) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pinConfirmation,
                        onValueChange = { pinConfirmation = it.take(4) },
                        label = { Text("تکرار رمز جدید") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("parent_pin_confirm_input")
                    )
                }
                if (!pinError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(pinError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                }
                Spacer(modifier = Modifier.height(14.dp))
                GlossyPrimaryButton(
                    text = "بازگشایی پنل والدین",
                    onClick = {
                        val normalized = PersianUtils.toLatinDigits(pinInput.trim())
                        val normalizedConfirmation = PersianUtils.toLatinDigits(pinConfirmation.trim())
                        when {
                            !com.example.core.ParentPinPolicy.isValid(normalized) -> {
                                pinError = "رمز باید دقیقاً ۴ رقم باشد."
                            }
                            isPinSetup && normalized != normalizedConfirmation -> {
                                pinError = "تکرار رمز با رمز انتخاب‌شده یکسان نیست."
                            }
                            !onVerifyPin(normalized) -> {
                                pinError = "رمز واردشده نادرست است."
                            }
                            else -> {
                                pinError = null
                            }
                        }
                    },
                    testTag = "parent_unlock_btn"
                )
            }
            return@Scaffold
        }

        var dailyLimit by remember(state.profile.parentDailyLimitMinutes) {
            mutableIntStateOf(state.profile.parentDailyLimitMinutes.toInt().coerceIn(15, 240))
        }
        var spendingBlocked by remember(state.profile.parentSpendingBlocked) {
            mutableStateOf(state.profile.parentSpendingBlocked)
        }
        var notifyParent by remember(state.settings.parentNotificationsEnabled) {
            mutableStateOf(state.settings.parentNotificationsEnabled)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            DanayarLayeredCard(containerColor = DeepNavy) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = AccentCyan)
                    Column {
                        Text(
                            text = "گزارش عملکرد ${state.profile.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "پایه ${PersianUtils.toPersianInt(state.profile.grade)} • مطالعه امروز: ${PersianUtils.toPersianInt(state.dailyStudyMinutesDone)} دقیقه",
                            style = MaterialTheme.typography.bodySmall,
                            color = IceBlue
                        )
                    }
                }
            }

            DanayarLayeredCard {
                Text("محدودیت زمان مطالعه روزانه: ${PersianUtils.toPersianInt(dailyLimit)} دقیقه", fontWeight = FontWeight.Bold)
                Slider(
                    value = dailyLimit.toFloat(),
                    onValueChange = { dailyLimit = (it.toInt() / 15) * 15 },
                    valueRange = 15f..240f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("مسدودسازی خریدهای درون‌برنامه‌ای", fontWeight = FontWeight.Bold)
                        Text("جلوگیری از خرید اشتراک یا بسته بدون تأیید والدین", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = spendingBlocked, onCheckedChange = { spendingBlocked = it })
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("دریافت خلاصه گزارش هفتگی", fontWeight = FontWeight.Bold)
                        Text("اطلاع‌رسانی درباره پیشرفت و مباحث نیازمند مرور", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = notifyParent, onCheckedChange = { notifyParent = it })
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlossyPrimaryButton(
                    text = "ذخیره تنظیمات والدین",
                    onClick = { onSaveControls(dailyLimit, spendingBlocked, notifyParent) },
                    testTag = "parent_save_btn"
                )
            }

            val latestDiag = state.diagnostic.diagnosticReports.firstOrNull()
            DanayarLayeredCard(modifier = Modifier.testTag("parent_diagnostic_summary_card")) {
                Text("گزارش ارزیابی سطح و مباحث نیازمند توجه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "وضعیت تعیین سطح: ${state.diagnostic.entryStatus.titleFa}",
                    style = MaterialTheme.typography.labelLarge,
                    color = OceanBlue,
                    fontWeight = FontWeight.Bold
                )
                if (latestDiag != null) {
                    val mastery = MasteryLevel.entries.firstOrNull { it.name == latestDiag.masteryLevel }
                        ?: MasteryLevel.DEVELOPING
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• آخرین ارزیابی: ${latestDiag.titleFa} — ${PersianUtils.toPersianPercent(latestDiag.scorePercent)} (${mastery.titleFa})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    state.diagnostic.comparisonSummary?.let { cmp ->
                        val sign = if (cmp.scoreDelta >= 0) "+" else ""
                        Text(
                            text = "• روند تغییر نسبت به قبل: $sign${PersianUtils.toPersianPercent(cmp.scoreDelta)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (cmp.scoreDelta >= 0) SuccessGreen else WarmOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (latestDiag.strengths.isNotEmpty()) {
                        Text(
                            text = "• نقاط قوت: ${latestDiag.strengths.take(3).joinToString("، ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SuccessGreen
                        )
                    }
                    if (latestDiag.weaknesses.isNotEmpty()) {
                        Text(
                            text = "• مباحث نیازمند تقویت: ${latestDiag.weaknesses.take(3).joinToString("، ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (latestDiag.carelessMistakeTopics.isNotEmpty()) {
                        Text(
                            text = "• موارد مشکوک به بی‌دقتی: ${latestDiag.carelessMistakeTopics.take(2).joinToString("، ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmOrange
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onOpenDiagnosticReport(latestDiag.attemptId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("parent_open_diag_report_btn")
                    ) {
                        Text("مشاهده کارنامه کامل تعیین سطح", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (state.diagnostic.entryStatus == DiagnosticEntryStatus.SKIPPED) {
                            "دانش‌آموز مسیر مستقیم بدون آزمون اولیه را انتخاب کرده و تمام دروس در دسترس اوست."
                        } else {
                            "هنوز آزمون تعیین سطحی توسط دانش‌آموز ثبت نشده است."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            DanayarLayeredCard {
                Text("سوابق آزمون‌ها و تمرین‌ها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                if (state.examAttempts.isEmpty()) {
                    Text("هنوز آزمونی در کارنامه دانش‌آموز ثبت نشده است.", style = MaterialTheme.typography.bodySmall)
                } else {
                    state.examAttempts.take(4).forEach { exam ->
                        Text(
                            text = "• ${exam.examTitle}: ${PersianUtils.toPersianPercent(exam.scorePercent.toInt())}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TeacherClassroomScreen(
    state: DanayarMainUiState,
    subjects: List<Subject>,
    onBack: () -> Unit,
    onCreateClassroom: (title: String, grade: Int, subjectId: String) -> Unit,
    onAddAssignment: (classroomId: String) -> Unit,
    onGoGoogleLogin: () -> Unit
) {
    var titleInput by remember { mutableStateOf("") }
    var selectedGrade by remember { mutableIntStateOf(state.profile.grade.coerceIn(7, 12)) }
    var selectedSubjectId by remember { mutableStateOf(subjects.firstOrNull()?.id ?: "math_10") }

    Scaffold(
        topBar = { DanayarTopBar(title = "مدیریت کلاس درس و معلمان", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!state.isAuthenticated) {
                item {
                    DanayarLayeredCard(containerColor = IceBlue, borderColor = OceanBlue) {
                        Text("نیازمند ورود با حساب گوگل", fontWeight = FontWeight.Bold, color = DeepNavy)
                        Text(
                            text = "برای ایجاد کلاس درسی ابری و صدور کد دعوت دانش‌آموزان در فایراستور، با حساب گوگل وارد شوید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RoyalNavy
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = onGoGoogleLogin) {
                            Text("ورود با حساب گوگل")
                        }
                    }
                }
            }

            item {
                DanayarLayeredCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.School, contentDescription = null, tint = OceanBlue)
                        Text("ایجاد کلاس جدید", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("عنوان کلاس (مثلاً: ریاضی ۱ - دهم الف)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("teacher_class_title_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((7..12).toList()) { g ->
                            FilterChip(
                                selected = selectedGrade == g,
                                onClick = { selectedGrade = g },
                                label = { Text("پایه ${PersianUtils.toPersianInt(g)}") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    GlossyPrimaryButton(
                        text = "ثبت کلاس در فضای ابری",
                        enabled = titleInput.isNotBlank(),
                        onClick = {
                            onCreateClassroom(titleInput, selectedGrade, selectedSubjectId)
                            titleInput = ""
                        },
                        testTag = "teacher_create_class_btn"
                    )
                }
            }

            items(state.classrooms) { cls ->
                DanayarLayeredCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cls.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "پایه ${PersianUtils.toPersianInt(cls.grade.toInt())} • کد دعوت: ${cls.inviteCode}",
                                style = MaterialTheme.typography.bodySmall,
                                color = OceanBlue,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "تعداد تکالیف ثبت‌شده: ${PersianUtils.toPersianInt(cls.assignmentCount.toInt())} • اعضا: ${PersianUtils.toPersianInt(cls.memberUids.size)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = { onAddAssignment(cls.id) }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("تکلیف")
                        }
                    }
                }
            }

            item {
                DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        text = "یادداشت شفافیت قابلیت‌ها: ایجاد کلاس، صدور کد دعوت و شمارنده تکالیف به صورت واقعی روی فایراستور پیاده‌سازی شده است. اتصال سازمانی به سامانه دانش‌آموزی مدارس (LMS/شاد) در فاز بعدی توسعه سرور مدارس قرار دارد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
