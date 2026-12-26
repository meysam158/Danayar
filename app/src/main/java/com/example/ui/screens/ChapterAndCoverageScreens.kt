package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import com.example.core.ContentVerificationStatus
import com.example.core.CoverageSummaryStats
import com.example.core.LessonCompletenessValidator
import com.example.core.OfficialSourcesPolicy
import com.example.core.PersianUtils
import com.example.core.TextbookSource
import com.example.domain.model.Chapter
import com.example.domain.model.Lesson
import com.example.domain.model.Subject
import com.example.ui.components.AnimatedMasteryBar
import com.example.ui.components.DanaMascot
import com.example.ui.components.DanaMood
import com.example.ui.components.DanayarLayeredCard
import com.example.ui.components.DanayarTopBar
import com.example.ui.components.GlossyPrimaryButton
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChapterDetailScreen(
    subject: Subject?,
    chapter: Chapter?,
    downloadedLessonIds: Set<String>,
    onBack: () -> Unit,
    onOpenLesson: (String) -> Unit,
    onToggleDownload: (Lesson) -> Unit,
    onOpenChapterExam: (String) -> Unit
) {
    val chapterReport = remember(subject, chapter) {
        if (subject != null && chapter != null) {
            LessonCompletenessValidator.validateChapter(chapter, subject)
        } else null
    }
    Scaffold(
        topBar = {
            DanayarTopBar(
                title = chapter?.let { "فصل ${PersianUtils.toPersianInt(it.number)}: ${it.titleFa}" }
                    ?: "جزئیات فصل",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        if (subject == null || chapter == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("فصل مورد نظر یافت نشد.")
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
                DanayarLayeredCard(containerColor = DeepNavy, borderColor = AccentCyan.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SourceVerificationChip(status = chapter.verificationStatus)
                        val isChapterComplete = chapterReport?.isComplete == true
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isChapterComplete) SuccessGreen.copy(alpha = 0.2f)
                            else WarmOrange.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = if (isChapterComplete) "محتوای کامل فصل"
                                else "نیازمند تکمیل (${PersianUtils.toPersianInt(chapterReport?.completeLessonsCount ?: 0)}/${PersianUtils.toPersianInt(chapterReport?.totalLessonsCount ?: 0)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isChapterComplete) SuccessGreen else WarmOrange,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${subject.titleFa} • فصل ${PersianUtils.toPersianInt(chapter.number)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SkyBlue
                    )
                    Text(
                        text = chapter.titleFa,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = chapter.introductionFa.ifBlank { chapter.descriptionFa },
                        style = MaterialTheme.typography.bodyMedium,
                        color = IceBlue
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "صفحات: ${chapter.pageRange} • ${PersianUtils.toPersianInt(chapter.lessons.size)} درس • ${PersianUtils.toPersianInt(chapter.totalExercisesCount)} تمرین",
                        style = MaterialTheme.typography.labelMedium,
                        color = SkyBlue
                    )
                }
            }

            if (chapter.topicsList.isNotEmpty()) {
                item {
                    DanayarLayeredCard {
                        Text(
                            text = "سرفصل‌های آموزشی فصل",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            chapter.topicsList.forEach { topic ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, OceanBlue.copy(alpha = 0.3f))
                                ) {
                                    PersianProseWithMath(
                                        text = topic,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (chapter.importantDefinitions.isNotEmpty()) {
                item {
                    DanayarLayeredCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.BookmarkAdded, contentDescription = null, tint = OceanBlue)
                            Text(
                                text = "تعاریف و مفاهیم کلیدی",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        chapter.importantDefinitions.forEach { def ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = def.term,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    PersianProseWithMath(
                                        text = def.definition,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "درس‌های این فصل (${PersianUtils.toPersianInt(chapter.lessons.size)} درس)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(chapter.lessons) { lesson ->
                val isSaved = lesson.id in downloadedLessonIds
                val lessonReport = chapterReport?.lessonReports?.firstOrNull { it.lessonId == lesson.id }
                DanayarLayeredCard(
                    modifier = Modifier.testTag("chapter_lesson_${lesson.id}"),
                    onClick = { onOpenLesson(lesson.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lesson.titleFa,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "صفحه ${PersianUtils.toPersianInt(lesson.pageNumber)} • ${PersianUtils.toPersianInt(lesson.exercises.size)} تمرین • حدود ${PersianUtils.toPersianInt(lesson.estimatedMinutes)} دقیقه",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (lessonReport != null) {
                                Text(
                                    text = if (lessonReport.isComplete) "درس کامل (حداقل ۱۰ سؤال + آموزش کامل ✓)"
                                    else "ناقص: ${lessonReport.missingRequirements.firstOrNull().orEmpty()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (lessonReport.isComplete) SuccessGreen else WarmOrange,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        OutlinedButton(onClick = { onToggleDownload(lesson) }) {
                            Text(if (isSaved) "ذخیره‌شده ✓" else "آفلاین", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (chapter.keyPoints.isNotEmpty()) {
                item {
                    DanayarLayeredCard(containerColor = MaterialTheme.colorScheme.primaryContainer, borderColor = SkyBlue) {
                        Text(
                            text = "نکات طلایی جمع‌بندی فصل",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        chapter.keyPoints.forEach { pt ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(vertical = 3.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                PersianProseWithMath(text = pt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }
            }

            if (chapter.commonMistakes.isNotEmpty()) {
                item {
                    DanayarLayeredCard(
                        containerColor = WarmOrange.copy(alpha = 0.12f),
                        borderColor = WarmOrange
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarmOrange)
                            Text(
                                text = "اشتباهات رایج دانش‌آموزان",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = WarmOrange
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        chapter.commonMistakes.forEach { mistake ->
                            PersianProseWithMath(
                                text = "• $mistake",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            if (chapter.selfAssessmentPrompt.isNotBlank()) {
                item {
                    DanayarLayeredCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = OceanBlue)
                            Text(
                                text = "خودارزیابی پیش از آزمون",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        PersianProseWithMath(
                            text = chapter.selfAssessmentPrompt,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            if (!chapter.chapterExamId.isNullOrBlank()) {
                item {
                    GlossyPrimaryButton(
                        text = "شروع آزمون فصلی",
                        onClick = { onOpenChapterExam(chapter.chapterExamId) },
                        testTag = "chapter_exam_btn",
                        accentGradient = listOf(AccentCyan, OceanBlue)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoverageDashboardScreen(
    stats: CoverageSummaryStats,
    sources: List<TextbookSource>,
    onBack: () -> Unit,
    onSelectSubject: (String) -> Unit
) {
    Scaffold(
        topBar = { DanayarTopBar(title = "پایش پوشش برنامه درسی (۷ تا ۱۲)", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DanayarLayeredCard(containerColor = DeepNavy, borderColor = AccentCyan.copy(alpha = 0.5f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DanaMascot(mood = DanaMood.THINKING, size = 68.dp, floating = false)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "گزارش واقعی پوشش منابع رسمی",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "مبتنی بر ${OfficialSourcesPolicy.CHAP_BASE_URL} و ${OfficialSourcesPolicy.OERP_BASE_URL} — بدون اعداد ساختگی",
                                style = MaterialTheme.typography.labelSmall,
                                color = IceBlue
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    AnimatedMasteryBar(
                        label = "درصد تکمیل درس‌های تأییدشده",
                        percent = stats.verifiedContentCompletionPercent,
                        accentColor = SuccessGreen
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AnimatedMasteryBar(
                        label = "درصد پوشش صفحات کتاب درسی",
                        percent = stats.overallCoveragePercent,
                        accentColor = AccentCyan
                    )
                }
            }

            item {
                FlowRow(
                    maxItemsInEachRow = 2,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CoverageMetricTile(
                        title = "کتب رسمی و پایه‌ها",
                        value = "${PersianUtils.toPersianInt(stats.totalBooksDiscovered)} کتاب (${PersianUtils.toPersianInt(stats.totalGradesCount)} پایه)",
                        subtitle = "${PersianUtils.toPersianInt(stats.totalSubjectsCount)} عنوان درسی • کامل: ${PersianUtils.toPersianInt(stats.completeBooksCount)}",
                        modifier = Modifier.weight(1f)
                    )
                    CoverageMetricTile(
                        title = "فصل‌ها و درس‌ها",
                        value = "${PersianUtils.toPersianInt(stats.completeLessonsCount)} از ${PersianUtils.toPersianInt(stats.totalLessonsCount)} درس کامل",
                        subtitle = "فصل فعال: ${PersianUtils.toPersianInt(stats.populatedChaptersCount)}/${PersianUtils.toPersianInt(stats.totalChaptersIdentified)} (کامل: ${PersianUtils.toPersianInt(stats.completeChaptersCount)})",
                        modifier = Modifier.weight(1f)
                    )
                    CoverageMetricTile(
                        title = "بانک سؤالات تأییدشده",
                        value = "${PersianUtils.toPersianInt(stats.totalQuestionsCount)} پرسش",
                        subtitle = "کتاب درسی: ${PersianUtils.toPersianInt(stats.verifiedTextbookQuestionsCount)} | هم‌تراز: ${PersianUtils.toPersianInt(stats.authoredPracticeQuestionsCount)}",
                        modifier = Modifier.weight(1f)
                    )
                    CoverageMetricTile(
                        title = "درس‌های زیر ۱۰ سؤال / بازبینی",
                        value = "${PersianUtils.toPersianInt(stats.lessonsUnderTenQuestionsCount)} درس <۱۰ سؤال",
                        subtitle = "در صف بازبینی: ${PersianUtils.toPersianInt(stats.lessonsAwaitingReviewCount)} • صفحات ناقص: ${PersianUtils.toPersianInt(stats.missingPagesTotal)}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (stats.incompleteLessonSummaries.isNotEmpty() || stats.missingTextbookTitles.isNotEmpty()) {
                item {
                    DanayarLayeredCard(
                        containerColor = WarmOrange.copy(alpha = 0.12f),
                        borderColor = WarmOrange
                    ) {
                        Text(
                            text = "موارد ناقص یا نیازمند تکمیل محتوا (صادقانه)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = WarmOrange
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        stats.incompleteLessonSummaries.take(8).forEach { line ->
                            Text("• $line", style = MaterialTheme.typography.labelSmall)
                        }
                        stats.missingTextbookTitles.take(8).forEach { line ->
                            Text("• $line", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "وضعیت تفکیکی پایه‌های هفتم تا دوازدهم",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(stats.perGradeStats) { gs ->
                DanayarLayeredCard(modifier = Modifier.testTag("coverage_grade_${gs.grade}")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "پایه ${PersianUtils.toPersianInt(gs.grade)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        SourceVerificationChip(
                            status = if (gs.completeLessonsCount == gs.totalLessonsCount &&
                                gs.lessonsUnderTenQuestionsCount == 0 &&
                                gs.totalLessonsCount > 0 &&
                                gs.completeBooksCount == gs.booksCount
                            )
                                ContentVerificationStatus.VERIFIED_TEXTBOOK
                            else ContentVerificationStatus.INCOMPLETE_COVERAGE
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${PersianUtils.toPersianInt(gs.booksCount)} کتاب رسمی • ${PersianUtils.toPersianInt(gs.completeLessonsCount)}/${PersianUtils.toPersianInt(gs.totalLessonsCount)} درس کامل • ${PersianUtils.toPersianInt(gs.verifiedQuestionsCount + gs.authoredQuestionsCount)} تمرین (<۱۰ سؤال: ${PersianUtils.toPersianInt(gs.lessonsUnderTenQuestionsCount)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    AnimatedMasteryBar(
                        label = "تکمیل درس‌ها: ${PersianUtils.toPersianPercent(gs.lessonCompletionPercent)} • صفحات پردازش‌شده: ${PersianUtils.toPersianInt(gs.processedPages)}/${PersianUtils.toPersianInt(gs.totalPages)}",
                        percent = gs.lessonCompletionPercent,
                        accentColor = OceanBlue
                    )
                }
            }

            item {
                Text(
                    text = "فهرست کتاب‌های درسی (${PersianUtils.toPersianInt(sources.size)} عنوان)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(sources) { src ->
                DanayarLayeredCard(onClick = { onSelectSubject(src.subjectId) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(src.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "پایه ${PersianUtils.toPersianInt(src.grade)} • کد ${PersianUtils.toPersianDigits(src.bookCode)} • ${PersianUtils.toPersianInt(src.coveredChapters)}/${PersianUtils.toPersianInt(src.totalChapters)} فصل",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = OceanBlue, modifier = Modifier.size(16.dp))
                            Text(
                                text = PersianUtils.toPersianPercent(src.pageCoveragePercent),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    if (!src.missingSectionsNote.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = src.missingSectionsNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmOrange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverageMetricTile(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    DanayarLayeredCard(modifier = modifier, contentPadding = PaddingValues(12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
