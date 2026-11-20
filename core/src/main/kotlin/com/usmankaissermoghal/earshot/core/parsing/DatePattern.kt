package com.usmankaissermoghal.earshot.core.parsing

import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalTime

// The engine's own date and time pattern machinery (spec 4.5, ADR 0008 decision 5). It exists so the
// answer never depends on java.time.format, SimpleDateFormat or the JVM's locale data, which
// disagree between platforms about case, about locale and about "Sept".

internal enum class FieldKind(val width: Int?, val numeric: Boolean) {
    YEAR4(4, true),
    YEAR2(2, true),
    MONTH_FULL(null, false),
    MONTH_ABBREVIATED(null, false),
    MONTH2(2, true),
    MONTH1(null, true),
    DAY2(2, true),
    DAY1(null, true),
    HOUR24_2(2, true),
    HOUR24_1(null, true),
    HOUR12_2(2, true),
    HOUR12_1(null, true),
    MINUTE(2, true),
    SECOND(2, true),
    MERIDIEM(null, false),
    ;

    // One-digit tokens take one or two digits; two-digit tokens take exactly two. Same convention
    // as the Java and Unix pattern letters rule authors already know, so "d" and "dd" differ.
    val variableWidthNumeric: Boolean get() = numeric && width == null

    val isYear: Boolean get() = this == YEAR4 || this == YEAR2
    val isMonth: Boolean get() = this == MONTH_FULL || this == MONTH_ABBREVIATED || this == MONTH2 || this == MONTH1
    val isDay: Boolean get() = this == DAY2 || this == DAY1
    val isHour24: Boolean get() = this == HOUR24_2 || this == HOUR24_1
    val isHour12: Boolean get() = this == HOUR12_2 || this == HOUR12_1
}

internal sealed interface PatternElement {
    data class Literal(val char: Char) : PatternElement

    data class Field(val kind: FieldKind) : PatternElement
}

internal sealed interface PatternCompilation {
    data class Compiled(val pattern: DatePattern) : PatternCompilation

    data class Invalid(val problem: String) : PatternCompilation
}

internal sealed interface PatternMatch {
    /** The text does not have this pattern's shape; the next candidate may still fit. */
    data object NoMatch : PatternMatch

    /** The text has this pattern's shape but its values do not exist (31 Feb, month 13, hour 25). */
    data object Impossible : PatternMatch

    data class Matched(val date: LocalDate?, val time: LocalTime?) : PatternMatch
}

internal class DatePattern private constructor(private val elements: List<PatternElement>) {
    private val kinds: List<FieldKind> = elements.filterIsInstance<PatternElement.Field>().map { it.kind }
    val hasDate: Boolean = kinds.any { it.isYear }
    val hasTime: Boolean = kinds.any { it.isHour24 || it.isHour12 }

    fun match(input: String): PatternMatch {
        val reader = Reader(input)
        var year = 0
        var month = 0
        var day = 0
        var hour = 0
        var minute = 0
        var second = 0
        var pm = false

        for (element in elements) {
            when (element) {
                is PatternElement.Literal -> if (!reader.literal(element.char)) return PatternMatch.NoMatch
                is PatternElement.Field -> {
                    val kind = element.kind
                    when {
                        kind == FieldKind.MONTH_FULL || kind == FieldKind.MONTH_ABBREVIATED -> {
                            val word = reader.letters() ?: return PatternMatch.NoMatch
                            month = MonthNames.lookup(word, full = kind == FieldKind.MONTH_FULL) ?: return PatternMatch.NoMatch
                        }
                        kind == FieldKind.MERIDIEM -> {
                            val word = reader.letters()?.asciiLowercase() ?: return PatternMatch.NoMatch
                            pm = when (word) {
                                "am" -> false
                                "pm" -> true
                                else -> return PatternMatch.NoMatch
                            }
                        }
                        else -> {
                            val width = kind.width
                            val value = reader.digits(min = width ?: 1, max = width ?: 2) ?: return PatternMatch.NoMatch
                            when {
                                kind == FieldKind.YEAR4 -> year = value
                                kind == FieldKind.YEAR2 -> year = expandTwoDigitYear(value)
                                kind.isMonth -> month = value
                                kind.isDay -> day = value
                                kind.isHour24 || kind.isHour12 -> hour = value
                                kind == FieldKind.MINUTE -> minute = value
                                else -> second = value
                            }
                        }
                    }
                }
            }
        }
        if (!reader.atEnd) return PatternMatch.NoMatch

        val date =
            if (hasDate) {
                try {
                    LocalDate.of(year, month, day)
                } catch (_: DateTimeException) {
                    return PatternMatch.Impossible
                }
            } else {
                null
            }
        val time =
            if (hasTime) {
                val hour24 =
                    if (kinds.any { it.isHour12 }) {
                        if (hour !in 1..12) return PatternMatch.Impossible
                        hour % 12 + if (pm) 12 else 0
                    } else {
                        hour
                    }
                try {
                    LocalTime.of(hour24, minute, second)
                } catch (_: DateTimeException) {
                    return PatternMatch.Impossible
                }
            } else {
                null
            }
        return PatternMatch.Matched(date, time)
    }

