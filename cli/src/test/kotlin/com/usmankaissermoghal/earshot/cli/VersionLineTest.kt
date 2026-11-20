package com.usmankaissermoghal.earshot.cli

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionLineTest {
    @Test
    fun `the version line carries a real version - an unexpanded placeholder would ship a CLI that cannot say what it is`() {
        val line = versionLine()
        assertTrue("version line should start with the program name: $line", line.startsWith("earshot-cli "))
        assertFalse("resource filtering did not run, placeholder left in: $line", line.contains("\${") || line.contains("versionName"))
        assertTrue("version should look like phase.build: $line", Regex("""earshot-cli \d+\.\d+""").matches(line))
    }
}
