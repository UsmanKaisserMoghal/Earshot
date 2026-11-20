package com.usmankaissermoghal.earshot.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyExponentsTest {
    @Test
    fun `PKR has two fractional digits - the engine's home currency must convert as paisa`() {
        assertEquals(2, CurrencyExponents.exponentOf("PKR"))
    }

    @Test
    fun `JPY has none and KWD has three - a hard-coded 2 would be off by a factor of 100 or 10 with nothing to say so`() {
        // ISO 4217 minor units, stated from the standard and not read back from the table.
        assertEquals(0, CurrencyExponents.exponentOf("JPY"))
        assertEquals(0, CurrencyExponents.exponentOf("KRW"))
        assertEquals(3, CurrencyExponents.exponentOf("KWD"))
        assertEquals(3, CurrencyExponents.exponentOf("BHD"))
        assertEquals(3, CurrencyExponents.exponentOf("OMR"))
        assertEquals(2, CurrencyExponents.exponentOf("USD"))
    }

    @Test
    fun `an unknown code has no exponent - assuming 2 would silently misread every foreign alert`() {
        assertNull(CurrencyExponents.exponentOf("XYZ"))
        assertNull(CurrencyExponents.exponentOf(""))
        assertNull(CurrencyExponents.exponentOf("RS"))
    }

    @Test
    fun `lookup needs the exact upper-case code - case folding is the parsing layer's job and a second place to do it would drift`() {
        assertNull(CurrencyExponents.exponentOf("pkr"))
        assertNull(CurrencyExponents.exponentOf("Pkr"))
        assertNull(CurrencyExponents.exponentOf(" PKR"))
    }

    @Test
    fun `the table covers 0 2 and 3 digit currencies - a table of only 2s would leave the conversion untested beyond 2`() {
        val exponents = CurrencyExponents.knownCodes.map { CurrencyExponents.exponentOf(it) }.toSet()
        assertTrue("table must hold a 0-exponent currency: $exponents", 0 in exponents)
        assertTrue("table must hold a 2-exponent currency: $exponents", 2 in exponents)
        assertTrue("table must hold a 3-exponent currency: $exponents", 3 in exponents)
    }

    @Test
    fun `every code in the table is a well-formed Money code with an exponent from 0 to 3 - a typo here would otherwise surface as a crash at parse time`() {
        assertTrue("the table is empty, which would make every lookup a failure", CurrencyExponents.knownCodes.isNotEmpty())
        for (code in CurrencyExponents.knownCodes) {
            assertTrue("$code is not a well-formed code", Money.isWellFormedCode(code))
            val exponent = CurrencyExponents.exponentOf(code)
            assertTrue("$code has exponent $exponent", exponent != null && exponent in 0..3)
        }
    }
}
