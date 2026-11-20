package com.usmankaissermoghal.earshot.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

// This file stays inside core.domain and may not mention core.parsing: the architecture test scans
// test classes too, and domain is the bottom of the direction rule.
class MoneyTest {
    @Test
    fun `the amount is a primitive long - a wider or inexact type would let a fraction of a paisa exist`() {
        val field = Money::class.java.getDeclaredField("amountMinor")
        assertEquals("amountMinor must be a primitive long", java.lang.Long.TYPE, field.type)
    }

    @Test
    fun `a negative amount is representable - an expense reversal or a signed amount text must not be clamped to zero`() {
        assertEquals(-123_450L, Money(-123_450, "PKR").amountMinor)
        assertEquals(Long.MIN_VALUE, Money(Long.MIN_VALUE, "PKR").amountMinor)
        assertEquals(Long.MAX_VALUE, Money(Long.MAX_VALUE, "PKR").amountMinor)
    }

    @Test
    fun `a currency code that is not three upper-case ASCII letters is refused - pkr and PKR must never be two currencies`() {
        for (bad in listOf("pkr", "Pkr", "PK", "PKRR", "", " PKR", "PKR ", "P1R", "P-R", "\u00DCSD")) {
            val thrown = assertThrows(IllegalArgumentException::class.java) { Money(1, bad) }
            assertTrue("the message should name the bad code '$bad': ${thrown.message}", thrown.message!!.contains(bad))
        }
    }

    @Test
    fun `the same minor units in two currencies are not equal - a sum across currencies would be nonsense`() {
        assertEquals(Money(100, "PKR"), Money(100, "PKR"))
        assertNotEquals(Money(100, "PKR"), Money(100, "USD"))
        assertNotEquals(Money(100, "PKR"), Money(101, "PKR"))
    }

    @Test
    fun `a currency the exponent table does not know can still be held - it is stored first and refused only when converting`() {
        // Multi-currency beyond storing the currency is parked (spec section 14), so storing must not require knowing it.
        assertEquals("XYZ", Money(5, "XYZ").currency)
        assertEquals(null, CurrencyExponents.exponentOf("XYZ"))
    }
}
