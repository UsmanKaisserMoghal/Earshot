package com.usmankaissermoghal.earshot.core.domain

/**
 * How many fractional digits each known currency has (ISO 4217 minor units).
 *
 * The table is explicit and deliberately small. The JVM's own currency data depends on the JDK
 * build, and a lookup that falls back to 2 for an unknown code would turn a Kuwaiti dinar alert
 * (3 digits) into an amount off by a factor of ten with nothing to say so. An unknown code is
 * therefore absent, and callers must treat absent as a failure. Adding a currency is a one-line
 * change here, made when a real alert needs it.
 */
object CurrencyExponents {
    private val exponents: Map<String, Int> =
        mapOf(
            "PKR" to 2,
            "USD" to 2,
            "EUR" to 2,
            "GBP" to 2,
            "AED" to 2,
            "SAR" to 2,
            "INR" to 2,
            "CAD" to 2,
            "AUD" to 2,
            // Zero fractional digits: any decimal in the text is a misread, not a rounding case.
            "JPY" to 0,
            "KRW" to 0,
            // Three fractional digits: the case a hard-coded 2 gets silently wrong.
            "KWD" to 3,
            "BHD" to 3,
            "OMR" to 3,
        )

    /** The currency codes this table can convert. */
    val knownCodes: Set<String> get() = exponents.keys

    /**
     * The exponent for an exact, upper-case code, or null when the code is not in the table.
     * Null means "refuse", never "assume 2"; normalise case with the parsing layer first.
     */
    fun exponentOf(code: String): Int? = exponents[code]
}
