package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val DanayarLightColorScheme = lightColorScheme(
    primary = OceanBlue,
    onPrimary = Color.White,
    primaryContainer = IceBlue,
    onPrimaryContainer = DeepNavy,
    secondary = AccentCyan,
    onSecondary = DeepNavy,
    secondaryContainer = SurfaceVariantLight,
    onSecondaryContainer = RoyalNavy,
    tertiary = WarmOrange,
    onTertiary = DeepNavy,
    tertiaryContainer = Color(0xFFFFF0DB),
    onTertiaryContainer = Color(0xFF4A2800),
    background = SoftWhite,
    onBackground = PrimaryText,
    surface = SurfaceCardLight,
    onSurface = PrimaryText,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = SecondaryTextLight,
    outline = OutlineLight,
    error = ErrorRedLight,
    onError = Color.White
)

private val DanayarDarkColorScheme = darkColorScheme(
    primary = SkyBlue,
    onPrimary = DeepNavy,
    primaryContainer = RoyalNavy,
    onPrimaryContainer = IceBlue,
    secondary = AccentCyan,
    onSecondary = DeepNavy,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = IceBlue,
    tertiary = WarmOrange,
    onTertiary = DeepNavy,
    tertiaryContainer = Color(0xFF4A3010),
    onTertiaryContainer = Color(0xFFFFE5C2),
    background = DeepNavy,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkOutline,
    error = ErrorRedDark,
    onError = DeepNavy
)

val DanayarShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun DanayarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DanayarDarkColorScheme else DanayarLightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DanayarTypography,
            shapes = DanayarShapes,
            content = content
        )
    }
}
