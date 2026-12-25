package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ContentVerificationStatus
import com.example.core.OfficialSourcesPolicy
import com.example.core.PersianUtils
import com.example.domain.model.AcademicTrack
import com.example.domain.model.CurriculumSearchHit
import com.example.domain.model.LeagueTier
import com.example.domain.model.Lesson
import com.example.domain.model.LessonNodeStatus
import com.example.domain.model.SearchHitKind
import com.example.domain.model.Subject
import com.example.navigation.DanayarRoutes
import com.example.ui.components.AnimatedMasteryBar
import com.example.ui.components.DanaMascot
import com.example.ui.components.DanaMood
import com.example.ui.components.DanayarLayeredCard
import com.example.ui.components.DanayarTopBar
import com.example.ui.components.GlossyPrimaryButton
import com.example.ui.components.LearningPathNodeButton
import com.example.ui.components.OfflineBanner
import com.example.ui.components.SourceVerificationChip
import com.example.ui.components.StatBadgePill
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    state: DanayarMainUiState,
    subjects: List<Subject>,
    allLessons: List<Lesson>,
    onNavigate: (String) -> Unit
) {
    val profile = state.profile
    val league = LeagueTier.fromRaw(profile.leagueTier)
    val nextLesson = remember(subjects, state.lessonProgress, allLessons) {
        val trackLessons = subjects.flatMap { it.chapters }.flatMap { it.lessons }
            .ifEmpty { allLessons }
        trackLessons.firstOrNull { lesson ->
            val st = state.lessonProgress[lesson.id]?.status
            st == null || st == LessonNodeStatus.AVAILABLE.name ||
                st == LessonNodeStatus.IN_PROGRESS.name ||
                st == LessonNodeStatus.REVIEW_REQUIRED.name
        } ?: trackLessons.firstOrNull()
    }
    val weakLessons = state.lessonProgress.values.filter {
        it.status == LessonNodeStatus.REVIEW_REQUIRED.name || it.mistakesCount > 0
    }
    val completedCount = state.lessonProgress.values.count {
        it.status == LessonNodeStatus.COMPLETED.name || it.status == LessonNodeStatus.PERFECT.name
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!state.isOnline) {
            item {
                OfflineBanner(onOpenOfflineHub = { onNavigate(DanayarRoutes.OFFLINE_STATE) })
            }
        }

        // Top Header with Mascot & Stats
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(listOf(DeepNavy, RoyalNavy, OceanBlue)))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "سلام ${profile.displayName}!",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "پایه ${PersianUtils.toPersianInt(profile.grade)} • ${AcademicTrack.fromId(profile.academicTrack).titleFa} • ${PersianUtils.formatJalaliDate()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = IceBlue
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onNavigate(DanayarRoutes.NOTIFICATIONS) },
                                modifier = Modifier.testTag("home_notifications_btn")
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = "اعلان‌ها", tint = Color.White)
                            }
                            IconButton(
                                onClick = { onNavigate(DanayarRoutes.SETTINGS) },
                                modifier = Modifier.testTag("home_settings_btn")
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "تنظیمات", tint = Color.White)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DanaMascot(mood = DanaMood.HAPPY, size = 72.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatBadgePill(
                                    icon = Icons.Rounded.LocalFireDepartment,
                                    valueText = "${PersianUtils.toPersianInt(profile.streakDays.toInt())} روز",
                                    tint = WarmOrange
                                )
                                StatBadgePill(
                                    icon = Icons.Rounded.AutoAwesome,
                                    valueText = "${PersianUtils.toPersianInt(profile.xp.toInt())} XP",
                                    tint = SkyBlue
                                )
                                StatBadgePill(
                                    icon = Icons.Rounded.Diamond,
                                    valueText = PersianUtils.toPersianInt(profile.diamonds.toInt()),
                                    tint = AccentCyan
                                )
                            }
                            Text(
                                text = "${league.titleFa} • وضعیت عضویت: ${if (state.isVip) "دانایار VIP" else "طرح رایگان"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IceBlue
                            )
                        }
                    }

                    if (nextLesson != null) {
                        GlossyPrimaryButton(
                            text = "ادامه یادگیری: ${nextLesson.titleFa}",
                            onClick = { onNavigate(DanayarRoutes.lessonDetail(nextLesson.id)) },
                            testTag = "home_continue_learning_btn",
                            accentGradient = listOf(AccentCyan, SuccessGreen)
                        )
                    }
                }
            }
        }

        // Guest Upgrade Banner if not signed in with Google
        if (!state.isAuthenticated) {
            item {
                DanayarLayeredCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    borderColor = OceanBlue,
                    onClick = { onNavigate(DanayarRoutes.LOGIN) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "حساب مهمان فعال است",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "برای همگام‌سازی ابری پیشرفت، گزارش والدین و کلاس درس، با گوگل وارد شوید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "اتصال",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Daily Progress + Weak Topic Reminder
        item {
            DanayarLayeredCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "پیشرفت مطالعه امروز",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${PersianUtils.toPersianInt(state.dailyStudyMinutesDone)} از ${PersianUtils.toPersianInt(profile.dailyGoalMinutes)} دقیقه",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                val goalRatio = (state.dailyStudyMinutesDone.toFloat() / profile.dailyGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { goalRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp),
                    color = SuccessGreen,
                    trackColor = SuccessGreen.copy(alpha = 0.16f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "دروس تکمیل‌شده: ${PersianUtils.toPersianInt(completedCount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (weakLessons.isNotEmpty())
                            "نیازمند مرور: ${PersianUtils.toPersianInt(weakLessons.size)} مبحث"
                        else "بدون مبحث ضعیف ثبت‌شده",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (weakLessons.isNotEmpty()) WarmOrange else SuccessGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Optional Diagnostic Assessment & Personalized Path Card (never blocks content)
        item {
            val pausedSession = state.diagnostic.pausedSessions.firstOrNull()
            val latestReport = state.diagnostic.diagnosticReports.firstOrNull()
            DanayarLayeredCard(
                modifier = Modifier.testTag("home_diagnostic_card"),
                containerColor = if (pausedSession != null) WarmOrange.copy(alpha = 0.12f) else MaterialTheme.colorScheme.primaryContainer,
                borderColor = if (pausedSession != null) WarmOrange else OceanBlue
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                pausedSession != null -> "ادامه آزمون تعیین سطح ناتمام"
                                latestReport != null -> "کارنامه تعیین سطح و مسیر شخصی"
                                else -> "آزمون تعیین سطح هوشمند (اختیاری)"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                pausedSession != null -> "${pausedSession.titleFa} • سؤال ${PersianUtils.toPersianInt(pausedSession.currentIndex + 1)} از ${PersianUtils.toPersianInt(pausedSession.targetQuestionCount)}"
                                latestReport != null -> "آخرین نتیجه: ${PersianUtils.toPersianPercent(latestReport.scorePercent)} • ${PersianUtils.toPersianInt(latestReport.recommendations.size)} پیشنهاد مطالعه فعال"
                                else -> "مسیر استاندارد کتاب‌های پایه ${PersianUtils.toPersianInt(profile.grade)} باز است؛ برای شخصی‌سازی دقیق‌تر می‌توانید ارزیابی بدهید."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onNavigate(DanayarRoutes.DIAGNOSTIC_HUB) },
                        modifier = Modifier.weight(1f).testTag("home_open_diag_hub_btn")
                    ) {
                        Text(if (pausedSession != null) "ادامه / مرکز سنجش" else "تعیین سطح", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            if (latestReport != null) onNavigate(DanayarRoutes.DIAGNOSTIC_REPORT)
                            else onNavigate(DanayarRoutes.PERSONALIZED_PLAN)
                        },
                        modifier = Modifier.weight(1f).testTag("home_open_plan_btn")
                    ) {
                        Text(if (latestReport != null) "کارنامه تحلیلی" else "برنامه مطالعه", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Daily Missions Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مأموریت‌های روزانه",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "مشاهده همه",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onNavigate(DanayarRoutes.MISSIONS) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.missions) { mission ->
                    DanayarLayeredCard(
                        modifier = Modifier.width(240.dp),
                        onClick = { onNavigate(DanayarRoutes.MISSIONS) }
                    ) {
                        Text(
                            text = mission.titleFa,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (mission.currentProgress.toFloat() / mission.targetProgress).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "+${PersianUtils.toPersianInt(mission.rewardXp)} XP • +${PersianUtils.toPersianInt(mission.rewardDiamonds)} الماس",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Recommended Textbook Subjects & Official Sources
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "کتاب‌های درسی رشته شما (${PersianUtils.toPersianInt(subjects.size)})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "تمام پایه‌ها (۷–۱۲)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable { onNavigate(DanayarRoutes.GRADE_OVERVIEW) }
                        .testTag("home_all_grades_link")
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(subjects) { subject ->
                    val exCount = subject.chapters.sumOf { it.totalExercisesCount }
                    DanayarLayeredCard(
                        modifier = Modifier.width(235.dp),
                        onClick = { onNavigate(DanayarRoutes.subjectOverview(subject.id)) }
                    ) {
                        Text(
                            text = subject.titleFa,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${PersianUtils.toPersianInt(subject.chapters.size)} فصل • ${PersianUtils.toPersianInt(exCount)} تمرین • کد ${PersianUtils.toPersianDigits(subject.textbookSource.bookCode)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        AnimatedMasteryBar(
                            label = "پوشش استخراج منبع",
                            percent = subject.textbookSource.pageCoveragePercent,
                            accentColor = Color(subject.accentColorHex)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            DanayarLayeredCard(
                modifier = Modifier.testTag("home_coverage_dashboard_card"),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                borderColor = OceanBlue.copy(alpha = 0.5f),
                onClick = { onNavigate(DanayarRoutes.COVERAGE_DASHBOARD) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = OceanBlue)
                        Column {
                            Text(
                                text = "نقشه کامل پوشش کتب درسی (۷ تا ۱۲)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "مشاهده آمار واقعی فصل‌ها، درس‌ها و بانک تمرین",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Text(
                        text = "مشاهده",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Quick Tools & Ecosystems Grid
        item {
            Text(
                text = "ابزارهای هوشمند و بخش‌های ویژه",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            val quickLinks = listOf(
                Triple("حل سؤال با دوربین", Icons.Rounded.CameraAlt, DanayarRoutes.CAMERA_SOLVER),
                Triple("فلش‌کارت‌ها", Icons.Rounded.Style, DanayarRoutes.FLASHCARDS),
                Triple("نمودار پیشرفت", Icons.Rounded.BarChart, DanayarRoutes.PROGRESS_ANALYTICS),
                Triple("جدول لیگ", Icons.Rounded.Leaderboard, DanayarRoutes.LEADERBOARD),
                Triple("نشان‌های افتخار", Icons.Rounded.EmojiEvents, DanayarRoutes.ACHIEVEMENTS),
                Triple("پنل والدین", Icons.Rounded.FamilyRestroom, DanayarRoutes.PARENT_DASHBOARD),
                Triple("کلاس معلم", Icons.Rounded.School, DanayarRoutes.TEACHER_CLASSROOM),
                Triple("فروشگاه بسته‌ها", Icons.Rounded.Storefront, DanayarRoutes.PACKAGE_STORE)
            )
            FlowRow(
                maxItemsInEachRow = 2,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                quickLinks.forEach { (title, icon, route) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigate(route) }
                            .testTag("quick_$route"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = OceanBlue, modifier = Modifier.size(22.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Clearly Separated Premium VIP Offer
        if (!state.isVip) {
            item {
                DanayarLayeredCard(
                    containerColor = DeepNavy,
                    borderColor = GoldAccent.copy(alpha = 0.6f),
                    onClick = { onNavigate(DanayarRoutes.VIP_PLANS) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(36.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ارتقا به دانایار VIP یا اشتراک خانواده",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "سهمیه بالاتر معلم هوشمند، حل تصویری نامحدودتر و تجربه بدون تبلیغ",
                                style = MaterialTheme.typography.bodySmall,
                                color = IceBlue
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onNavigate(DanayarRoutes.VIP_PLANS) },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, GoldAccent)
                        ) {
                            Text("طرح‌های VIP", color = GoldAccent, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onNavigate(DanayarRoutes.FAMILY_PLAN) },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, SkyBlue)
                        ) {
                            Text("طرح خانواده", color = SkyBlue, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LearningPathScreen(
    state: DanayarMainUiState,
    subjects: List<Subject>,
    onOpenLesson: (String) -> Unit,
    onOpenGradeOverview: () -> Unit
) {
    val activeSubject = subjects.firstOrNull()
    val pathLessons = subjects.flatMap { subject ->
        subject.chapters.flatMap { chapter ->
            chapter.lessons.map { lesson -> subject to lesson }
        }
    }

    val priorityLessonIds = remember(state.diagnostic.personalizedPlan) {
        state.diagnostic.personalizedPlan?.steps
            ?.filter { it.isPriorityReview }
            ?.map { it.lessonId }
            ?.toSet()
            ?: emptySet()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            DanayarLayeredCard(
                containerColor = RoyalNavy,
                borderColor = AccentCyan.copy(alpha = 0.4f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مسیر یادگیری پایه ${PersianUtils.toPersianInt(state.profile.grade)}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = activeSubject?.titleFa ?: "کتاب‌های درسی منتخب شما",
                            style = MaterialTheme.typography.bodySmall,
                            color = IceBlue
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenGradeOverview,
                        border = BorderStroke(1.dp, SkyBlue)
                    ) {
                        Text("همه پایه‌ها", color = SkyBlue)
                    }
                }
            }
        }

        itemsIndexed(pathLessons) { index, (subject, lesson) ->
            val progress = state.lessonProgress[lesson.id]
            val nodeStatus = when {
                progress != null -> LessonNodeStatus.entries.firstOrNull { it.name == progress.status }
                    ?: LessonNodeStatus.AVAILABLE
                lesson.id in priorityLessonIds -> LessonNodeStatus.REVIEW_REQUIRED
                index == 0 && state.lessonProgress.isNotEmpty() -> LessonNodeStatus.IN_PROGRESS
                else -> LessonNodeStatus.AVAILABLE
            }
            val waveOffset = when (index % 4) {
                0 -> 0f
                1 -> 0.7f
                2 -> 0f
                else -> -0.7f
            }
            LearningPathNodeButton(
                title = lesson.titleFa,
                subtitle = "${subject.titleFa} • صفحه ${PersianUtils.toPersianInt(lesson.pageNumber)}" +
                    if (lesson.id in priorityLessonIds) " • پیشنهاد تقویتی" else "",
                status = nodeStatus,
                offsetFraction = waveOffset,
                onClick = { onOpenLesson(lesson.id) }
            )
        }
    }
}

@Composable
fun GradeOverviewScreen(
    initialGrade: Int,
    allSubjects: List<Subject>,
    onBack: () -> Unit,
    onSelectSubject: (String) -> Unit,
    onSearch: (query: String, grade: Int?, trackId: String?) -> List<CurriculumSearchHit> = { q, g, t ->
        val normQ = PersianUtils.normalizePersianText(q).lowercase().trim()
        allSubjects.filter { s ->
            (g == null || s.grade == g) &&
                (t.isNullOrBlank() || t in s.trackIds) &&
                PersianUtils.normalizePersianText(s.titleFa).lowercase().contains(normQ)
        }.map { s ->
            CurriculumSearchHit(
                kind = SearchHitKind.SUBJECT,
                grade = s.grade,
                subjectId = s.id,
                subjectTitleFa = s.titleFa,
                titleFa = s.titleFa,
                subtitleFa = "پایه ${PersianUtils.toPersianInt(s.grade)} • ${PersianUtils.toPersianInt(s.chapters.size)} فصل",
                verificationStatus = ContentVerificationStatus.VERIFIED_TEXTBOOK
            )
        }
    },
    onOpenChapter: (String) -> Unit = {},
    onOpenLesson: (String) -> Unit = {},
    onOpenCoverageDashboard: () -> Unit = {}
) {
    var selectedGrade by remember { mutableIntStateOf(initialGrade.coerceIn(7, 12)) }
    var selectedTrackId by remember(selectedGrade) { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val availableTracks = remember(selectedGrade) {
        if (selectedGrade <= 9) listOf(AcademicTrack.GENERAL)
        else AcademicTrack.entries.filter { it != AcademicTrack.GENERAL }
    }

    val filtered = remember(selectedGrade, selectedTrackId, allSubjects) {
        allSubjects.filter { s ->
            s.grade == selectedGrade &&
                (selectedTrackId == null || selectedTrackId in s.trackIds)
        }
    }

    val searchHits = remember(searchQuery, selectedGrade, selectedTrackId, allSubjects) {
        if (searchQuery.isBlank()) emptyList()
        else onSearch(searchQuery, selectedGrade, selectedTrackId)
    }

    Scaffold(
        topBar = { DanayarTopBar(title = "کتاب‌های درسی پایه‌های ۷ تا ۱۲", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.primaryContainer, borderColor = OceanBlue) {
                    Text(
                        text = "نقشه پوشش منابع رسمی آموزش‌وپرورش",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "منبع اصلی: ${OfficialSourcesPolicy.CHAP_BASE_URL} و ${OfficialSourcesPolicy.OERP_BASE_URL}\nدرصد پوشش هر کتاب بر اساس صفحات و فصل‌های استخراج‌شده و بازبینی‌شده محاسبه می‌شود و بخش‌های ناقص صریحاً اعلام می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenCoverageDashboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_coverage_dashboard_btn"),
                        border = BorderStroke(1.dp, OceanBlue)
                    ) {
                        Text("مشاهده گزارش جامع پوشش کل پایه‌ها", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grade_search_input"),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "جستجو") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "پاک کردن جستجو")
                            }
                        }
                    },
                    label = { Text("جستجو در کتاب‌ها، فصل‌ها، درس‌ها و تعاریف پایه ${PersianUtils.toPersianInt(selectedGrade)}") }
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items((7..12).toList()) { g ->
                        FilterChip(
                            selected = selectedGrade == g,
                            onClick = { selectedGrade = g },
                            modifier = Modifier.testTag("grade_chip_$g"),
                            label = { Text("پایه ${PersianUtils.toPersianInt(g)}", fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTrackId == null,
                            onClick = { selectedTrackId = null },
                            modifier = Modifier.testTag("track_chip_ALL"),
                            label = { Text("همه رشته‌ها") }
                        )
                    }
                    items(availableTracks) { track ->
                        FilterChip(
                            selected = selectedTrackId == track.id,
                            onClick = {
                                selectedTrackId = if (selectedTrackId == track.id) null else track.id
                            },
                            modifier = Modifier.testTag("track_chip_${track.id}"),
                            label = { Text(track.titleFa) }
                        )
                    }
                }
            }

            if (searchQuery.isNotBlank()) {
                if (searchHits.isEmpty()) {
                    item {
                        DanayarLayeredCard {
                            Text(
                                text = "نتیجه‌ای برای «$searchQuery» در پایه ${PersianUtils.toPersianInt(selectedGrade)} یافت نشد.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    item {
                        Text(
                            text = "نتایج جستجو (${PersianUtils.toPersianInt(searchHits.size)} مورد)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(searchHits) { hit ->
                        DanayarLayeredCard(
                            modifier = Modifier.testTag("search_hit_${hit.kind.name}_${hit.subjectId}"),
                            onClick = {
                                when {
                                    hit.lessonId != null -> onOpenLesson(hit.lessonId)
                                    hit.chapterId != null -> onOpenChapter(hit.chapterId)
                                    else -> onSelectSubject(hit.subjectId)
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = hit.kind.titleFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                SourceVerificationChip(status = hit.verificationStatus)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(hit.titleFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = hit.subtitleFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (filtered.isEmpty()) {
                item {
                    DanayarLayeredCard {
                        Text(
                            text = "کتب این پایه/رشته در حال تکمیل استخراج از chap.sch.ir هستند.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                items(filtered) { subject ->
                    val src = subject.textbookSource
                    val lessonsCount = subject.chapters.sumOf { it.lessons.size }
                    val exercisesCount = subject.chapters.sumOf { it.totalExercisesCount }
                    DanayarLayeredCard(
                        modifier = Modifier.testTag("grade_subject_${subject.id}"),
                        onClick = { onSelectSubject(subject.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = subject.titleFa,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            SourceVerificationChip(
                                status = if (src.isComplete) ContentVerificationStatus.VERIFIED_TEXTBOOK
                                else ContentVerificationStatus.INCOMPLETE_COVERAGE
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${PersianUtils.toPersianInt(subject.chapters.size)} فصل • ${PersianUtils.toPersianInt(lessonsCount)} درس • ${PersianUtils.toPersianInt(exercisesCount)} تمرین",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "کد کتاب: ${PersianUtils.toPersianDigits(src.bookCode)} | ${src.editionYear} | ${PersianUtils.toPersianInt(src.processedPages)} از ${PersianUtils.toPersianInt(src.totalPages)} صفحه پردازش‌شده",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        AnimatedMasteryBar(
                            label = "درصد پوشش واقعی کتاب",
                            percent = src.pageCoveragePercent,
                            accentColor = Color(subject.accentColorHex)
                        )
                        if (!src.missingSectionsNote.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "وضعیت بخش‌های باقی‌مانده: ${src.missingSectionsNote}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmOrange
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SubjectOverviewScreen(
    subject: Subject?,
    onBack: () -> Unit,
    onOpenChapters: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
    onOpenChapterDetail: (String) -> Unit = {}
) {
    Scaffold(
        topBar = { DanayarTopBar(title = subject?.titleFa ?: "نمای کلی درس", onBack = onBack) }
    ) { innerPadding ->
        if (subject == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("درس مورد نظر یافت نشد.")
            }
            return@Scaffold
        }
        val src = subject.textbookSource
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DanayarLayeredCard {
                    Text(subject.titleFa, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "منبع رسمی: ${src.officialUrl}\nکد کتاب: ${PersianUtils.toPersianDigits(src.bookCode)} • سال تحصیلی: ${src.academicYear}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AnimatedMasteryBar(
                        label = "پوشش فصل‌ها (${PersianUtils.toPersianInt(src.coveredChapters)} از ${PersianUtils.toPersianInt(src.totalChapters)})",
                        percent = src.pageCoveragePercent
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    GlossyPrimaryButton(
                        text = "مشاهده فهرست فصل‌ها و درس‌ها",
                        onClick = { onOpenChapters(subject.id) }
                    )
                }
            }

            items(subject.chapters) { chapter ->
                DanayarLayeredCard(onClick = { onOpenChapterDetail(chapter.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "فصل ${PersianUtils.toPersianInt(chapter.number)}: ${chapter.titleFa}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "جزئیات فصل",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "${chapter.descriptionFa} (صفحات ${chapter.pageRange})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    chapter.lessons.forEach { lesson ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onOpenLesson(lesson.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(lesson.titleFa, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text("صفحه ${PersianUtils.toPersianInt(lesson.pageNumber)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChapterListScreen(
    subject: Subject?,
    downloadedLessonIds: Set<String>,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onToggleDownload: (Lesson) -> Unit,
    onOpenChapterDetail: (String) -> Unit = {}
) {
    Scaffold(
        topBar = { DanayarTopBar(title = "فصل‌های ${subject?.titleFa.orEmpty()}", onBack = onBack) }
    ) { innerPadding ->
        if (subject == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("فهرست فصل‌ها در دسترس نیست.")
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(subject.chapters) { chapter ->
                DanayarLayeredCard(onClick = { onOpenChapterDetail(chapter.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "فصل ${PersianUtils.toPersianInt(chapter.number)}: ${chapter.titleFa}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        SourceVerificationChip(status = chapter.verificationStatus)
                    }
                    if (chapter.descriptionFa.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = chapter.descriptionFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    chapter.lessons.forEach { lesson ->
                        val isSaved = lesson.id in downloadedLessonIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clickable { onOpenLesson(lesson.id) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lesson.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "صفحه ${PersianUtils.toPersianInt(lesson.pageNumber)} • ${PersianUtils.toPersianInt(lesson.exercises.size)} تمرین",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = { onToggleDownload(lesson) }) {
                                Text(if (isSaved) "ذخیره‌شده ✓" else "ذخیره آفلاین", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
