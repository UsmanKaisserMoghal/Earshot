package com.usmankaissermoghal.earshot.core.parsing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// Hard rule 1 and the spec's "no floating point touches an amount" are properties of the source,
// and a conversion such as amount.toDouble() compiles to a bare instruction that no bytecode
// dependency rule can see. So this reads the source. It is the one place in the engine's tests
// where the forbidden type names appear, because naming them is its job; it is excluded from its
// own scan.
class NoFloatingPointInAmountsTest {
    private val forbidden = Regex("""\b(Double|Float|toDouble|toFloat|doubleValue|floatValue|DoubleArray|FloatArray)\b""")

    private val packages = listOf("domain", "parsing")
    private val base = "com/usmankaissermoghal/earshot/core"

    private fun sourceFiles(): List<File> =
        listOf("src/main/kotlin", "src/test/kotlin")
            .flatMap { root -> packages.map { File("$root/$base/$it") } }
            .flatMap { dir -> dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList() }
            .filter { it.name != "NoFloatingPointInAmountsTest.kt" }

    @Test
    fun `the scan really finds the sources - a scan of zero files would pass for the wrong reason`() {
        val names = sourceFiles().map { it.name }.toSet()
        assertTrue("Money.kt must be scanned: $names", "Money.kt" in names)
        assertTrue("AmountParser.kt must be scanned: $names", "AmountParser.kt" in names)
        assertTrue("a test file must be scanned too: $names", "AmountParserTest.kt" in names)
    }

    @Test
    fun `the detector flags a floating point amount - proving the scan can fail`() {
        assertTrue(forbidden.containsMatchIn("val price: Double = 1.15"))
        assertTrue(forbidden.containsMatchIn("(minor / 100).toDouble()"))
        assertTrue(forbidden.containsMatchIn("amount.doubleValue()"))
        assertFalse("ordinary words must not trip it", forbidden.containsMatchIn("a doubled day, floating text"))
    }

    @Test
    fun `no domain or parsing source, main or test, uses floating point - 1_15 times 100 truncates to 114 in binary`() {
        val hits =
            sourceFiles().flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    if (forbidden.containsMatchIn(line)) "${file.name}:${index + 1}: ${line.trim()}" else null
                }
            }
        assertEquals("floating point found near amounts:\n" + hits.joinToString("\n"), emptyList<String>(), hits)
    }
}
