package com.example.core

/** Turns the LaTeX and Markdown marks an AI reply may contain into plain, readable text. */
object MathText {
    private val wrappers = Regex("""\\(?:text|mathrm|mathbf|operatorname)\s*\{([^{}]*)\}""")
    private val fraction = Regex("""\\[dt]?frac\s*\{([^{}]*)\}\s*\{([^{}]*)\}""")
    private val root = Regex("""\\sqrt\s*\{([^{}]*)\}""")
    private val symbols = listOf(
        "\\times" to "×", "\\cdot" to "·", "\\div" to "÷", "\\pm" to "±",
        "\\leq" to "≤", "\\geq" to "≥", "\\neq" to "≠", "\\approx" to "≈",
        "\\rightarrow" to "→", "\\Delta" to "Δ", "\\pi" to "π", "\\alpha" to "α",
        "\\theta" to "θ", "\\circ" to "°", "\\left" to "", "\\right" to "",
        "^{2}" to "²", "^2" to "²", "^{3}" to "³", "^3" to "³", "^°" to "°",
        "\\%" to "%", "$" to "", "**" to ""
    )

    fun readable(source: String): String {
        var text = source
        // Repeat so that nested commands are resolved from the inside out.
        repeat(3) {
            text = wrappers.replace(text) { it.groupValues[1] }
            text = root.replace(text) { "√(${it.groupValues[1]})" }
            text = fraction.replace(text) { m ->
                val (top, bottom) = m.destructured
                fun wrap(part: String) = if (part.trim().contains(' ')) "($part)" else part
                "${wrap(top)} / ${wrap(bottom)}"
            }
        }
        symbols.forEach { (mark, plain) -> text = text.replace(mark, plain) }
        return text.replace(Regex("""(?m)^\s*\*\s+"""), "• ")
            .replace(Regex("""(?m)^\*([^*\n]+)\*$"""), "$1")
    }
}
