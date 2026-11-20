package com.usmankaissermoghal.earshot.core.parsing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

class DateTimeParserTest {
    private fun date(text: String, ruleFormat: String? = null): LocalDate {
        val result = DateTimeParser.parseDate(text, ruleFormat)
        assertTrue("expected a date for '$text' (rule format $ruleFormat) but got $result", result is DateResult.Ok)
        return (result as DateResult.Ok).date
    }

    private fun time(text: String, format: String? = null): LocalTime {
        val result = DateTimeParser.parseTime(text, format)
        assertTrue("expected a time for '$text' (format $format) but got $result", result is TimeResult.Ok)
        return (result as TimeResult.Ok).time
    }

    private fun dateRefused(text: String, reason: DateTimeFailure, ruleFormat: String? = null) =
        assertEquals("'$text' (rule format $ruleFormat)", DateResult.Failed(reason), DateTimeParser.parseDate(text, ruleFormat))

    private fun timeRefused(text: String, reason: DateTimeFailure, format: String? = null) =
        assertEquals("'$text' (format $format)", TimeResult.Failed(reason), DateTimeParser.parseTime(text, format))

    // --- the eight default date formats, in the spec's order -------------------------------------
    // Each case uses a day below 13 and a month other than the day, so a day/month swap changes the
    // answer instead of hiding in a symmetric date.

    @Test
    fun `the default formats are the spec's eight in the spec's order - a reorder changes which reading wins`() {
        assertEquals(
            listOf("dd-MMM-yyyy", "dd-MMM-yy", "dd/MM/yyyy", "dd/MM/yy", "yyyy-MM-dd", "dd-MM-yyyy", "dd MMM yyyy", "MMM dd, yyyy"),
            DateTimeParser.DEFAULT_DATE_FORMATS,
        )
    }

