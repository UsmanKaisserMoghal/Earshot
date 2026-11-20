package com.usmankaissermoghal.earshot.core.parsing

import java.time.LocalDate
import java.time.LocalTime

/** Why a date or time text was refused. A failure carries no date, never today's. */
enum class DateTimeFailure {
    /** The text was empty or whitespace. */
    Blank,

    /** The rule's own format is malformed or cannot produce what was asked; see [DateTimeParser.checkFormat]. */
    InvalidFormat,

    /** No candidate format has the text's shape. */
    NoFormatMatched,

    /** The text has a candidate's shape but its values do not exist: 31 Feb, month 13, hour 25. */
    ImpossibleValue,
}

sealed interface DateResult {
    /** [time] is set only when the format that matched carried time tokens as well. */
    data class Ok(val date: LocalDate, val time: LocalTime?) : DateResult

    data class Failed(val reason: DateTimeFailure) : DateResult
}

sealed interface TimeResult {
    data class Ok(val time: LocalTime) : TimeResult

    data class Failed(val reason: DateTimeFailure) : TimeResult
}

// E1 ASSUMPTION AWAITING AN OWNER DECISION: spec 4.5 lists the `yy` token and says nothing about the
// century. Two-digit years map to 2000 + yy, the simplest rule that is right for every alert sent
// from 2000 to 2099. It is isolated here so changing the decision touches one line. It is not a
// sliding window and not a guess from today's date: no heuristic decides a date (hard rule 1).
private const val TWO_DIGIT_YEAR_BASE = 2000

internal fun expandTwoDigitYear(twoDigits: Int): Int = TWO_DIGIT_YEAR_BASE + twoDigits

/**
 * The month names the engine accepts, matched without case and without the JVM's locale data.
 * "Sept" is in the table on purpose: one bank writes it, and a three-letter-only table either
 * rejects the alert or, worse, reads "Sep" and leaves a stray "t" that shifts what follows.
 */
internal object MonthNames {
    private val abbreviated: Map<String, Int> =
        mapOf(
            "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
            "jul" to 7, "aug" to 8, "sep" to 9, "sept" to 9, "oct" to 10, "nov" to 11, "dec" to 12,
        )
    private val full: Map<String, Int> =
        mapOf(
            "january" to 1, "february" to 2, "march" to 3, "april" to 4, "may" to 5, "june" to 6,
            "july" to 7, "august" to 8, "september" to 9, "october" to 10, "november" to 11, "december" to 12,
        )

    /** MMM takes the abbreviations; MMMM takes the full names. Neither takes the other's. */
    fun lookup(word: String, full: Boolean): Int? = (if (full) this.full else abbreviated)[word.asciiLowercase()]
}

/**
 * Dates and times from text, by the engine's own token patterns (spec 4.5).
 *
 * Tokens: `yyyy yy MMMM MMM MM M dd d HH H hh h mm ss a`. Everything else in a format is a literal,
 * except letters, which are refused so that a typo such as `YYYY` fails when the rule is checked
 * instead of quietly matching nothing.
 */
object DateTimeParser {
    /** Tried in this order, after the rule's own format (spec 4.5). */
    val DEFAULT_DATE_FORMATS: List<String> =
        listOf(
            "dd-MMM-yyyy",
            "dd-MMM-yy",
            "dd/MM/yyyy",
            "dd/MM/yy",
            "yyyy-MM-dd",
            "dd-MM-yyyy",
            "dd MMM yyyy",
            "MMM dd, yyyy",
        )

    // E1 ASSUMPTION: the spec lists default date formats and none for time, and a rule has a
    // `dateFormat` but no time format. These are the clock notations that cannot be misread (no
    // field-order ambiguity), isolated here so E2 or the owner can widen or narrow them.
    val DEFAULT_TIME_FORMATS: List<String> =
        listOf(
            "H:mm:ss",
            "H:mm",
            "h:mm:ss a",
            "h:mm a",
            "h:mm:ssa",
            "h:mma",
        )