    private class Reader(private val text: String) {
        private var position = 0

        val atEnd: Boolean get() = position == text.length

        fun literal(expected: Char): Boolean {
            if (position >= text.length || text[position] != expected) return false
            position++
            return true
        }

        /** Between [min] and [max] ASCII digits, taking as many as are there up to [max]. */
        fun digits(min: Int, max: Int): Int? {
            var count = 0
            while (count < max && position + count < text.length && text[position + count].isAsciiDigit()) count++
            if (count < min) return null
            val value = text.substring(position, position + count).toInt()
            position += count
            return value
        }

        /** The whole run of ASCII letters here, so "Sept" is one word and never "Sep" plus a stray "t". */
        fun letters(): String? {
            var end = position
            while (end < text.length && text[end].isAsciiLetter()) end++
            if (end == position) return null
            val word = text.substring(position, end)
            position = end
            return word
        }
    }

    companion object {
        private val letterFields: Map<Char, Map<Int, FieldKind>> =
            mapOf(
                'y' to mapOf(4 to FieldKind.YEAR4, 2 to FieldKind.YEAR2),
                'M' to
                    mapOf(
                        4 to FieldKind.MONTH_FULL,
                        3 to FieldKind.MONTH_ABBREVIATED,
                        2 to FieldKind.MONTH2,
                        1 to FieldKind.MONTH1,
                    ),
                'd' to mapOf(2 to FieldKind.DAY2, 1 to FieldKind.DAY1),
                'H' to mapOf(2 to FieldKind.HOUR24_2, 1 to FieldKind.HOUR24_1),
                'h' to mapOf(2 to FieldKind.HOUR12_2, 1 to FieldKind.HOUR12_1),
                'm' to mapOf(2 to FieldKind.MINUTE),
                's' to mapOf(2 to FieldKind.SECOND),
                'a' to mapOf(1 to FieldKind.MERIDIEM),
            )

        /**
         * Compiles a token pattern. The same normalisation as for input is applied, so a rule author
         * who pastes a no-break space into a format still gets a plain-space literal.
         */
        fun compile(raw: String): PatternCompilation {
            val format = InputNormaliser.normalise(raw)
            if (format.isBlank()) return PatternCompilation.Invalid("the format is empty")

            val elements = mutableListOf<PatternElement>()
            var index = 0
            while (index < format.length) {
                val c = format[index]
                when {
                    c.isLetter() -> {
                        var end = index
                        while (end < format.length && format[end] == c) end++
                        val run = end - index
                        val kind =
                            letterFields[c]?.get(run)
                                ?: return PatternCompilation.Invalid("'${format.substring(index, end)}' is not a supported token")
                        elements += PatternElement.Field(kind)
                        index = end
                    }
                    c.isAsciiDigit() -> return PatternCompilation.Invalid("a digit cannot be a literal in a format")
                    else -> {
                        elements += PatternElement.Literal(c)
                        index++
                    }
                }
            }
            val problem = validate(elements)
            return if (problem == null) PatternCompilation.Compiled(DatePattern(elements)) else PatternCompilation.Invalid(problem)
        }

        private fun validate(elements: List<PatternElement>): String? {
            val kinds = elements.filterIsInstance<PatternElement.Field>().map { it.kind }

            val years = kinds.count { it.isYear }
            val months = kinds.count { it.isMonth }
            val days = kinds.count { it.isDay }
            val hours = kinds.count { it.isHour24 || it.isHour12 }
            val minutes = kinds.count { it == FieldKind.MINUTE }
            val seconds = kinds.count { it == FieldKind.SECOND }
            val meridiems = kinds.count { it == FieldKind.MERIDIEM }
            if (maxOf(years, months, days, hours, minutes, seconds, meridiems) > 1) return "a token appears twice"

            val dateParts = years + months + days
            // A partial date ("MMM yyyy") would have to invent the missing day; refuse it instead.
            if (dateParts != 0 && dateParts != 3) return "a date needs a year, a month and a day"

            val timeParts = hours + minutes + seconds + meridiems
            if (timeParts != 0) {
                if (hours == 0 || minutes == 0) return "a time needs an hour and minutes"
                val twelveHour = kinds.any { it.isHour12 }
                if (twelveHour && meridiems == 0) return "a 12-hour clock needs the AM/PM token 'a'"
                if (!twelveHour && meridiems == 1) return "the AM/PM token 'a' needs a 12-hour clock (h or hh)"
            }
            if (dateParts == 0 && timeParts == 0) return "the format has no date or time token"

            // Greedy one-or-two-digit tokens cannot be told apart from a neighbour with no separator
            // ("dM" over "112"), and two letter-run tokens would swallow each other.
            for ((left, right) in elements.zipWithNext()) {
                if (left !is PatternElement.Field || right !is PatternElement.Field) continue
                if (left.kind.variableWidthNumeric && right.kind.numeric) {
                    return "a one-digit token cannot be directly followed by another number"
                }
                if (!left.kind.numeric && !right.kind.numeric) return "two word tokens cannot touch"
            }
            return null
        }
    }
}
