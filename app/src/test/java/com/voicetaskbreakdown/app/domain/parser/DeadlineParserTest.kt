package com.voicetaskbreakdown.app.domain.parser

import com.voicetaskbreakdown.app.domain.model.TimelineCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DeadlineParserTest {

    // Wednesday, Dec 30, 2026
    private val today: LocalDate = LocalDate.of(2026, 12, 30)

    @Test
    fun parsesTodayTomorrowAndDayAfterTomorrow() {
        val t1 = DeadlineParser.extractFromTask("Submit expense report today", today)
        assertEquals("Submit expense report", t1.cleanedTitle)
        assertEquals(today, t1.deadline)

        val t2 = DeadlineParser.extractFromTask("Call dentist by tomorrow", today)
        assertEquals("Call dentist", t2.cleanedTitle)
        assertEquals(LocalDate.of(2026, 12, 31), t2.deadline)

        val t3 = DeadlineParser.extractFromTask("Pack luggage day after tomorrow", today)
        assertEquals("Pack luggage", t3.cleanedTitle)
        assertEquals(LocalDate.of(2027, 1, 1), t3.deadline)
    }

    @Test
    fun parsesRelativeDurationsWithDigitsAndWords() {
        val d1 = DeadlineParser.extractFromTask("Finish essay in 5 days", today)
        assertEquals("Finish essay", d1.cleanedTitle)
        assertEquals(LocalDate.of(2027, 1, 4), d1.deadline)

        val d2 = DeadlineParser.extractFromTask("Renew passport in two weeks", today)
        assertEquals("Renew passport", d2.cleanedTitle)
        assertEquals(LocalDate.of(2027, 1, 13), d2.deadline)

        val d3 = DeadlineParser.extractFromTask("Schedule checkup in a month", today)
        assertEquals("Schedule checkup", d3.cleanedTitle)
        assertEquals(LocalDate.of(2027, 1, 30), d3.deadline)
    }

    @Test
    fun parsesWeekdaysAndNextWeekdays() {
        // Dec 30, 2026 is Wednesday -> Friday is Jan 1, 2027
        val fri = DeadlineParser.extractFromTask("Finish slides by Friday", today)
        assertEquals("Finish slides", fri.cleanedTitle)
        assertEquals(LocalDate.of(2027, 1, 1), fri.deadline)

        // "next Monday" -> Monday of next week = Jan 4, 2027
        val nextMon = DeadlineParser.extractFromTask("Send proposal next Monday", today)
        assertEquals("Send proposal", nextMon.cleanedTitle)
        assertEquals(LocalDate.of(2027, 1, 4), nextMon.deadline)
    }

    @Test
    fun parsesExplicitMonthDayAndRollsYearForwardWhenPast() {
        val jan = DeadlineParser.extractFromTask("Plan Mom's birthday by January 15th", today)
        assertEquals("Plan Mom's birthday", jan.cleanedTitle)
        assertEquals(LocalDate.of(2027, 1, 15), jan.deadline)

        val iso = DeadlineParser.extractFromTask("File taxes due 2027-04-15", today)
        assertEquals("File taxes", iso.cleanedTitle)
        assertEquals(LocalDate.of(2027, 4, 15), iso.deadline)
    }

    @Test
    fun returnsNullDeadlineWhenNoneIsSpoken() {
        val none = DeadlineParser.extractFromTask("Renew my driver's license", today)
        assertEquals("Renew my driver's license", none.cleanedTitle)
        assertNull(none.deadline)
    }

    @Test
    fun parsesDirectSpokenDeadlineRepliesIncludingBareWeekdays() {
        assertEquals(LocalDate.of(2027, 1, 1), DeadlineParser.parseDeadlineReply("Friday", today))
        assertEquals(LocalDate.of(2026, 12, 31), DeadlineParser.parseDeadlineReply("tomorrow", today))
        assertNull(DeadlineParser.parseDeadlineReply("sometime soon maybe", today))
    }

    @Test
    fun categorizesTimelinesCorrectly() {
        assertEquals(TimelineCategory.OVERDUE, TimelineCategory.fromDeadline(today.minusDays(1), today))
        assertEquals(TimelineCategory.TODAY, TimelineCategory.fromDeadline(today, today))
        assertEquals(TimelineCategory.THIS_WEEK, TimelineCategory.fromDeadline(today.plusDays(4), today))
        assertEquals(TimelineCategory.THIS_MONTH, TimelineCategory.fromDeadline(today.plusDays(20), today))
        assertEquals(TimelineCategory.LATER, TimelineCategory.fromDeadline(today.plusDays(45), today))
        assertEquals(TimelineCategory.NEEDS_DEADLINE, TimelineCategory.fromDeadline(null, today))
    }
}
