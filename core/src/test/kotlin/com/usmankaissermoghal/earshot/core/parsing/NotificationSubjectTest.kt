package com.usmankaissermoghal.earshot.core.parsing

import org.junit.Assert.assertEquals
import org.junit.Test

// All text here is invented: a made-up bank, a made-up shop, and amounts that belong to no one.
class NotificationSubjectTest {
    private fun compose(
        title: String? = null,
        text: String? = null,
        bigText: String? = null,
        subText: String? = null,
    ) = NotificationSubject.compose(title, text, bigText, subText)

    @Test
    fun `bigText that contains the text replaces it - the expanded notification carries the figures the collapsed one cuts off`() {
        val text = "Spent Rs. 500.00 at Shop A"
        val bigText = "Spent Rs. 500.00 at Shop A on card ending 0000. Balance Rs. 9,000.00"
        assertEquals(
            "Example Bank\n$bigText",
            compose(title = "Example Bank", text = text, bigText = bigText),
        )
    }

    @Test
    fun `a trailing full stop and space on the text is stripped before the containment test - the expanded text may break the line right after the stop`() {
        // The raw text "...Shop A. " is not a substring of this bigText (a line feed follows the
        // stop, not a space). Only the stripped "...Shop A" is, so without the strip the expanded
        // text would be wrongly rejected and its balance line lost.
        val bigText = "Spent Rs. 500.00 at Shop A.\nBalance Rs. 9,000.00"
        assertEquals(bigText, compose(text = "Spent Rs. 500.00 at Shop A. ", bigText = bigText))
        // And with the space intact the answer is the same.
        val spaced = "Spent Rs. 500.00 at Shop A. Balance Rs. 9,000.00"
        assertEquals(spaced, compose(text = "Spent Rs. 500.00 at Shop A. ", bigText = spaced))
    }

    @Test
    fun `only one trailing full stop and space is stripped - stripping every one would accept a text the expanded text does not contain`() {
        // Stripped once, "Shop A. " is not in "Shop A.\nBalance", so the collapsed text is kept.
        // Stripped repeatedly it would become "Shop A", be found, and bigText would win.
        assertEquals("Shop A. .", compose(text = "Shop A. . ", bigText = "Shop A.\nBalance"))
    }

    @Test
    fun `bigText that does not contain the text is ignored - an unrelated expanded text must not replace the real one`() {
        assertEquals(
            "Example Bank\nSpent Rs. 500.00 at Shop A",
            compose(
                title = "Example Bank",
                text = "Spent Rs. 500.00 at Shop A",
                bigText = "Your statement for October is ready to download",
            ),
        )
    }

    @Test
    fun `text and bigText both missing leaves only the title and sub text`() {
        assertEquals("Example Bank\nSavings", compose(title = "Example Bank", subText = "Savings"))
        assertEquals("", compose())
    }

    @Test
    fun `a missing text with a bigText drops the bigText - the spec's rule is text unless bigText contains it, and nothing is contained in nothing`() {
        // Spec 4.4 as written. Recorded in the E1 report as a possible gap: an expanded text with no
        // collapsed text is lost.
        assertEquals("Example Bank", compose(title = "Example Bank", bigText = "Spent Rs. 500.00 at Shop A"))
    }

    @Test
    fun `every part is optional - a notification with only a text still has a subject`() {
        assertEquals("Spent Rs. 500.00 at Shop A", compose(text = "Spent Rs. 500.00 at Shop A"))
        assertEquals("Example Bank", compose(title = "Example Bank"))
        assertEquals("Savings", compose(subText = "Savings"))
    }

    @Test
    fun `empty and blank parts are dropped - a blank title must not leave an empty first line that shifts every pattern`() {
        assertEquals("Spent Rs. 500.00", compose(title = "", text = "Spent Rs. 500.00", subText = "   "))
        assertEquals("Spent Rs. 500.00", compose(title = "\n", text = "Spent Rs. 500.00", subText = "\t"))
    }

    @Test
    fun `each part is trimmed - padding must not stop two copies of the same line being recognised as one`() {
        assertEquals(
            "Example Bank\nSpent Rs. 500.00\nSavings",
            compose(title = "  Example Bank \n", text = "\tSpent Rs. 500.00  ", subText = " Savings "),
        )
        assertEquals("Example Bank\nSpent Rs. 500.00", compose(title = "Example Bank", text = "  Spent Rs. 500.00\n"))
    }

    @Test
    fun `exact repeats are dropped and the first copy stays - the same line from title and text must match a pattern once`() {
        assertEquals("Spent Rs. 500.00", compose(title = "Spent Rs. 500.00", text = "Spent Rs. 500.00"))
        assertEquals("Example Bank\nSavings", compose(title = "Example Bank", text = "Savings", subText = "Savings"))
        assertEquals("Example Bank", compose(title = "Example Bank", subText = " Example Bank "))
        assertEquals("Alert\nSpent\nSavings", compose(title = "Alert", text = "Spent", subText = "Savings"))
    }

    @Test
    fun `a repeat that differs in case or content is kept - only exact repeats are dropped`() {
        assertEquals("Example Bank\nEXAMPLE BANK", compose(title = "Example Bank", text = "EXAMPLE BANK"))
        assertEquals("Spent Rs. 500.00\nSpent Rs. 500.0", compose(title = "Spent Rs. 500.00", text = "Spent Rs. 500.0"))
    }

    @Test
    fun `the parts come in the order title, body, sub text and are joined by a line feed only`() {
        assertEquals("T\nB\nS", compose(title = "T", text = "B", subText = "S"))
        // A line break inside a part is kept, so a multi-line body is still multi-line.
        assertEquals("T\nB1\nB2\nS", compose(title = "T", text = "B1\nB2", subText = "S"))
    }

    @Test
    fun `a text of only a full stop and space does not select the bigText - an empty remainder is contained in everything`() {
        assertEquals(".", compose(text = ". ", bigText = "Unrelated expanded text"))
    }

    @Test
    fun `the composed subject is not normalised - the engine normalises it once, before matching`() {
        assertEquals("Spent\u202FPM", compose(text = "Spent\u202FPM"))
    }
}
