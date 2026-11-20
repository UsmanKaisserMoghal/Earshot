package com.usmankaissermoghal.earshot.core.parsing

/** Currency text as a bank writes it, mapped to an ISO code (spec 4.5 "Currency"). */
object CurrencyText {
    private const val RUPEE_ALIAS = "RS"
    private const val RUPEE_ALIAS_WITH_DOT = "RS."
    private const val RUPEE_CODE = "PKR"

    /**
     * Upper-cases [raw] and maps `RS`, `RS.` and `PKR` to `PKR`. Absent (null, or nothing but
     * whitespace) means [default], which the caller takes from the pack.
     *
     * Any other text is returned upper-cased and otherwise untouched, so a symbol the engine does
     * not know stays visibly unknown and the amount parse refuses it, rather than being quietly
     * read as rupees.
     */
    fun normalise(raw: String?, default: String): String {
        val cleaned = raw?.let { InputNormaliser.normalise(it).trim() }
        if (cleaned.isNullOrEmpty()) return default
        val upper = cleaned.asciiUppercase()
        return if (upper == RUPEE_ALIAS || upper == RUPEE_ALIAS_WITH_DOT) RUPEE_CODE else upper
    }
}
