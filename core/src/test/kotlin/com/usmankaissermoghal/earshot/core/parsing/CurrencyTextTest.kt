package com.usmankaissermoghal.earshot.core.parsing

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class CurrencyTextTest {
    @Test
    fun `RS and RS-dot and PKR all map to PKR in any case - a bank's spelling of rupees must not decide the currency`() {
        for (written in listOf("Rs", "RS", "rs", "Rs.", "RS.", "rs.", "PKR", "pkr", "Pkr", "  Rs.  ", "\u00A0PKR\u202F")) {
            assertEquals("'$written'", "PKR", CurrencyText.normalise(written, "USD"))
        }
    }

    @Test
    fun `absent means the caller's default - the pack decides, not the engine`() {
        assertEquals("PKR", CurrencyText.normalise(null, "PKR"))
        assertEquals("USD", CurrencyText.normalise(null, "USD"))
        assertEquals("USD", CurrencyText.normalise("", "USD"))
        assertEquals("USD", CurrencyText.normalise("   ", "USD"))
        assertEquals("USD", CurrencyText.normalise("\u00A0", "USD"))
    }

    @Test
    fun `a present currency beats the default - a foreign alert in a PKR pack must not be read as rupees`() {
        assertEquals("USD", CurrencyText.normalise("usd", "PKR"))
        assertEquals("AED", CurrencyText.normalise("Aed", "PKR"))
    }

    @Test
    fun `an unknown symbol is returned as it is and not mapped to rupees - the amount parse then refuses it`() {
        assertEquals("$", CurrencyText.normalise("$", "PKR"))
        assertEquals("RUPEES", CurrencyText.normalise("rupees", "PKR"))
        assertEquals("RS.1", CurrencyText.normalise("rs.1", "PKR"))
    }

    @Test
    fun `upper-casing ignores the default locale - a Turkish phone must not turn inr into a code that exists nowhere`() {
        val saved = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            // Locale-sensitive upper-casing maps i to a dotted capital I, which is not an ASCII letter.
            assertEquals("INR", CurrencyText.normalise("inr", "PKR"))
            assertEquals("PKR", CurrencyText.normalise("pkr", "USD"))
        } finally {
            Locale.setDefault(saved)
        }
    }
}
