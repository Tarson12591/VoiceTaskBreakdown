package com.voicetaskbreakdown.app.domain.parser

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.temporal.TemporalAdjusters

data class DeadlineParseResult(
    val cleanedTitle: String,
    val deadline: LocalDate?,
    val matchedPhrase: String?
)

/**
 * Deterministic natural-language deadline parser tailored to spoken to-do items
 * as well as short spoken deadline replies (e.g., "next Friday", "in 3 days", "January 15").
 */
object DeadlineParser {

    private val numberWords = mapOf(
        "a" to 1,
        "an" to 1,
        "one" to 1,
        "two" to 2,
        "three" to 3,
        "four" to 4,
        "five" to 5,
        "six" to 6,
        "seven" to 7,
        "eight" to 8,
        "nine" to 9,
        "ten" to 10,
        "eleven" to 11,
        "twelve" to 12,
        "fourteen" to 14,
        "fifteen" to 15,
        "twenty" to 20,
        "thirty" to 30
    )

    private val monthMap = mapOf(
        "jan" to Month.JANUARY, "january" to Month.JANUARY,
        "feb" to Month.FEBRUARY, "february" to Month.FEBRUARY,
        "mar" to Month.MARCH, "march" to Month.MARCH,
        "apr" to Month.APRIL, "april" to Month.APRIL,
        "may" to Month.MAY,
        "jun" to Month.JUNE, "june" to Month.JUNE,
        "jul" to Month.JULY, "july" to Month.JULY,
        "aug" to Month.AUGUST, "august" to Month.AUGUST,
        "sep" to Month.SEPTEMBER, "sept" to Month.SEPTEMBER, "september" to Month.SEPTEMBER,
        "oct" to Month.OCTOBER, "october" to Month.OCTOBER,
        "nov" to Month.NOVEMBER, "november" to Month.NOVEMBER,
        "dec" to Month.DECEMBER, "december" to Month.DECEMBER
    )

    private val weekdayMap = mapOf(
        "mon" to DayOfWeek.MONDAY, "monday" to DayOfWeek.MONDAY,
        "tue" to DayOfWeek.TUESDAY, "tues" to DayOfWeek.TUESDAY, "tuesday" to DayOfWeek.TUESDAY,
        "wed" to DayOfWeek.WEDNESDAY, "wednesday" to DayOfWeek.WEDNESDAY,
        "thu" to DayOfWeek.THURSDAY, "thur" to DayOfWeek.THURSDAY, "thurs" to DayOfWeek.THURSDAY, "thursday" to DayOfWeek.THURSDAY,
        "fri" to DayOfWeek.FRIDAY, "friday" to DayOfWeek.FRIDAY,
        "sat" to DayOfWeek.SATURDAY, "saturday" to DayOfWeek.SATURDAY,
        "sun" to DayOfWeek.SUNDAY, "sunday" to DayOfWeek.SUNDAY
    )

    private val cuePrefix = "(?:(?:due|by|before|until|on|for|around|no\\s+later\\s+than)\\s+)?"
    private val monthPattern = "(?:january|jan|february|feb|march|mar|april|apr|may|june|jun|july|jul|august|aug|september|sept|sep|october|oct|november|nov|december|dec)"
    private val weekdayPattern = "(?:monday|mon|tuesday|tues|tue|wednesday|wed|thursday|thurs|thur|thu|friday|fri|saturday|sat|sunday|sun)"
    private val countPattern = "(?:\\d+|a|an|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fourteen|fifteen|twenty|thirty)"

    // Ordered from most specific to most general
    private val isoDateRegex = Regex("(?i)\\b${cuePrefix}(\\d{4})-(\\d{1,2})-(\\d{1,2})\\b")
    private val slashDateRegex = Regex("(?i)\\b${cuePrefix}(\\d{1,2})/(\\d{1,2})(?:/(\\d{2,4}))?\\b")
    private val monthDayRegex = Regex("(?i)\\b${cuePrefix}($monthPattern)\\.?\\s+(\\d{1,2})(?:st|nd|rd|th)?(?:,?\\s*(\\d{4}))?\\b")
    private val dayMonthRegex = Regex("(?i)\\b${cuePrefix}(\\d{1,2})(?:st|nd|rd|th)?\\s+(?:of\\s+)?($monthPattern)\\.?(?:,?\\s*(\\d{4}))?\\b")
    private val inDurationRegex = Regex("(?i)\\b(?:(?:due|by|within)\\s+)?in\\s+($countPattern)\\s+(day|days|week|weeks|month|months)\\b")
    private val dayAfterTomorrowRegex = Regex("(?i)\\b${cuePrefix}(?:the\\s+)?day\\s+after\\s+tomorrow\\b")
    private val tomorrowRegex = Regex("(?i)\\b${cuePrefix}tomorrow\\b")
    private val todayRegex = Regex("(?i)\\b${cuePrefix}(?:today|tonight|end\\s+of\\s+(?:the\\s+)?day|eod)\\b")
    private val endOfMonthRegex = Regex("(?i)\\b${cuePrefix}(?:the\\s+)?end\\s+of\\s+(?:the\\s+|this\\s+)?month\\b")
    private val endOfWeekRegex = Regex("(?i)\\b${cuePrefix}(?:the\\s+)?end\\s+of\\s+(?:the\\s+|this\\s+)?week\\b")
    private val thisWeekendRegex = Regex("(?i)\\b${cuePrefix}(?:this\\s+)?weekend\\b")
    private val nextWeekRegex = Regex("(?i)\\b${cuePrefix}next\\s+week\\b")
    private val nextMonthRegex = Regex("(?i)\\b${cuePrefix}next\\s+month\\b")
    private val nextWeekdayRegex = Regex("(?i)\\b${cuePrefix}next\\s+($weekdayPattern)\\b")
    private val thisOrCuedWeekdayRegex = Regex("(?i)\\b(?:(?:due|by|before|until|on|for)\\s+(?:this\\s+)?|this\\s+)($weekdayPattern)\\b")
    private val bareWeekdayRegex = Regex("(?i)^\\s*($weekdayPattern)\\s*$")