    private val defaultDatePatterns: List<DatePattern> by lazy { DEFAULT_DATE_FORMATS.map(::compileDefault) }
    private val defaultTimePatterns: List<DatePattern> by lazy { DEFAULT_TIME_FORMATS.map(::compileDefault) }

    /**
     * A date from [text]: the rule's [ruleFormat] first when present, then [DEFAULT_DATE_FORMATS].
     *
     * Call this only for a date that is present in the message. A present but unparseable date is
     * [DateResult.Failed], and the caller must not substitute arrival time or today (ADR 0006,
     * spec 4.5).
     *
     * A text that has a candidate's shape but impossible values stops the search. Falling through
     * would let a rule written month-first read "13/05/2025" with a later day-first default and
     * silently swap day and month.
     */
    fun parseDate(text: String, ruleFormat: String? = null): DateResult {
        val input = prepare(text)
        if (input.isEmpty()) return DateResult.Failed(DateTimeFailure.Blank)

        val candidates = ArrayList<DatePattern>()
        if (ruleFormat != null) {
            val pattern = (DatePattern.compile(ruleFormat) as? PatternCompilation.Compiled)?.pattern
            if (pattern == null || !pattern.hasDate) return DateResult.Failed(DateTimeFailure.InvalidFormat)
            candidates += pattern
        }
        candidates += defaultDatePatterns

        for (pattern in candidates) {
            when (val outcome = pattern.match(input)) {
                PatternMatch.NoMatch -> continue
                PatternMatch.Impossible -> return DateResult.Failed(DateTimeFailure.ImpossibleValue)
                is PatternMatch.Matched -> {
                    // hasDate was checked above and for the defaults, so the date is always there.
                    val date = outcome.date ?: return DateResult.Failed(DateTimeFailure.InvalidFormat)
                    return DateResult.Ok(date, outcome.time)
                }
            }
        }
        return DateResult.Failed(DateTimeFailure.NoFormatMatched)
    }

    /** A time of day from [text]: [format] first when present, then [DEFAULT_TIME_FORMATS]. */
    fun parseTime(text: String, format: String? = null): TimeResult {
        val input = prepare(text)
        if (input.isEmpty()) return TimeResult.Failed(DateTimeFailure.Blank)

        val candidates = ArrayList<DatePattern>()
        if (format != null) {
            val pattern = (DatePattern.compile(format) as? PatternCompilation.Compiled)?.pattern
            if (pattern == null || !pattern.hasTime) return TimeResult.Failed(DateTimeFailure.InvalidFormat)
            candidates += pattern
        }
        candidates += defaultTimePatterns

        for (pattern in candidates) {
            when (val outcome = pattern.match(input)) {
                PatternMatch.NoMatch -> continue
                PatternMatch.Impossible -> return TimeResult.Failed(DateTimeFailure.ImpossibleValue)
                is PatternMatch.Matched -> {
                    val time = outcome.time ?: return TimeResult.Failed(DateTimeFailure.InvalidFormat)
                    return TimeResult.Ok(time)
                }
            }
        }
        return TimeResult.Failed(DateTimeFailure.NoFormatMatched)
    }

    /** Null when [format] is a usable pattern, otherwise what is wrong with it, for `check` to report. */
    fun checkFormat(format: String): String? = (DatePattern.compile(format) as? PatternCompilation.Invalid)?.problem

    // The engine normalises the whole message before matching, so a captured group is already clean.
    // Normalising again here costs nothing and means a caller that passes raw text still cannot be
    // defeated by a narrow no-break space before AM/PM.
    private fun prepare(text: String): String = InputNormaliser.normalise(text).trim()

    private fun compileDefault(format: String): DatePattern =
        (DatePattern.compile(format) as? PatternCompilation.Compiled)?.pattern
            ?: error("built-in format '$format' does not compile; this is a bug in the engine, not in a rule")
}
