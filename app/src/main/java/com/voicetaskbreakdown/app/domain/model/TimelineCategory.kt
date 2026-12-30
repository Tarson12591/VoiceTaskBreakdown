package com.voicetaskbreakdown.app.domain.model

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Dynamic timeline buckets derived from an item's deadline relative to today.
 */
enum class TimelineCategory(
    val displayTitle: String,
    val sortOrder: Int
) {
    OVERDUE("Overdue", 0),
    TODAY("Today", 1),
    THIS_WEEK("This Week", 2),
    THIS_MONTH("This Month", 3),
    LATER("Later", 4),
    NEEDS_DEADLINE("Needs Deadline", 5);

    companion object {
        private val shortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")
        private val fullDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

        fun fromDeadline(deadline: LocalDate?, today: LocalDate = LocalDate.now()): TimelineCategory {
            if (deadline == null) return NEEDS_DEADLINE
            val daysUntil = ChronoUnit.DAYS.between(today, deadline)
            return when {
                daysUntil < 0 -> OVERDUE
                daysUntil == 0L -> TODAY
                daysUntil <= 7L -> THIS_WEEK
                daysUntil <= 30L -> THIS_MONTH
                else -> LATER
            }
        }

        fun formatDeadlineBadge(deadline: LocalDate?, today: LocalDate = LocalDate.now()): String {
            if (deadline == null) return "No deadline set"
            val daysUntil = ChronoUnit.DAYS.between(today, deadline)
            val dateLabel = if (deadline.year == today.year) {
                deadline.format(shortDateFormatter)
            } else {
                deadline.format(fullDateFormatter)
            }
            val relative = when {
                daysUntil < -1L -> "${-daysUntil}d overdue"
                daysUntil == -1L -> "Yesterday"
                daysUntil == 0L -> "Due today"
                daysUntil == 1L -> "Tomorrow"
                daysUntil <= 30L -> "In ${daysUntil}d"
                else -> "In ${daysUntil / 7}w"
            }
            return "$dateLabel · $relative"
        }
    }
}