    /**
     * Extracts a deadline from a spoken task sentence and returns the cleaned title alongside it.
     */
    fun extractFromTask(input: String, today: LocalDate = LocalDate.now()): DeadlineParseResult {
        return parseInternal(input = input, today = today, allowBareWeekday = false)
    }

    /**
     * Parses a short direct user reply to a deadline prompt (e.g., "Friday", "in 4 days", "Feb 20").
     */
    fun parseDeadlineReply(reply: String, today: LocalDate = LocalDate.now()): LocalDate? {
        return parseInternal(input = reply, today = today, allowBareWeekday = true).deadline
    }

    private fun parseInternal(
        input: String,
        today: LocalDate,
        allowBareWeekday: Boolean
    ): DeadlineParseResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return DeadlineParseResult("", null, null)
        }

        // 1. ISO date: YYYY-MM-DD
        isoDateRegex.find(trimmed)?.let { m ->
            val date = safeLocalDate(
                year = m.groupValues[1].toIntOrNull(),
                month = m.groupValues[2].toIntOrNull(),
                day = m.groupValues[3].toIntOrNull()
            )
            if (date != null) {
                return DeadlineParseResult(stripMatch(trimmed, m), date, m.value.trim())
            }
        }

        // 2. Slash date: M/D or M/D/YYYY
        slashDateRegex.find(trimmed)?.let { m ->
            val month = m.groupValues[1].toIntOrNull()
            val day = m.groupValues[2].toIntOrNull()
            val rawYear = m.groupValues[3].toIntOrNull()
            val year = when {
                rawYear == null -> null
                rawYear < 100 -> 2000 + rawYear
                else -> rawYear
            }
            val date = resolveMonthDay(month, day, year, today)
            if (date != null) {
                return DeadlineParseResult(stripMatch(trimmed, m), date, m.value.trim())
            }
        }

        // 3. Month Day[, Year]: "January 15", "Jan 15th, 2027"
        monthDayRegex.find(trimmed)?.let { m ->
            val month = monthMap[m.groupValues[1].lowercase()]?.value
            val day = m.groupValues[2].toIntOrNull()
            val year = m.groupValues[3].toIntOrNull()
            val date = resolveMonthDay(month, day, year, today)
            if (date != null) {
                return DeadlineParseResult(stripMatch(trimmed, m), date, m.value.trim())
            }
        }

        // 4. Day Month[, Year]: "15 January", "3rd of March"
        dayMonthRegex.find(trimmed)?.let { m ->
            val day = m.groupValues[1].toIntOrNull()
            val month = monthMap[m.groupValues[2].lowercase()]?.value
            val year = m.groupValues[3].toIntOrNull()
            val date = resolveMonthDay(month, day, year, today)
            if (date != null) {
                return DeadlineParseResult(stripMatch(trimmed, m), date, m.value.trim())
            }
        }

        // 5. Relative duration: "in 3 days", "in two weeks", "in a month"
        inDurationRegex.find(trimmed)?.let { m ->
            val countToken = m.groupValues[1].lowercase()
            val count = countToken.toIntOrNull() ?: numberWords[countToken]
            val unit = m.groupValues[2].lowercase()
            if (count != null && count > 0) {
                val date = when {
                    unit.startsWith("day") -> today.plusDays(count.toLong())
                    unit.startsWith("week") -> today.plusWeeks(count.toLong())
                    unit.startsWith("month") -> today.plusMonths(count.toLong())
                    else -> null
                }
                if (date != null) {
                    return DeadlineParseResult(stripMatch(trimmed, m), date, m.value.trim())
                }
            }
        }

        // 6. Day after tomorrow
        dayAfterTomorrowRegex.find(trimmed)?.let { m ->
            return DeadlineParseResult(stripMatch(trimmed, m), today.plusDays(2), m.value.trim())
        }

        // 7. Tomorrow
        tomorrowRegex.find(trimmed)?.let { m ->
            return DeadlineParseResult(stripMatch(trimmed, m), today.plusDays(1), m.value.trim())
        }

        // 8. Today / tonight / EOD
        todayRegex.find(trimmed)?.let { m ->
            return DeadlineParseResult(stripMatch(trimmed, m), today, m.value.trim())
        }

        // 9. End of month
        endOfMonthRegex.find(trimmed)?.let { m ->
            val lastDay = today.withDayOfMonth(today.lengthOfMonth())
            return DeadlineParseResult(stripMatch(trimmed, m), lastDay, m.value.trim())
        }

        // 10. End of week (upcoming Sunday, or Friday if preferred — Sunday closes the current week cleanly)
        endOfWeekRegex.find(trimmed)?.let { m ->
            val endOfWeek = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            return DeadlineParseResult(stripMatch(trimmed, m), endOfWeek, m.value.trim())
        }

        // 11. This weekend (upcoming Saturday)
        thisWeekendRegex.find(trimmed)?.let { m ->
            val saturday = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))
            return DeadlineParseResult(stripMatch(trimmed, m), saturday, m.value.trim())
        }

        // 12. Next weekday: e.g. "next Monday" -> Monday in the following week
        nextWeekdayRegex.find(trimmed)?.let { m ->
            val targetDow = weekdayMap[m.groupValues[1].lowercase()]
            if (targetDow != null) {
                val startOfNextWeek = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                val date = startOfNextWeek.with(TemporalAdjusters.nextOrSame(targetDow))
                return DeadlineParseResult(stripMatch(trimmed, m), date, m.value.trim())
            }
        }

        // 13. Next week / next month
        nextWeekRegex.find(trimmed)?.let { m ->
            return DeadlineParseResult(stripMatch(trimmed, m), today.plusWeeks(1), m.value.trim())
        }
        nextMonthRegex.find(trimmed)?.let { m ->
            return DeadlineParseResult(stripMatch(trimmed, m), today.plusMonths(1), m.value.trim())
        }

        // 14. Cued or "this <weekday>": e.g. "by Friday", "on Tuesday", "this Thursday"
        thisOrCuedWeekdayRegex.find(trimmed)?.let { m ->
            val targetDow = weekdayMap[m.groupValues[1].lowercase()]
            if (targetDow != null) {
                val date = today.with(TemporalAdjusters.nextOrSame(targetDow))
                return DeadlineParseResult(stripMatch(trimmed, m), date, m.value.trim())
            }
        }

        // 15. Bare weekday for direct replies (e.g., user answers prompt with "Friday")
        if (allowBareWeekday) {
            bareWeekdayRegex.find(trimmed)?.let { m ->
                val targetDow = weekdayMap[m.groupValues[1].lowercase()]
                if (targetDow != null) {
                    val date = today.with(TemporalAdjusters.nextOrSame(targetDow))
                    return DeadlineParseResult("", date, m.value.trim())
                }
            }
        }

        return DeadlineParseResult(cleanTitleText(trimmed), null, null)
    }

    private fun resolveMonthDay(month: Int?, day: Int?, explicitYear: Int?, today: LocalDate): LocalDate? {
        if (month == null || day == null) return null
        if (explicitYear != null) {
            return safeLocalDate(explicitYear, month, day)
        }
        val thisYearCandidate = safeLocalDate(today.year, month, day) ?: return null
        return if (thisYearCandidate.isBefore(today)) {
            safeLocalDate(today.year + 1, month, day)
        } else {
            thisYearCandidate
        }
    }

    private fun safeLocalDate(year: Int?, month: Int?, day: Int?): LocalDate? {
        if (year == null || month == null || day == null) return null
        return try {
            LocalDate.of(year, month, day)
        } catch (_: Exception) {
            null
        }
    }

    private fun stripMatch(original: String, match: MatchResult): String {
        val before = original.substring(0, match.range.first)
        val after = original.substring(match.range.last + 1)
        return cleanTitleText("$before $after")
    }

    private fun cleanTitleText(raw: String): String {
        var cleaned = raw
            .replace(Regex("\\s+"), " ")
            .trim()
            .trimEnd(',', ';', ':', '-')
            .trimStart(',', ';', ':', '-')
            .trim()

        // Strip stray trailing prepositions left behind after removing a deadline phrase
        cleaned = cleaned.replace(Regex("(?i)\\s+(?:by|due|before|until|on|for)$"), "").trim()

        if (cleaned.isNotEmpty()) {
            cleaned = cleaned.replaceFirstChar { it.uppercaseChar() }
        }
        return cleaned
    }
}
