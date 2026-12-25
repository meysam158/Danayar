package com.example.ui.components

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.core.animation.doOnEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay
import kotlin.random.Random

/** Correct answers in a row during this app session. */
private var streak = 0

/** Sound, haptic, screen shake and falling flowers, shown once per checked answer. */
@Composable
fun AnswerFeedbackEffect(isCorrect: Boolean) {
    val view = LocalView.current
    // Survives scrolling, so the celebration does not replay.
    var played by rememberSaveable(isCorrect) { mutableStateOf(false) }

    LaunchedEffect(isCorrect) {
        if (played) return@LaunchedEffect
        played = true
        streak = if (isCorrect) streak + 1 else 0
        view.performHapticFeedback(
            if (isCorrect) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.LONG_PRESS
        )
        if (isCorrect) celebrate(view, streak)
        // ToneGenerator may be unavailable on some devices; feedback then stays silent.
        val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 60) }.getOrNull()
        try {
            tone?.startTone(if (isCorrect) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK, 250)
            delay(400)
        } finally {
            tone?.release()
        }
    }
}

private fun celebrate(view: View, streak: Int) {
    val d = view.resources.displayMetrics.density
    ObjectAnimator.ofFloat(view, View.TRANSLATION_X, 0f, -10f * d, 10f * d, -7f * d, 7f * d, -3f * d, 0f)
        .setDuration(450)
        .start()

    // Drawn on the view overlay, so it never blocks touches or changes the layout.
    val burst = Celebration(d, streak)
    burst.setBounds(0, 0, view.width, view.height)
    view.overlay.add(burst)
    ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1800
        addUpdateListener {
            burst.progress = it.animatedValue as Float
            burst.invalidateSelf()
            view.invalidate()
        }
        doOnEnd { view.overlay.remove(burst) }
        start()
    }
}

private class Celebration(private val density: Float, private val streak: Int) : Drawable() {
    var progress = 0f

    private val flowers = listOf("🌸", "🌺", "🌼", "⭐", "🎉")
    private val colors = intArrayOf(
        0xFFFFC857.toInt(), 0xFFFF5FA2.toInt(), 0xFF35C8E8.toInt(), 0xFF2BD98A.toInt(), 0xFF8B6CFF.toInt()
    )
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pieces = List(60) { Piece(Random.nextFloat(), Random.nextFloat(), 0.7f + Random.nextFloat() * 0.8f) }

    private class Piece(val x: Float, val delay: Float, val speed: Float)

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        val alpha = (255 * (1f - progress).coerceAtMost(0.4f) / 0.4f).toInt()
        pieces.forEachIndexed { i, p ->
            val y = h * (progress * p.speed * 1.4f - p.delay * 0.4f)
            if (y < 0f) return@forEachIndexed
            if (i % 3 == 0) {
                paint.textSize = 22f * density
                paint.color = 0xFF000000.toInt()
                paint.alpha = alpha
                canvas.drawText(flowers[i % flowers.size], p.x * w, y, paint)
            } else {
                paint.color = colors[i % colors.size]
                paint.alpha = alpha
                canvas.save()
                canvas.rotate(progress * 540f + i * 25f, p.x * w, y)
                canvas.drawRect(p.x * w - 4f * density, y - 7f * density, p.x * w + 4f * density, y + 7f * density, paint)
                canvas.restore()
            }
        }
        if (streak >= 3) {
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 28f * density
            paint.color = colors[0]
            paint.alpha = alpha
            canvas.drawText("🏆 $streak پاسخ درست پشت سر هم!", w / 2f, h * 0.3f, paint)
            paint.textAlign = Paint.Align.LEFT
        }
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
