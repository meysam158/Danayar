package com.example.ui.components

import com.example.core.MathText

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ContentVerificationStatus
import com.example.core.PersianUtils
import com.example.domain.model.LessonNodeStatus
import com.example.navigation.DanayarRoutes
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IceBlue
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmOrange

enum class DanaMood { HAPPY, THINKING, CELEBRATE }

@Composable
fun DanaMascot(
    mood: DanaMood,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    floating: Boolean = true
) {
    val resId = when (mood) {
        DanaMood.HAPPY -> R.drawable.img_dana_happy
        DanaMood.THINKING -> R.drawable.img_dana_thinking
        DanaMood.CELEBRATE -> R.drawable.img_dana_celebrate
    }
    val transition = rememberInfiniteTransition(label = "dana_float")
    val offsetY by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dana_y"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                if (floating) translationY = offsetY
            }
            .shadow(12.dp, CircleShape, ambientColor = AccentCyan, spotColor = OceanBlue)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(AccentCyan.copy(alpha = 0.35f), RoyalNavy)
                )
            )
            .border(2.dp, SkyBlue.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = "دانا، دستیار هوشمند دانایار",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
        )
    }
}

@Composable
fun DanayarLayeredCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = modifier
        .fillMaxWidth()
        .shadow(
            elevation = 8.dp,
            shape = RoundedCornerShape(22.dp),
            ambientColor = DeepNavy.copy(alpha = 0.14f),
            spotColor = OceanBlue.copy(alpha = 0.18f)
        )
    Card(
        modifier = if (onClick != null) cardModifier.clickable(onClick = onClick) else cardModifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun GlossyPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    enabled: Boolean = true,
    accentGradient: List<Color> = listOf(OceanBlue, OceanBlue)
) {
    val tagMod = if (testTag.isNotBlank()) modifier.testTag(testTag) else modifier
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = tagMod
            .fillMaxWidth()
            .height(58.dp)
            // Solid ledge under the button, Duolingo style.
            .background(if (enabled) RoyalNavy else Color.Transparent, RoundedCornerShape(16.dp))
            .padding(bottom = 5.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(
                    brush = if (enabled) Brush.horizontalGradient(accentGradient)
                    else Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surfaceVariant,
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MathExpressionBox(
    expression: String,
    modifier: Modifier = Modifier,
    label: String? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = DeepNavy,
        border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!label.isNullOrBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = SkyBlue
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = expression,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp
                    ),
                    color = IceBlue,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun PersianProseWithMath(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge
) {
    Text(
        text = PersianUtils.formatMixedPersianMath(MathText.readable(text)),
        modifier = modifier,
        color = color,
        style = style
    )
}

@Composable
fun SourceVerificationChip(
    status: ContentVerificationStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (status) {
        ContentVerificationStatus.VERIFIED_TEXTBOOK -> Triple(
            SuccessGreen.copy(alpha = 0.14f),
            SuccessGreen,
            Icons.Rounded.Verified
        )
        ContentVerificationStatus.AUTHORED_PRACTICE -> Triple(
            OceanBlue.copy(alpha = 0.14f),
            OceanBlue,
            Icons.Rounded.EditNote
        )
        ContentVerificationStatus.PENDING_EXPERT_REVIEW,
        ContentVerificationStatus.INCOMPLETE_COVERAGE -> Triple(
            WarmOrange.copy(alpha = 0.16f),
            WarmOrange,
            Icons.Rounded.WarningAmber
        )
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
            Text(
                text = status.persianLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
fun StatBadgePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    valueText: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = tint.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = tint
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DanayarTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("top_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "بازگشت"
                    )
                }
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}

@Composable
fun OfflineBanner(
    onOpenOfflineHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenOfflineHub),
        color = WarmOrange.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, WarmOrange)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = WarmOrange, modifier = Modifier.size(18.dp))
                Text(
                    text = "حالت آفلاین فعال است — دسترسی به درس‌های ذخیره‌شده",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "مشاهده",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = OceanBlue
            )
        }
    }
}

@Composable
fun DanayarBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    val items = listOf(
        Triple(DanayarRoutes.HOME_DASHBOARD, "خانه", Icons.Rounded.Home),
        Triple(DanayarRoutes.LEARNING_PATH, "مسیر درس", Icons.Rounded.Route),
        Triple(DanayarRoutes.AI_TUTOR, "معلم دانا", Icons.Rounded.AutoAwesome),
        Triple(DanayarRoutes.EXAM_CENTER, "آزمون", Icons.Rounded.Quiz),
        Triple(DanayarRoutes.PROFILE, "پروفایل", Icons.Rounded.Person)
    )
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
    ) {
        items.forEach { (route, label, icon) ->
            val selected = currentRoute == route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(route) },
                modifier = Modifier.testTag("nav_$route"),
                icon = {
                    Icon(imageVector = icon, contentDescription = label)
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = OceanBlue,
                    selectedTextColor = OceanBlue,
                    indicatorColor = IceBlue
                )
            )
        }
    }
}

@Composable
fun LearningPathNodeButton(
    title: String,
    subtitle: String,
    status: LessonNodeStatus,
    offsetFraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bgBrush, borderColor, icon) = when (status) {
        LessonNodeStatus.LOCKED -> Triple(
            Brush.verticalGradient(listOf(Color(0xFF9FB2C9), Color(0xFF7B8FA8))),
            Color(0xFF6B7E96),
            Icons.Rounded.Lock
        )
        LessonNodeStatus.AVAILABLE -> Triple(
            Brush.verticalGradient(listOf(AccentCyan, OceanBlue)),
            SkyBlue,
            Icons.Rounded.PlayArrow
        )
        LessonNodeStatus.IN_PROGRESS -> Triple(
            Brush.verticalGradient(listOf(SkyBlue, OceanBlue)),
            AccentCyan,
            Icons.Rounded.LocalFireDepartment
        )
        LessonNodeStatus.COMPLETED -> Triple(
            Brush.verticalGradient(listOf(SuccessGreen, Color(0xFF248F61))),
            Color(0xFF6CE5B1),
            Icons.Rounded.CheckCircle
        )
        LessonNodeStatus.PERFECT -> Triple(
            Brush.verticalGradient(listOf(GoldAccent, WarmOrange)),
            Color(0xFFFFE59E),
            Icons.Rounded.Star
        )
        LessonNodeStatus.REVIEW_REQUIRED -> Triple(
            Brush.verticalGradient(listOf(WarmOrange, Color(0xFFD97706))),
            Color(0xFFFFD099),
            Icons.Rounded.Refresh
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = offsetFraction * 72f }
                .size(76.dp)
                .shadow(10.dp, CircleShape, spotColor = borderColor)
                .clip(CircleShape)
                .background(bgBrush)
                .border(3.dp, borderColor, CircleShape)
                .clickable(enabled = status != LessonNodeStatus.LOCKED, onClick = onClick)
                .testTag("path_node_${status.name}"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "$title - ${status.titleFa}",
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer { translationX = offsetFraction * 72f }
        )
        Text(
            text = "${status.titleFa} • $subtitle",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer { translationX = offsetFraction * 72f }
        )
    }
}
