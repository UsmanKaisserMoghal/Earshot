package com.usmankaissermoghal.earshot.core.parsing

// Case folding and digit tests are written out by hand for ASCII only. The JVM versions depend on
// the default locale (a Turkish "I" lower-cases to a dotless i, so "APRIL" would stop matching
// "april") and on Unicode digit tables (Arabic-Indic digits count as digits to BigDecimal). The
// engine has to give the same answer on the phone, on the dev machine and in the lab (ADR 0008).

internal fun Char.isAsciiDigit(): Boolean = this in '0'..'9'

internal fun Char.isAsciiLetter(): Boolean = this in 'a'..'z' || this in 'A'..'Z'

internal fun String.asciiLowercase(): String =
    buildString(length) { for (c in this@asciiLowercase) append(if (c in 'A'..'Z') c + ('a' - 'A') else c) }

internal fun String.asciiUppercase(): String =
    buildString(length) { for (c in this@asciiUppercase) append(if (c in 'a'..'z') c - ('a' - 'A') else c) }
