package com.example.data.remote

import com.google.firebase.ai.type.UnknownException
import android.graphics.Bitmap
import android.util.Log
import com.example.core.OfficialSourcesPolicy
import com.example.data.local.GroundedPassage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "DanayarAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AiStreamChunk(
    val accumulatedText: String,
    val isComplete: Boolean,
    val isSourceGrounded: Boolean,
    val sourceCitationSummary: String
)

class DanayarAiRepository {

    private val systemPrompt: Content by lazy {
        content {
            text(
                """
                شما «دانا»، معلم هوشمند پلتفرم آموزشی «دانایار» برای دانش‌آموزان ایرانی پایه‌های هفتم تا دوازدهم هستید.
                قوانین قطعی و غیرقابل نقض شما:
                ۱. همیشه با زبان فارسی استاندارد، محترمانه، با نیم‌فاصله صحیح و مناسب نوجوانان پاسخ دهید.
                ۲. هرگز مستقیماً فقط پاسخ نهایی را ندهید؛ مفهوم را گام‌به‌گام آموزش دهید تا دانش‌آموز یاد بگیرد.
                ۳. اگر «منابع بازیابی‌شده» به پرسش مربوط است، به آن استناد کنید.
                ۴. اگر منابع به پرسش مربوط نیست، حتی اگر پرسش از درس دیگری است، با دانش عمومی خود کامل و دقیق پاسخ دهید و پاسخ را دقیقاً با عبارت «توضیح هوش مصنوعی (متن کتاب نیست):» شروع کنید.
                ۵. هرگز شماره صفحه، فرمول یا نام فصل کتاب درسی را حدس نزنید یا جعل نکنید.
                ۶. بین «محتوای مستقیم کتاب درسی» و «توضیح ساده‌شده آموزشی» تمایز روشن بگذارید.
                ۷. فرمول‌ها را با متن ساده و نمادهای معمولی مانند × ÷ √ بنویسید؛ از LaTeX، علامت دلار و Markdown استفاده نکنید.
                """.trimIndent()
            )
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        // Fastest model first; the stronger one is the fallback.
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val fallbackModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW or higher (never MINIMAL)
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e) && e !is UnknownException) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun streamGroundedExplanation(
        question: String,
        grade: Int,
        passages: List<GroundedPassage>,
        history: List<Content> = emptyList(),
        requestSimilarPractice: Boolean = false
    ): Flow<AiStreamChunk> = flow {
        val isGrounded = passages.isNotEmpty()
        val citationSummary = if (isGrounded) {
            passages.joinToString(" | ") { "${it.bookTitle} (${it.editionYear})، صفحه ${it.pageNumber}" }
        } else {
            "منبع مستقیم کتاب درسی برای این موضوع در پایگاه فعلی یافت نشد"
        }

        val promptText = buildString {
            appendLine("پایه تحصیلی دانش‌آموز: پایه $grade")
            if (isGrounded) {
                appendLine("=== منابع بازیابی‌شده و تأییدشده کتاب درسی (RAG) ===")
                passages.forEachIndexed { idx, p ->
                    appendLine("[منبع ${idx + 1}] ${p.bookTitle} (${p.editionYear}) - ${p.chapterTitle} / ${p.lessonTitle} - صفحه ${p.pageNumber} (${p.officialUrl})")
                    appendLine(p.excerpt)
                    appendLine()
                }
            } else {
                appendLine("=== وضعیت منابع ===")
                appendLine("هیچ گذاره منطبق و تأییدشده‌ای در پایگاه کتاب درسی برای این پرسش پیدا نشد.")
                appendLine("پاسخ کامل بده و آن را با «توضیح هوش مصنوعی (متن کتاب نیست):» شروع کن.")
            }
            appendLine("=== پرسش دانش‌آموز ===")
            appendLine(question)
            if (requestSimilarPractice) {
                appendLine("در پایان، یک تمرین مشابه ارائه بده و حتماً برچسب «${OfficialSourcesPolicy.AUTHORED_EXERCISE_LABEL}» را بالای آن بنویس.")
            }
        }

        val finalText = runWithFallback { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(promptText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(
                        AiStreamChunk(
                            accumulatedText = buffer.toString(),
                            isComplete = false,
                            isSourceGrounded = isGrounded,
                            sourceCitationSummary = citationSummary
                        )
                    )
                }
            }
            buffer.toString()
        }

        if (finalText.isBlank()) {
            throw IllegalStateException("مدل هوش مصنوعی پاسخی برنگرداند. لطفاً دوباره تلاش کنید.")
        }

        // Never show textbook pages as the source of a general-knowledge answer.
        val fromBook = isGrounded && !finalText.trimStart().startsWith("توضیح هوش مصنوعی")

        emit(
            AiStreamChunk(
                accumulatedText = finalText,
                isComplete = true,
                isSourceGrounded = fromBook,
                sourceCitationSummary = if (fromBook) citationSummary else "توضیح هوش مصنوعی؛ با کتاب تطبیق دهید"
            )
        )
    }

    suspend fun analyzeQuestionPhoto(
        bitmap: Bitmap,
        grade: Int,
        subjectTitle: String,
        studentNote: String
    ): AiStreamChunk {
        val prompt = content {
            image(bitmap)
            text(
                """
                این تصویر مربوط به یک سؤال درسی پایه $grade (درس: $subjectTitle) است.
                توضیح دانش‌آموز: ${studentNote.ifBlank { "لطفاً صورت سؤال را بخوان و گام‌به‌گام توضیح بده." }}
                ۱. ابتدا متن یا فرمول سؤال را از تصویر استخراج کن (OCR).
                ۲. اگر بخشی از تصویر ناخوانا است، صادقانه بگو.
                ۳. مفهوم مرتبط را گام‌به‌گام آموزش بده و اشتباهات رایج را گوشزد کن.
                ۴. اگر برای تطبیق دقیق به صفحه کتاب درسی دسترسی نداری، ذکر کن که «این پاسخ بر پایه تحلیل تصویر تولید شده و نیازمند تطبیق با کتاب درسی است».
                """.trimIndent()
            )
        }
        val responseText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }
        if (responseText.isBlank()) {
            throw IllegalStateException("تحلیل تصویر نتیجه‌ای برنگرداند. لطفاً تصویر واضح‌تری ارسال کنید.")
        }
        return AiStreamChunk(
            accumulatedText = responseText,
            isComplete = true,
            isSourceGrounded = false,
            sourceCitationSummary = "تحلیل تصویری هوش مصنوعی (نیازمند تطبیق با کتاب درسی)"
        )
    }
}
