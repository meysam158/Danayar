package com.example.core

import java.util.Calendar
import java.util.TimeZone

object PersianUtils {

    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    private val arabicIndicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    private val jalaliMonths = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> sb.append(persianDigits[ch - '0'])
                in '٠'..'٩' -> sb.append(persianDigits[ch - '٠'])
                '.' -> sb.append('٫')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toPersianInt(value: Int): String = toPersianDigits(value.toString())

    fun toPersianLong(value: Long): String = toPersianDigits(value.toString())

    fun toPersianPercent(percent: Int): String = "${toPersianInt(percent)}٪"

    fun toLatinDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch - '۰')).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch - '٠')).toChar())
                '٫', ',' -> sb.append('.')
                '−', '–' -> sb.append('-')
                '×' -> sb.append('*')
                '÷' -> sb.append('/')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Normalizes Arabic characters (ي / ك) to standard Persian (ی / ک) and cleans extra whitespace.
     */
    fun normalizePersianText(input: String): String {
        return input
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace("  ", " ")
            .trim()
    }

    /**
     * Wraps a mathematical or chemical expression with Unicode Bidirectional Isolate marks
     * (LRI U+2066 ... PDI U+2069) so RTL Persian sentences never reverse fractions, negative signs,
     * exponents, inequalities, or chemical formulas.
     */
    fun isolateMathLtr(expression: String): String {
        return "\u2066$expression\u2069"
    }

    /**
     * Formats mixed Persian prose containing `[[math:...]]` tokens into safe Bidi-isolated text.
     */
    fun formatMixedPersianMath(text: String): String {
        val regex = Regex("\\[\\[math:(.*?)\\]\\]")
        return regex.replace(text) { match ->
            isolateMathLtr(match.groupValues[1])
        }
    }

    /**
     * Converts Gregorian date to Jalali (Shamsi) formatted Persian string.
     */
    fun formatJalaliDate(epochMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Tehran"))
        cal.timeInMillis = epochMillis
        val gy = cal.get(Calendar.YEAR)
        val gm = cal.get(Calendar.MONTH) + 1
        val gd = cal.get(Calendar.DAY_OF_MONTH)
        val (jy, jm, jd) = gregorianToJalali(gy, gm, gd)
        val monthName = jalaliMonths.getOrElse(jm - 1) { "" }
        return "${toPersianInt(jd)} $monthName ${toPersianInt(jy)}"
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + days / 31
            jd = 1 + (days % 31)
        } else {
            jm = 7 + (days - 186) / 30
            jd = 1 + ((days - 186) % 30)
        }
        return Triple(jy, jm, jd)
    }

    fun formatDurationMinutesSeconds(totalSeconds: Int): String {
        val mins = totalSeconds / 60
        val secs = totalSeconds % 60
        val mm = mins.toString().padStart(2, '0')
        val ss = secs.toString().padStart(2, '0')
        return isolateMathLtr("${toPersianDigits(mm)}:${toPersianDigits(ss)}")
    }
}

data class MathValidationResult(
    val isValid: Boolean,
    val normalizedExpression: String,
    val evaluatedValue: Double? = null,
    val errorReason: String? = null
)

/**
 * Deterministic validator and evaluator for textbook mathematical expressions,
 * fractions, exponents, roots, negative numbers, percentages, and linear equations.
 */
object MathExpressionValidator {

    fun validateSyntax(rawExpression: String): MathValidationResult {
        val expr = PersianUtils.toLatinDigits(rawExpression).replace(" ", "")
        if (expr.isBlank()) {
            return MathValidationResult(false, "", errorReason = "عبارت ریاضی خالی است.")
        }

        // Verify balanced parentheses
        var depth = 0
        for (ch in expr) {
            if (ch == '(') depth++
            if (ch == ')') depth--
            if (depth < 0) {
                return MathValidationResult(false, expr, errorReason = "پرانتز بسته بدون پرانتز باز است.")
            }
        }
        if (depth != 0) {
            return MathValidationResult(false, expr, errorReason = "تعداد پرانتزهای باز و بسته برابر نیست.")
        }

        // Check if equation/inequality
        if (expr.contains("=")) {
            val parts = expr.split("=")
            if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) {
                return MathValidationResult(false, expr, errorReason = "ساختار معادله نامعتبر است.")
            }
            return MathValidationResult(true, expr)
        }

