package com.example.ui.components

import android.media.AudioManager
import android.media.ToneGenerator
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmOrange
import kotlinx.coroutines.delay

/** Sound, haptic and a short confetti burst shown once when an answer is checked. */
@Composable
fun AnswerFeedbackEffect(isCorrect: Boolean) {
    val view = LocalView.current
    val progress = remember { Animatable(0f) }

    LaunchedEffect(isCorrect) {
        view.performHapticFeedback(
            if (isCorrect) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.LONG_PRESS
        )
        // ToneGenerator may be unavailable on some devices; feedback then stays silent.
        val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 60) }.getOrNull()
        try {
            tone?.startTone(if (isCorrect) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK, 250)
            if (isCorrect) progress.animateTo(1f, tween(900, easing = LinearEasing))
            delay(350)
        } finally {
            tone?.release()
        }
    }

    if (isCorrect && progress.value < 1f) {
        val colors = listOf(GoldAccent, AccentCyan, SuccessGreen, WarmOrange)
        Canvas(Modifier.fillMaxWidth().height(48.dp)) {
            val t = progress.value
            repeat(28) { i ->
                val x = size.width * ((i * 37 % 100) / 100f)
                val y = size.height * (t * (0.6f + (i % 5) * 0.15f))
                drawCircle(colors[i % colors.size].copy(alpha = 1f - t), 4.dp.toPx(), Offset(x, y))
            }
        }
    }
}
