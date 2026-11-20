package com.usmankaissermoghal.earshot.core.parsing

import com.usmankaissermoghal.earshot.core.domain.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountParserTest {
    private fun minor(text: String, currency: String = "PKR"): Long {
        val result = AmountParser.parse(text, currency)
        assertTrue("expected an amount for '$text' in $currency but got $result", result is AmountResult.Ok)
        return (result as AmountResult.Ok).money.amountMinor
    }

    private fun refused(text: String, reason: AmountFailure, currency: String = "PKR") {
        assertEquals("'$text' in $currency", AmountResult.Failed(reason), AmountParser.parse(text, currency))
    }

    // --- the conversion itself -------------------------------------------------------------------

    @Test
    fun `1,234_50 in PKR is 123450 minor units - commas are grouping and the point is the decimal`() {
        assertEquals(AmountResult.Ok(Money(123_450, "PKR")), AmountParser.parse("1,234.50", "PKR"))
    }

    @Test
    fun `fewer fraction digits than the exponent are padded - 1234_5 rupees is 123450 paisa and not 12345`() {
        assertEquals(123_450L, minor("1234.5"))
        assertEquals(123_400L, minor("1234"))
        assertEquals(5L, minor("0.05"))
        assertEquals(50L, minor("0.5"))
        assertEquals(750L, minor("007.50"))
    }

    @Test
    fun `Indian and Western grouping both read the same - commas are stripped wherever they sit before the point`() {
        assertEquals(12_345_600L, minor("1,23,456.00"))
        assertEquals(12_345_600L, minor("123,456.00"))
        assertEquals(12_345_600L, minor("123456.00"))
    }

    @Test
    fun `amounts that binary floating point gets wrong convert exactly - 1_15 would truncate to 114 paisa`() {
        // Each of these times 100 lands just below a whole number in binary floating point, so a
        // conversion through it and a cast truncates to one paisa too few.
        assertEquals(115L, minor("1.15"))
        assertEquals(435L, minor("4.35"))
        assertEquals(1_999L, minor("19.99"))
        assertEquals(29L, minor("0.29"))
    }

    @Test
    fun `a value past 2 to the power 53 keeps its last digit - binary floating point would turn 9007199254740993 into 9007199254740992`() {
        // 2^53 + 1 is the first whole number a 64-bit float cannot hold; a Long can.
        assertEquals(9_007_199_254_740_993L, minor("9,007,199,254,740,993", "JPY"))
        assertEquals(900_719_925_474_099_301L, minor("9,007,199,254,740,993.01"))
    }

    @Test
    fun `zero is reported as the literal zero it is - whether a zero amount is usable is the rule engine's decision`() {
        assertEquals(0L, minor("0.00"))
        assertEquals(0L, minor("0"))
        assertEquals(0L, minor("-0.00"))
    }

    // --- exponents beyond 2 ----------------------------------------------------------------------

    @Test
    fun `excess decimals are refused and not rounded - rounding would invent a paisa the bank never wrote`() {
        refused("1234.567", AmountFailure.ExcessDecimals)
        refused("1234.505", AmountFailure.ExcessDecimals)
        refused("0.001", AmountFailure.ExcessDecimals)
        refused("-1234.567", AmountFailure.ExcessDecimals)
    }

    @Test
    fun `a fraction longer than the exponent is refused even when the extra digits are zeros - 1_000 may be one thousand`() {
        // In a dot-grouping locale "1.000" is one thousand. Reading it as 1.00 would be 1000 times too small.
        refused("1.000", AmountFailure.ExcessDecimals)
        refused("1234.500", AmountFailure.ExcessDecimals)
    }

    @Test
    fun `a 0-exponent currency refuses any decimals - yen have no fraction so a point means the text was misread`() {
        refused("1500.5", AmountFailure.ExcessDecimals, "JPY")
        refused("1500.0", AmountFailure.ExcessDecimals, "JPY")
        refused("1500.00", AmountFailure.ExcessDecimals, "JPY")
        assertEquals(1_500L, minor("1,500", "JPY"))
        assertEquals(1_500L, minor("1500", "JPY"))
        assertEquals(-1_500L, minor("-1,500", "JPY"))
    }

    @Test
    fun `a 3-exponent currency converts by 1000 and refuses a fourth digit - a hard-coded 2 would be off by ten`() {
        assertEquals(1_500L, minor("1.500", "KWD"))
        assertEquals(1_500L, minor("1.5", "KWD"))
        assertEquals(1_234_567L, minor("1,234.567", "KWD"))
        refused("1.5005", AmountFailure.ExcessDecimals, "KWD")
        // The same text is fine for KWD and refused for PKR: the currency decides, not the text.
        refused("1.500", AmountFailure.ExcessDecimals, "PKR")
    }

    @Test
    fun `an unknown currency is a failure and never an assumed exponent of 2`() {
        refused("100.50", AmountFailure.UnknownCurrency, "XYZ")
        refused("100", AmountFailure.UnknownCurrency, "")
        refused("100.50", AmountFailure.UnknownCurrency, "pkr")
    }

    // --- signs -----------------------------------------------------------------------------------

    @Test
    fun `a leading minus makes the amount negative - dropping it would flip an expense into income`() {
        assertEquals(AmountResult.Ok(Money(-123_450, "PKR")), AmountParser.parse("-1,234.50", "PKR"))
        assertEquals(-1L, minor("-0.01"))
        assertEquals(-500L, minor("-5"))
        assertEquals(-5L, minor("-5", "JPY"))
    }

    @Test
    fun `a sign alone is a failure - it must not parse as zero`() {
        refused("-", AmountFailure.NoDigits)
        refused("-,", AmountFailure.NoDigits)
    }

    @Test
    fun `a minus anywhere but the front, a plus, a typographic minus and a bracket are failures - each would be read as the wrong sign`() {
        refused("--5", AmountFailure.InvalidCharacter)
        refused("5-", AmountFailure.InvalidCharacter)
        refused("1,2-34", AmountFailure.InvalidCharacter)
        refused("+5", AmountFailure.InvalidCharacter)
        refused("- 5", AmountFailure.InvalidCharacter)
        // U+2212 is the minus sign a word processor or a bank template can emit. Stripping it as
        // "not a digit" would return +500, the opposite direction.
        refused("\u2212500", AmountFailure.InvalidCharacter)
        refused("(500)", AmountFailure.InvalidCharacter)
    }

    // --- shapes that are not a number ------------------------------------------------------------

    @Test
    fun `empty and blank text is a failure - an absent amount must not become zero`() {
        refused("", AmountFailure.Empty)
        refused("   ", AmountFailure.Empty)
        refused("\u00A0", AmountFailure.Empty)
        refused("\t\n", AmountFailure.Empty)
    }

    @Test
    fun `text with no digit is a failure - separators alone are not an amount`() {
        refused(",", AmountFailure.NoDigits)
        refused(",,,", AmountFailure.NoDigits)
        refused(".", AmountFailure.NoDigits)
    }

    @Test
    fun `more than one decimal point is a failure - 1_234_50 could be 1234_50 or 123450 and the engine must not choose`() {
        refused("1.234.50", AmountFailure.MultipleDecimalPoints)
        refused("1..5", AmountFailure.MultipleDecimalPoints)
    }

    @Test
    fun `a misplaced separator is a failure - a comma after the point and a bare point are signs of another locale or a captured full stop`() {
        refused("12.3,4", AmountFailure.MisplacedSeparator)
        refused("1,234.5,0", AmountFailure.MisplacedSeparator)
        refused(".5", AmountFailure.MisplacedSeparator)
        refused("500.", AmountFailure.MisplacedSeparator)
    }

    @Test
    fun `characters other than digits, commas and a point are a failure and are not stripped - 12abc34 must not become 1234`() {
        refused("12abc34", AmountFailure.InvalidCharacter)
        refused("Rs.500", AmountFailure.InvalidCharacter)
        refused("500 PKR", AmountFailure.InvalidCharacter)
        refused("1 234.50", AmountFailure.InvalidCharacter)
        refused("1e5", AmountFailure.InvalidCharacter)
        refused("0x10", AmountFailure.InvalidCharacter)
        refused("NaN", AmountFailure.InvalidCharacter)
        refused("1_000", AmountFailure.InvalidCharacter)
    }

    @Test
    fun `non-ASCII digits are refused - BigDecimal would accept Arabic-Indic digits that the ASCII-only dialect never matches`() {
        refused("\u0663\u0664\u0665", AmountFailure.InvalidCharacter)
        refused("\u0967\u0968", AmountFailure.InvalidCharacter)
    }

    @Test
    fun `fullwidth digits arrive as ASCII through NFKC - the same step the engine applies to whole messages`() {
        assertEquals(12_300L, minor("\uFF11\uFF12\uFF13"))
    }

    @Test
    fun `edge whitespace of any Unicode kind is ignored - a captured group may carry a no-break space at its edge`() {
        assertEquals(123_450L, minor("\u00A01,234.50\u202F"))
        assertEquals(123_450L, minor("  1,234.50  "))
    }

    // --- range -----------------------------------------------------------------------------------

    @Test
    fun `the Long boundary is exact and one past it is refused - a wrap would turn a huge amount into a small or negative one`() {
        assertEquals(Long.MAX_VALUE, minor("92233720368547758.07"))
        refused("92233720368547758.08", AmountFailure.Overflow)
        assertEquals(Long.MIN_VALUE, minor("-92233720368547758.08"))
        refused("-92233720368547758.09", AmountFailure.Overflow)
        assertEquals(Long.MAX_VALUE, minor("9223372036854775807", "JPY"))
        refused("9223372036854775808", AmountFailure.Overflow, "JPY")
        refused("99999999999999999999999999.99", AmountFailure.Overflow)
        refused("9".repeat(5_000), AmountFailure.Overflow)
    }

    @Test
    fun `leading zeros do not count towards overflow - a padded small number is still small`() {
        assertEquals(150L, minor("0".repeat(5_000) + "1.50"))
    }

    // --- never an exception ----------------------------------------------------------------------

    @Test
    fun `hostile input returns a failure and never throws - an exception escaping would crash the capture path`() {
        val hostile =
            listOf(
                "\u0000", "\uD83D\uDCB0", "\uD800", "a\uDC00", "\uFFFF", "-\u0000", "--", "...", ",.,", "1,,,2.3",
                "-".repeat(1_000), ".".repeat(1_000), "9".repeat(100_000), "1" + ",".repeat(100_000) + "2",
            )
        for (text in hostile) {
            for (currency in listOf("PKR", "JPY", "KWD", "XYZ", "")) {
                val result = AmountParser.parse(text, currency)
                assertTrue("'${text.take(20)}' in $currency", result is AmountResult.Ok || result is AmountResult.Failed)
            }
        }
    }
}