        // Check numeric / arithmetic evaluation if no variables
        if (!expr.any { it.isLetter() && it != 's' && it != 'q' && it != 'r' && it != 't' }) {
            return try {
                val value = evaluateNumeric(expr)
                MathValidationResult(true, expr, evaluatedValue = value)
            } catch (e: Exception) {
                MathValidationResult(false, expr, errorReason = e.message ?: "خطا در محاسبه عبارت ریاضی")
            }
        }

        return MathValidationResult(true, expr)
    }

    /**
     * Checks if student answer matches expected mathematical answer numerically or canonically.
     * Supports fractions (e.g. "3/4" == "0.75"), negative values ("-5"), percentages ("25%"),
     * roots ("sqrt(16)" == "4"), and normalized algebraic expressions.
     */
    fun isAnswerEquivalent(studentInput: String, expectedAnswer: String): Boolean {
        val normStudent = normalizeMathString(studentInput)
        val normExpected = normalizeMathString(expectedAnswer)
        if (normStudent.isEmpty() || normExpected.isEmpty()) return false
        if (normStudent == normExpected) return true

        val studentVal = runCatching { evaluateNumeric(normStudent) }.getOrNull()
        val expectedVal = runCatching { evaluateNumeric(normExpected) }.getOrNull()
        if (studentVal != null && expectedVal != null) {
            return kotlin.math.abs(studentVal - expectedVal) < 1e-6
        }
        return false
    }

    fun normalizeMathString(input: String): String {
        var s = PersianUtils.toLatinDigits(input).trim().replace(" ", "")
        s = s.replace("٪", "%")
        // Accept "x=5" (or "5=x") as the answer "5".
        s = s.replace(Regex("^[a-zA-Z]=(?=.)"), "").replace(Regex("(?<=.)=[a-zA-Z]$"), "")
        if (s.endsWith("%")) {
            val num = s.dropLast(1).toDoubleOrNull()
            if (num != null) return (num / 100.0).toString()
        }
        return s.lowercase()
    }

    fun evaluateNumeric(raw: String): Double {
        val expr = normalizeMathString(raw)
        val parser = object {
            var pos = -1
            var ch = 0

            fun nextChar() {
                pos++
                ch = if (pos < expr.length) expr[pos].code else -1
            }

            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) {
                    nextChar()
                    return true
                }
                return false
            }

            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < expr.length) throw IllegalArgumentException("کاراکتر غیرمجاز: ${ch.toChar()}")
                return x
            }

            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    when {
                        eat('+'.code) -> x += parseTerm()
                        eat('-'.code) -> x -= parseTerm()
                        else -> return x
                    }
                }
            }

            fun parseTerm(): Double {
                var x = parsePower()
                while (true) {
                    when {
                        eat('*'.code) -> x *= parsePower()
                        eat('/'.code) -> {
                            val divisor = parsePower()
                            if (kotlin.math.abs(divisor) < 1e-12) {
                                throw IllegalArgumentException("تقسیم بر صفر مجاز نیست")
                            }
                            x /= divisor
                        }
                        else -> return x
                    }
                }
            }

            fun parsePower(): Double {
                var x = parseFactor()
                if (eat('^'.code)) {
                    x = Math.pow(x, parsePower())
                }
                return x
            }

            fun parseFactor(): Double {
                if (eat('+'.code)) return parseFactor()
                if (eat('-'.code)) return -parseFactor()
                var x: Double
                val startPos = pos
                if (eat('('.code)) {
                    x = parseExpression()
                    if (!eat(')'.code)) throw IllegalArgumentException("پرانتز بسته نشده است")
                } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                    while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                    x = expr.substring(startPos, pos).toDouble()
                } else if (ch in 'a'.code..'z'.code) {
                    while (ch in 'a'.code..'z'.code) nextChar()
                    val func = expr.substring(startPos, pos)
                    x = parseFactor()
                    x = when (func) {
                        "sqrt", "√" -> {
                            if (x < 0) throw IllegalArgumentException("ریشه دوم عدد منفی حقیقی نیست")
                            kotlin.math.sqrt(x)
                        }
                        "abs" -> kotlin.math.abs(x)
                        else -> throw IllegalArgumentException("تابع ناشناخته: $func")
                    }
                } else if (ch == '√'.code) {
                    nextChar()
                    x = parseFactor()
                    if (x < 0) throw IllegalArgumentException("ریشه دوم عدد منفی حقیقی نیست")
                    x = kotlin.math.sqrt(x)
                } else {
                    throw IllegalArgumentException("عبارت نامعتبر")
                }
                return x
            }
        }
        return parser.parse()
    }
}
