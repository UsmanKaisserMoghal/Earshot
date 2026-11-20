package com.usmankaissermoghal.earshot.core.parsing

import java.text.Normalizer

/**
 * Input normalisation, applied to text before any matching (spec 4.3).
 *
 * Failure prevented: a narrow no-break space before AM/PM made a plain-space pattern match nothing
 * at all, and nothing reported it. After this, rule authors only ever see U+0020.
 *
 * The result is recomputed whenever it is needed and never stored; the caller keeps the original
 * text, which is what the observation records (hard rule 5).
 */
object InputNormaliser {
    // NFKC maps most of these to U+0020 already. They are listed anyway because U+200B (a zero-width
    // space, category Cf) is untouched by NFKC and still defeats a plain-space pattern, and because
    // the spec names them: relying on a Unicode version's decomposition table for the others would
    // be the kind of silent dependency this step exists to remove.
    private val extraSpaceLike: Set<Int> = setOf(0x00A0, 0x202F, 0x2007, 0x200B, 0x0009)

    fun normalise(text: String): String {
        val composed = Normalizer.normalize(text, Normalizer.Form.NFKC)
        val out = StringBuilder(composed.length)
        var index = 0
        while (index < composed.length) {
            val codePoint = composed.codePointAt(index)
            out.appendCodePoint(if (isSpaceLike(codePoint)) SPACE else codePoint)
            index += Character.charCount(codePoint)
        }
        return out.toString()
    }

    // Category Zs, plus the extras. Zl and Zp (U+2028, U+2029) and the control characters CR and LF
    // are not Zs, so line breaks survive: a pattern may rely on them to separate title from body.
    private fun isSpaceLike(codePoint: Int): Boolean =
        Character.getType(codePoint) == Character.SPACE_SEPARATOR.toInt() || codePoint in extraSpaceLike

    private const val SPACE = 0x20
}
