package com.example.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Color family chosen by the student at sign-up. */
enum class Style(
    val accent: Color, val accentDark: Color, val royal: Color, val deep: Color, val ice: Color,
    val soft: Color, val variant: Color, val outline: Color, val surface: Color, val surfaceVariant: Color
) {
    SUNNY(Color(0xFFC2540A), Color(0xFFFFC27A), Color(0xFF8A3A0A), Color(0xFF2E170A), Color(0xFFFFEBD6),
        Color(0xFFFFF9F0), Color(0xFFFFF0DE), Color(0xFFF0CFA8), Color(0xFF47250F), Color(0xFF5E3215)),
    GIRL(Color(0xFFD6336C), Color(0xFFFF9EC0), Color(0xFF9C1F4F), Color(0xFF34101F), Color(0xFFFFE3EC),
        Color(0xFFFFF7F9), Color(0xFFFFEDF3), Color(0xFFF5BFD2), Color(0xFF52182F), Color(0xFF6B2340)),
    BOY(Color(0xFF2F7D4F), Color(0xFF9BE5B0), Color(0xFF1F5C3A), Color(0xFF10261A), Color(0xFFE3F4E1),
        Color(0xFFF7FBF2), Color(0xFFECF6E8), Color(0xFFBFDDBA), Color(0xFF1B3D29), Color(0xFF265238))
}

object AppStyle {
    var current by mutableStateOf(Style.SUNNY)
        private set

    fun load(context: Context) {
        val saved = context.getSharedPreferences("app_style", Context.MODE_PRIVATE).getString("style", null)
        current = Style.entries.firstOrNull { it.name == saved } ?: Style.SUNNY
    }

    fun select(context: Context, style: Style) {
        current = style
        context.getSharedPreferences("app_style", Context.MODE_PRIVATE).edit().putString("style", style.name).apply()
    }
}
