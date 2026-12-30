package com.voicetaskbreakdown.app.domain.model

import java.time.LocalDate

enum class BreakdownSource(val label: String) {
    GEMINI("Gemini AI"),
    ON_DEVICE("On-Device")
}

data class MiniTask(
    val id: Long = 0L,
    val todoItemId: Long = 0L,
    val title: String,
    val estimatedMinutes: Int = 15,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0
)

data class TodoItem(
    val id: Long = 0L,
    val title: String,
    val rawSpokenInput: String,
    val deadline: LocalDate?,
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val breakdownSource: BreakdownSource = BreakdownSource.ON_DEVICE,
    val isCompleted: Boolean = false,
    val miniTasks: List<MiniTask> = emptyList()
) {
    val completedMiniTaskCount: Int
        get() = miniTasks.count { it.isCompleted }

    val progressFraction: Float
        get() = if (miniTasks.isEmpty()) {
            if (isCompleted) 1f else 0f
        } else {
            completedMiniTaskCount.toFloat() / miniTasks.size.toFloat()
        }

    fun timelineCategory(today: LocalDate = LocalDate.now()): TimelineCategory {
        val base = TimelineCategory.fromDeadline(deadline, today)
        return if (base == TimelineCategory.OVERDUE && isCompleted) {
            TimelineCategory.TODAY
        } else {
            base
        }
    }
}

data class ParsedSpokenItem(
    val title: String,
    val rawSegment: String,
    val deadline: LocalDate?,
    val matchedDeadlineText: String? = null
)

data class PendingDeadlineItem(
    val id: String,
    val title: String,
    val rawSegment: String
)

data class MiniTaskSuggestion(
    val title: String,
    val estimatedMinutes: Int = 15
)

data class BreakdownResult(
    val miniTasks: List<MiniTaskSuggestion>,
    val source: BreakdownSource
)
