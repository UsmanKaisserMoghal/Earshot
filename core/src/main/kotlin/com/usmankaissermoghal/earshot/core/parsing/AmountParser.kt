package com.usmankaissermoghal.earshot.core.parsing

import com.usmankaissermoghal.earshot.core.domain.CurrencyExponents
import com.usmankaissermoghal.earshot.core.domain.Money
import java.math.BigDecimal

/** Why an amount text was refused. There is no "zero" outcome: a failure carries no number. */
enum class AmountFailure {
    /** The currency code is not in [CurrencyExponents]; an exponent of 2 is never assumed. */
    UnknownCurrency,

    /** Nothing but whitespace. */
    Empty,

    /** No digit at all: a sign alone, or only separators. */
    NoDigits,

    /** A character other than an ASCII digit, a comma, a dot or one leading minus. */
    InvalidCharacter,

    MultipleDecimalPoints,

    /** A comma after the decimal point, or a dot with no digit on one side of it. */
    MisplacedSeparator,

    /** More fractional digits than the currency has. Refused, never rounded. */
    ExcessDecimals,

    /** The value does not fit in a `Long` of minor units. */
    Overflow,
}

sealed interface AmountResult {
    data class Ok(val money: Money) : AmountResult

    data class Failed(val reason: AmountFailure) : AmountResult
}

/** Amount text to minor units (spec 4.5 "Amount"). Never throws and never returns a guess. */
object AmountParser {
    // Long.MAX_VALUE has 19 digits. A value with more significant digits than this, once scaled to
    // minor units, cannot fit, and refusing early bounds the work done on hostile input.
    private const val MAX_LONG_DIGITS = 19

    /**
     * Parses [text] as an amount of [currency], an upper-case code already normalised by
     * [CurrencyText].
     *
     * Commas are stripped. What remains must be ASCII digits with at most one dot, optionally
     * preceded by one `-`. Anything else is a failure and is not cleaned up: dropping an
     * unexpected character would turn a typographic minus (U+2212) into a positive amount and a
     * parenthesised "(500)" into 500, which flips the direction of a transaction with no warning.
     * For the same reason a comma after the dot, a bare dot at either end of the number, and a
     * fraction longer than the currency's exponent ("1.000" for PKR may be one thousand written
     * with a dot grouping) are failures.
     */
    fun parse(text: String, currency: String): AmountResult {
        val exponent = CurrencyExponents.exponentOf(currency) ?: return failed(AmountFailure.UnknownCurrency)
        val cleaned = InputNormaliser.normalise(text).trim()
        if (cleaned.isEmpty()) return failed(AmountFailure.Empty)

        val negative = cleaned.startsWith('-')
        val body = if (negative) cleaned.substring(1) else cleaned
        if (body.isEmpty()) return failed(AmountFailure.NoDigits)
        if (body.any { !it.isAsciiDigit() && it != ',' && it != '.' }) return failed(AmountFailure.InvalidCharacter)
        if (body.count { it == '.' } > 1) return failed(AmountFailure.MultipleDecimalPoints)

        val dot = body.indexOf('.')
        val integerPart = if (dot < 0) body else body.substring(0, dot)
        val fraction = if (dot < 0) "" else body.substring(dot + 1)
        if (',' in fraction) return failed(AmountFailure.MisplacedSeparator)

        val integerDigits = integerPart.replace(",", "")
        if (integerDigits.isEmpty() && fraction.isEmpty()) return failed(AmountFailure.NoDigits)
        if (integerDigits.isEmpty() || (dot >= 0 && fraction.isEmpty())) return failed(AmountFailure.MisplacedSeparator)
        if (fraction.length > exponent) return failed(AmountFailure.ExcessDecimals)
        if (integerDigits.trimStart('0').length + exponent > MAX_LONG_DIGITS) return failed(AmountFailure.Overflow)

        val literal = if (fraction.isEmpty()) integerDigits else "$integerDigits.$fraction"
        // Fraction digits never exceed the exponent here, so the shift lands on a whole number.
        val minor = BigDecimal(literal).movePointRight(exponent).toBigIntegerExact()
        val signed = if (negative) minor.negate() else minor
        // bitLength excludes the sign bit, so 63 is exactly the range of a Long, MIN_VALUE included.
        if (signed.bitLength() > 63) return failed(AmountFailure.Overflow)
        return AmountResult.Ok(Money(signed.toLong(), currency))
    }

    private fun failed(reason: AmountFailure) = AmountResult.Failed(reason)
}