    @Test
    fun `default format dd-MMM-yyyy reads 05-Nov-2025 as 5 November`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("05-Nov-2025"))
    }

    @Test
    fun `default format dd-MMM-yy reads 05-Nov-25 as 5 November 2025`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("05-Nov-25"))
    }

    @Test
    fun `default format dd-slash-MM-slash-yyyy reads 05-11-2025 day first - never as the US month first`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("05/11/2025"))
    }

    @Test
    fun `default format dd-slash-MM-slash-yy reads 05-11-25 day first`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("05/11/25"))
    }

    @Test
    fun `default format yyyy-MM-dd reads the ISO date`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("2025-11-05"))
    }

    @Test
    fun `default format dd-MM-yyyy reads 05-11-2025 with hyphens day first`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("05-11-2025"))
    }

    @Test
    fun `default format dd MMM yyyy reads 05 Nov 2025`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("05 Nov 2025"))
    }

    @Test
    fun `default format MMM dd, yyyy reads Nov 05, 2025`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("Nov 05, 2025"))
    }

    @Test
    fun `every month name in the abbreviation table reads as its own month - one wrong row shifts every record of that month`() {
        val names = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        names.forEachIndexed { index, name -> assertEquals(LocalDate.of(2025, index + 1, 7), date("07-$name-2025")) }
    }

    // --- Sept ------------------------------------------------------------------------------------

    @Test
    fun `Sep and Sept both parse and give the same month - one bank writes four letters and the two must not diverge`() {
        for (day in 1..28) {
            val d = day.toString().padStart(2, '0')
            assertEquals("day $day", date("$d-Sep-2025"), date("$d-Sept-2025"))
        }
        assertEquals(LocalDate.of(2025, 9, 12), date("12-Sept-2025"))
        assertEquals(LocalDate.of(2025, 9, 12), date("12-Sep-2025"))
    }

    @Test
    fun `a four-letter month never shifts the day or the year - Sept read as Sep plus a stray t used to merge records with their neighbours`() {
        // Three alerts on consecutive days must stay three different dates. If "Sept" were read as
        // "Sep" with the "t" left over, the day or year field would absorb it and shift.
        assertEquals(LocalDate.of(2025, 9, 11), date("11-Sept-2025"))
        assertEquals(LocalDate.of(2025, 9, 12), date("12-Sept-2025"))
        assertEquals(LocalDate.of(2025, 9, 13), date("13-Sept-2025"))
        assertEquals(LocalDate.of(2025, 9, 12), date("12-Sept-25"))
        assertEquals(LocalDate.of(2025, 9, 12), date("12 Sept 2025"))
        assertEquals(LocalDate.of(2025, 9, 12), date("Sept 12, 2025"))
        assertEquals(LocalDate.of(2025, 9, 12), date("Sep 12, 2025"))
    }

    @Test
    fun `a month word is matched whole and never by prefix - Septx or Sepemb must fail and not read as September`() {
        dateRefused("12-Sepx-2025", DateTimeFailure.NoFormatMatched)
        dateRefused("12-Septe-2025", DateTimeFailure.NoFormatMatched)
        dateRefused("12-Se-2025", DateTimeFailure.NoFormatMatched)
        dateRefused("12-Foo-2025", DateTimeFailure.NoFormatMatched)
    }

    @Test
    fun `MMM takes abbreviations and MMMM takes full names and neither takes the other's - so a format says what it expects`() {
        assertEquals(LocalDate.of(2025, 9, 12), date("12-September-2025", "dd-MMMM-yyyy"))
        // With no rule format the defaults only have MMM, so a spelled-out month is not matched.
        dateRefused("12-September-2025", DateTimeFailure.NoFormatMatched)
        // A full-name format does not match an abbreviation, so the defaults then read it.
        assertEquals(LocalDate.of(2025, 9, 12), date("12-Sept-2025", "dd-MMMM-yyyy"))
    }

    // --- case and locale -------------------------------------------------------------------------

    @Test
    fun `month names and AM-PM match in any case - banks print capitals`() {
        for (written in listOf("05-NOV-2025", "05-nov-2025", "05-nOv-2025", "05-Nov-2025")) {
            assertEquals(written, LocalDate.of(2025, 11, 5), date(written))
        }
        assertEquals(LocalDate.of(2025, 9, 5), date("05-SEPT-2025"))
        assertEquals(LocalTime.of(22, 45), time("10:45 pm"))
        assertEquals(LocalTime.of(22, 45), time("10:45 Pm"))
        assertEquals(LocalTime.of(22, 45), time("10:45 PM"))
    }

    @Test
    fun `parsing ignores the JVM default locale - a Turkish phone must not stop APRIL matching april`() {
        val saved = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            // Lower-casing with the default locale turns the I of APRIL into a dotless i.
            assertEquals(LocalDate.of(2025, 4, 5), date("05-APRIL-2025", "dd-MMMM-yyyy"))
            assertEquals(LocalDate.of(2025, 4, 5), date("05-APR-2025"))
            assertEquals(LocalTime.of(22, 45), time("10:45 PM"))
        } finally {
            Locale.setDefault(saved)
        }
    }

    // --- two-digit years -------------------------------------------------------------------------

    @Test
    fun `a two-digit year is 2000 plus the digits - E1 assumption awaiting an owner decision, pinned so changing it is deliberate`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("05-Nov-25"))
        assertEquals(LocalDate.of(2000, 1, 1), date("01-Jan-00"))
        assertEquals(LocalDate.of(2099, 12, 31), date("31-Dec-99"))
        assertEquals(LocalDate.of(2026, 3, 9), date("09/03/26"))
        assertEquals(2025, expandTwoDigitYear(25))
    }

    @Test
    fun `a four-digit year is taken as written and a two-digit year is not read as the start of a four-digit one`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("05-Nov-2025"))
        assertEquals(LocalDate.of(1999, 11, 5), date("05-Nov-1999"))
        // 05-Nov-202 has three year digits and fits neither yy nor yyyy.
        dateRefused("05-Nov-202", DateTimeFailure.NoFormatMatched)
        dateRefused("05-Nov-20255", DateTimeFailure.NoFormatMatched)
    }

    // --- the rule's own format -------------------------------------------------------------------

    @Test
    fun `the rule's dateFormat is tried before the defaults - a month-first rule must not be read day first`() {
        assertEquals(LocalDate.of(2025, 5, 11), date("05/11/2025", "MM/dd/yyyy"))
        assertEquals(LocalDate.of(2025, 11, 5), date("05/11/2025"))
    }

    @Test
    fun `a rule format that does not fit the text falls through to the defaults - tried first does not mean tried only`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("2025-11-05", "dd.MM.yyyy"))
        assertEquals(LocalDate.of(2025, 11, 5), date("05.11.2025", "dd.MM.yyyy"))
    }

    @Test
    fun `impossible values under a rule format do not fall through to a default - that would swap day and month silently`() {
        // Month-first rule, text "13/05/2025": month 13 does not exist. Falling through to the
        // day-first default would return 13 May, a plausible wrong answer.
        dateRefused("13/05/2025", DateTimeFailure.ImpossibleValue, "MM/dd/yyyy")
    }

    @Test
    fun `a rule format with time tokens returns the date and the time together`() {
        val result = DateTimeParser.parseDate("05-Nov-25 10:45\u202FPM", "dd-MMM-yy hh:mm a")
        assertEquals(DateResult.Ok(LocalDate.of(2025, 11, 5), LocalTime.of(22, 45)), result)
        assertNull("a date-only match carries no time", (DateTimeParser.parseDate("05-Nov-25") as DateResult.Ok).time)
    }

    @Test
    fun `a rule format that cannot give a date is invalid and is not papered over by the defaults`() {
        dateRefused("05-Nov-2025", DateTimeFailure.InvalidFormat, "hh:mm a")
        dateRefused("05-Nov-2025", DateTimeFailure.InvalidFormat, "YYYY-MM-dd")
        dateRefused("05-Nov-2025", DateTimeFailure.InvalidFormat, "MMM yyyy")
    }

    @Test
    fun `a custom one-digit day token takes one or two digits and the two-digit token takes exactly two`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("5-Nov-2025", "d-MMM-yyyy"))
        assertEquals(LocalDate.of(2025, 11, 15), date("15-Nov-2025", "d-MMM-yyyy"))
        assertEquals(LocalDate.of(2025, 11, 5), date("05-Nov-2025", "d-MMM-yyyy"))
        assertEquals(LocalDate.of(2025, 1, 5), date("5/1/2025", "d/M/yyyy"))
    }

    @Test
    fun `E1 assumption - the default two-digit day token wants two digits, so 5-Nov-2025 is refused and not guessed`() {
        // The spec lists both dd and d but does not say how wide dd is. Java's convention (exactly
        // two) is used. If the owner wants leniency this test flips on purpose.
        dateRefused("5-Nov-2025", DateTimeFailure.NoFormatMatched)
    }

    @Test
    fun `literals other than letters and digits are allowed in a format - banks use dots, commas and spaces`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("5.11.2025", "d.M.yyyy"))
        assertEquals(LocalDate.of(2025, 11, 5), date("05 Nov, 2025", "dd MMM, yyyy"))
        assertEquals(LocalDate.of(2025, 11, 5), date("20251105", "yyyyMMdd"))
    }

    // --- impossible dates ------------------------------------------------------------------------

    @Test
    fun `impossible dates are failures - 31 Feb must not roll over into March`() {
        dateRefused("31-Feb-2025", DateTimeFailure.ImpossibleValue)
        dateRefused("29-Feb-2025", DateTimeFailure.ImpossibleValue)
        dateRefused("31-Apr-2025", DateTimeFailure.ImpossibleValue)
        dateRefused("2025-02-30", DateTimeFailure.ImpossibleValue)
        dateRefused("00-Jan-2025", DateTimeFailure.ImpossibleValue)
        dateRefused("32-Jan-2025", DateTimeFailure.ImpossibleValue)
        dateRefused("2025-00-10", DateTimeFailure.ImpossibleValue)
    }

    @Test
    fun `month 13 is a failure and does not fall through to a swapped reading`() {
        dateRefused("12/13/2025", DateTimeFailure.ImpossibleValue)
        dateRefused("2025-13-01", DateTimeFailure.ImpossibleValue)
    }

    @Test
    fun `29 February exists only in a leap year - the check is the calendar's, not a table of 28s`() {
        assertEquals(LocalDate.of(2024, 2, 29), date("29-Feb-2024"))
        dateRefused("29-Feb-2023", DateTimeFailure.ImpossibleValue)
    }

    // --- present but unparseable -----------------------------------------------------------------

    @Test
    fun `a present but unparseable date is a failure - it must never become today or a partial date`() {
        for (text in listOf("not a date", "Tomorrow", "12-Nov", "Nov 2025", "2025", "12-Nov-2025 extra", "x12-Nov-2025", "12--2025", "12-Nov-", "05/11")) {
            val result = DateTimeParser.parseDate(text)
            assertEquals("'$text'", DateResult.Failed(DateTimeFailure.NoFormatMatched), result)
        }
    }

    @Test
    fun `empty and blank date text is a failure - an empty capture is not a date`() {
        dateRefused("", DateTimeFailure.Blank)
        dateRefused("   ", DateTimeFailure.Blank)
        dateRefused("\u00A0\u202F", DateTimeFailure.Blank)
        timeRefused("", DateTimeFailure.Blank)
    }

    @Test
    fun `surrounding whitespace is ignored but inner structure is exact - a trailing newline from a capture must not fail a good date`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("  05-Nov-2025\n"))
        dateRefused("05 -Nov-2025", DateTimeFailure.NoFormatMatched)
    }

    @Test
    fun `non-ASCII digits are refused and fullwidth digits arrive through NFKC - no JVM digit table decides a date`() {
        dateRefused("\u0660\u0665-Nov-2025", DateTimeFailure.NoFormatMatched)
        assertEquals(LocalDate.of(2025, 11, 5), date("\uFF10\uFF15-Nov-2025"))
    }

    // --- times -----------------------------------------------------------------------------------

    @Test
    fun `U+202F before AM-PM parses as a time - the narrow no-break space made a plain-space pattern match nothing`() {
        assertEquals(LocalTime.of(22, 45), time("10:45\u202FPM"))
        assertEquals(LocalTime.of(22, 45), time("10:45\u202FPM", "hh:mm a"))
        assertEquals(LocalTime.of(9, 5, 30), time("09:05:30\u202Fam", "hh:mm:ss a"))
        assertEquals(LocalTime.of(22, 45), time("10:45\u00A0PM"))
    }

    @Test
    fun `12 AM is midnight and 12 PM is noon - the two clock faces the 12-hour arithmetic gets backwards`() {
        assertEquals(LocalTime.of(0, 0), time("12:00 AM"))
        assertEquals(LocalTime.of(0, 30), time("12:30 am"))
        assertEquals(LocalTime.of(12, 0), time("12:00 PM"))
        assertEquals(LocalTime.of(12, 30), time("12:30 pm"))
        assertEquals(LocalTime.of(23, 59), time("11:59 PM"))
        assertEquals(LocalTime.of(1, 5), time("1:05 AM"))
    }

    @Test
    fun `24-hour times parse with and without seconds and a leading zero`() {
        assertEquals(LocalTime.of(23, 59, 59), time("23:59:59"))
        assertEquals(LocalTime.of(7, 5), time("07:05"))
        assertEquals(LocalTime.of(7, 5), time("7:05"))
        assertEquals(LocalTime.of(0, 0), time("00:00"))
    }

    @Test
    fun `AM-PM with no space before it still parses - 10_45PM is a common alert shape`() {
        assertEquals(LocalTime.of(22, 45), time("10:45PM"))
        assertEquals(LocalTime.of(22, 45, 9), time("10:45:09pm"))
    }

    @Test
    fun `a format given for a time is tried first - a dot-separated clock needs no default`() {
        assertEquals(LocalTime.of(22, 45), time("10.45 PM", "hh.mm a"))
    }

    @Test
    fun `impossible times are failures - hour 25 or minute 60 must not wrap into the next day`() {
        timeRefused("25:10", DateTimeFailure.ImpossibleValue)
        timeRefused("24:00", DateTimeFailure.ImpossibleValue)
        timeRefused("10:60", DateTimeFailure.ImpossibleValue)
        timeRefused("10:30:60", DateTimeFailure.ImpossibleValue)
        timeRefused("13:00 PM", DateTimeFailure.ImpossibleValue)
        timeRefused("0:30 AM", DateTimeFailure.ImpossibleValue)
    }

    @Test
    fun `a present but unparseable time is a failure - never midnight and never now`() {
        for (text in listOf("noon", "10", "10:", "10:45 XM", "10:45 PM later", "ten forty-five", "10:4")) {
            timeRefused(text, DateTimeFailure.NoFormatMatched)
        }
    }

    @Test
    fun `a time format that cannot give a time is invalid`() {
        timeRefused("10:45 PM", DateTimeFailure.InvalidFormat, "dd-MM-yyyy")
        timeRefused("10:45 PM", DateTimeFailure.InvalidFormat, "hh:mm")
    }

    @Test
    fun `the default time formats are the ones the E1 assumption names`() {
        assertEquals(listOf("H:mm:ss", "H:mm", "h:mm:ss a", "h:mm a", "h:mm:ssa", "h:mma"), DateTimeParser.DEFAULT_TIME_FORMATS)
    }

    @Test
    fun `hostile text and hostile formats return a failure and never throw - an exception escaping would crash the capture path`() {
        val hostile =
            listOf(
                "\u0000", "\uD83D\uDCB0", "\uD800", "a\uDC00", "-".repeat(10_000), "9".repeat(100_000),
                "Sept".repeat(10_000), ":".repeat(1_000), "99-Sept-99999999999999999999", "1-1-1", "0:0:0 AM",
            )
        for (text in hostile) {
            val label = text.take(20)
            assertTrue(label, DateTimeParser.parseDate(text) is DateResult.Failed)
            assertTrue(label, DateTimeParser.parseTime(text) is TimeResult.Failed)
            assertTrue(label, DateTimeParser.parseDate("05-Nov-2025", text) is DateResult.Ok || DateTimeParser.checkFormat(text) != null)
            DateTimeParser.parseTime("10:45 PM", text)
            DateTimeParser.checkFormat(text)
        }
    }

    // --- checking a format -----------------------------------------------------------------------

    @Test
    fun `every built-in format and the common custom ones pass the format check - a good format must not be reported as bad`() {
        for (format in DateTimeParser.DEFAULT_DATE_FORMATS + DateTimeParser.DEFAULT_TIME_FORMATS) {
            assertNull(format, DateTimeParser.checkFormat(format))
        }
        for (format in listOf("dd-MMM-yy hh:mm a", "dd.MM.yyyy HH:mm:ss", "d/M/yyyy", "yyyyMMdd", "MMMM d, yyyy")) {
            assertNull(format, DateTimeParser.checkFormat(format))
        }
    }

    @Test
    fun `a malformed format is reported with a reason - a typo like YYYY must fail at check and not quietly match nothing`() {
        val bad =
            listOf(
                "", "   ", "YYYY-MM-dd", "yyyy-MM-ddX", "MMM yyyy", "dd-dd-yyyy", "dMyyyy", "hh:mm", "HH:mm a", "ddd-MM-yyyy",
                "dd-MMM-y", "yyy-MM-dd", "12-MM-yyyy", "HH", "mm:ss", "MMMa", "dd-MM-yyyy mm", "hh:mm:ss",
            )
        for (format in bad) {
            assertNotNull("'$format' should be invalid", DateTimeParser.checkFormat(format))
        }
    }

    @Test
    fun `a no-break space pasted into a format becomes a plain-space literal - the format is normalised like the input`() {
        assertEquals(LocalDate.of(2025, 11, 5), date("05 Nov 2025", "dd\u00A0MMM\u00A0yyyy"))
    }
}
