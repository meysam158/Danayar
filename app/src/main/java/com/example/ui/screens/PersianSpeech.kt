package com.example.ui.screens

import android.content.Context
import android.speech.tts.TextToSpeech
import android.widget.Toast
import java.util.Locale

/** Reads Persian text aloud. A second tap stops; without a Persian voice it says so instead of misreading. */
fun speakPersian(context: Context, tts: TextToSpeech?, text: String) {
    if (tts == null) return
    if (tts.isSpeaking) {
        tts.stop()
        return
    }
    if (tts.setLanguage(Locale("fa", "IR")) < TextToSpeech.LANG_AVAILABLE) {
        Toast.makeText(
            context,
            "صدای فارسی روی این گوشی نصب نیست. از تنظیمات، «تبدیل متن به گفتار» را بررسی کنید.",
            Toast.LENGTH_LONG
        ).show()
        return
    }
    // Markdown and formula markers would otherwise be read out as noise.
    val clean = text
        .replace(Regex("\\\\[a-zA-Z]+"), " ")
        .replace(Regex("[*#_`$\\\\{}|>~^]"), " ")
        .take(TextToSpeech.getMaxSpeechInputLength())
    tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "persian_tts")
}
