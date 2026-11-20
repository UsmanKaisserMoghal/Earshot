package com.usmankaissermoghal.earshot.core.parsing

import com.usmankaissermoghal.earshot.core.domain.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime

class InputNormaliserTest {
    @Test
    fun `U+202F before AM-PM becomes a plain space - a plain-space pattern used to match nothing at all`() {
        val raw = "Spent at 10:45\u202FPM today"
        // The pattern is what a rule author writes: an ordinary space between the time and PM.
        val pattern = Regex("""(\d{1,2}:\d{2}) (AM|PM)""")
        assertNull("the trap: the unnormalised text must not match, or this test proves nothing", pattern.find(raw))

        val match = pattern.find(InputNormaliser.normalise(raw))
        assertNotNull("after normalisation the plain-space pattern must match", match)
        assertEquals("10:45", match!!.groupValues[1])
        // End to end with the parser: the captured time is a time, not a failure.
        assertEquals(TimeResult.Ok(LocalTime.of(22, 45)), DateTimeParser.parseTime("${match.groupValues[1]} ${match.groupValues[2]}"))
    }

    @Test
    fun `U+00A0 inside an amount phrase becomes a plain space - the amount used to be invisible to a plain-space pattern`() {
        val raw = "Paid Rs.\u00A01,234.50 at Shop A"
        val pattern = Regex("""Rs\. ([\d,]+\.\d{2})""")
        assertNull("the trap: the unnormalised phrase must not match", pattern.find(raw))

        val normalised = InputNormaliser.normalise(raw)
        assertEquals("Paid Rs. 1,234.50 at Shop A", normalised)
        val amountText = pattern.find(normalised)!!.groupValues[1]
        assertEquals(AmountResult.Ok(Money(123_450, "PKR")), AmountParser.parse(amountText, "PKR"))
    }

    @Test
    fun `U+2007 and U+200B and tab become a plain space - each defeated a plain-space pattern in its own way`() {
        // U+200B is category Cf, so only the explicit list catches it; NFKC and Zs both miss it.
        assertEquals("Rs. 500", InputNormaliser.normalise("Rs.\u2007500"))
        assertEquals("Rs. 500", InputNormaliser.normalise("Rs.\u200B500"))
        assertEquals("Rs. 500", InputNormaliser.normalise("Rs.\t500"))
    }

    @Test
    fun `every code point in category Zs becomes a plain space - a space separator outside the named list must not slip through`() {
        // The seventeen Zs code points of the Unicode standard, written out and not read from the JVM.
        val separators = listOf(0x0020, 0x00A0, 0x1680) + (0x2000..0x200A) + listOf(0x202F, 0x205F, 0x3000)
        for (codePoint in separators) {
            val raw = "a" + String(Character.toChars(codePoint)) + "b"
            assertEquals("U+%04X must become U+0020".format(codePoint), "a b", InputNormaliser.normalise(raw))
        }
    }

    @Test
    fun `a space is replaced and never deleted - deleting would glue two words or two fields together`() {
        val raw = "Rs.\u00A0500\u202Fat\u200BShop\u00A0A"
        val normalised = InputNormaliser.normalise(raw)
        assertEquals("Rs. 500 at Shop A", normalised)
        assertEquals("replacement keeps the length", raw.length, normalised.length)
    }

    @Test
    fun `line breaks are kept - a pattern may rely on them to separate title from body`() {
        assertEquals("title\nbody", InputNormaliser.normalise("title\nbody"))
        assertEquals("title\r\nbody", InputNormaliser.normalise("title\r\nbody"))
        assertEquals("title\u2028body", InputNormaliser.normalise("title\u2028body"))
    }

    @Test
    fun `NFKC is applied - fullwidth digits and ligatures would otherwise be invisible to an ASCII digit class`() {
        assertEquals("Rs. 123", InputNormaliser.normalise("Rs.\u3000\uFF11\uFF12\uFF13"))
        assertEquals("file", InputNormaliser.normalise("\uFB01le"))
    }

    @Test
    fun `text with nothing to change comes back equal - the step must not corrupt ordinary alerts`() {
        val plain = "Paid Rs. 500.00 at Shop A on 05-Nov-2025.\nBalance: Rs. 9,000.00"
        assertEquals(plain, InputNormaliser.normalise(plain))
        assertEquals("", InputNormaliser.normalise(""))
    }

    @Test
    fun `normalising twice gives the same text as once - the engine recomputes it and must not drift`() {
        val raw = "Rs.\u00A0\uFF11,234.50\u202FPM\u200B\t\n\u2028x"
        val once = InputNormaliser.normalise(raw)
        assertEquals(once, InputNormaliser.normalise(once))
    }

    @Test
    fun `odd input does not throw - a lone surrogate or a control character must not crash capture`() {
        for (odd in listOf("\uD800", "a\uDC00b", "\u0000", "\uD83D\uDCB0 Rs. 5", "\uFFFF")) {
            InputNormaliser.normalise(odd)
        }
    }
}
