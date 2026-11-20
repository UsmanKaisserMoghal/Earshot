package com.usmankaissermoghal.earshot.core.domain

/**
 * An amount as a whole number of minor units (paisa for PKR) plus an ISO 4217 currency code.
 *
 * The amount is a `Long` and never a floating-point value: binary floating point cannot hold 1.15 or
 * 4.35 exactly, and a truncation of 434.99999999999994 to 434 is a plausible wrong number that no
 * check would notice (hard rule 1). The sign is part of the amount; direction is a separate fact.
 *
 * The code is validated for shape only. Whether the engine knows its exponent is a separate
 * question answered by [CurrencyExponents], so a currency can be stored before it can be parsed.
 */
data class Money(val amountMinor: Long, val currency: String) {
    init {
        // Upper-case is enforced here, not repaired, so "pkr" and "PKR" can never be two currencies
        // that compare unequal in a ledger.
        require(isWellFormedCode(currency)) { "currency must be three upper-case ASCII letters, was: $currency" }
    }

    companion object {
        fun isWellFormedCode(code: String): Boolean = code.length == 3 && code.all { it in 'A'..'Z' }
    }
}
