package com.voicetaskbreakdown.app.domain.parser

import com.voicetaskbreakdown.app.domain.model.ParsedSpokenItem
import java.time.LocalDate

/**
 * Splits a spoken or typed multi-item to-do utterance into individual overarching tasks
 * and extracts any mentioned deadline per item.
 */
object SpokenTodoParser {

    private val leadingFillerRegex = Regex(
        "(?i)^(?:i\\s+need\\s+to|i\\s+have\\s+to|i\\s+want\\s+to|i\\s+should|remind\\s+me\\s+to|add\\s+to\\s+my\\s+(?:to[ -]?do\\s+)?list(?:\\s+to)?|please|also|then|next|and\\s+then|and\\s+also|first|second|third|finally)\\s+"
    )

    private val numberedPrefixRegex = Regex("^\\s*(?:\\d+[.)]|[-*•])\\s*")

    // Split on explicit delimiters or spoken list connectors between distinct clauses
    // (avoid splitting numbered list markers such as "1." or "2.")
    private val primarySplitRegex = Regex(
        "(?i)(?:\\r?\\n+|;|(?<!\\d)\\.(?=\\s|$)|\\s+(?:and\\s+then|and\\s+also|also\\s+i\\s+need\\s+to|then\\s+i\\s+need\\s+to)\\s+)"
    )

    // Action verbs that strongly signal a brand-new task clause after ", and " or ", "
    private val actionStarterWords = setOf(
        "buy", "call", "cancel", "check", "clean", "complete", "cook", "create",
        "deliver", "do", "draft", "email", "file", "finish", "fix", "get", "go",
        "make", "order", "organize", "pack", "pay", "pick", "plan", "prepare",
        "read", "renew", "repair", "reply", "research", "review", "schedule",
        "send", "set", "shop", "sort", "start", "study", "submit", "take",
        "tidy", "update", "visit", "wash", "write", "book", "build", "work"
    )

    fun parseUtterance(utterance: String, today: LocalDate = LocalDate.now()): List<ParsedSpokenItem> {
        val trimmed = utterance.trim()
        if (trimmed.isEmpty()) return emptyList()

        // First handle inline numbered lists like "1. Clean room 2. Pay rent"
        val preSplit = trimmed.replace(Regex("(?<=\\S)\\s+(?=\\d+[.)]\\s+)"), "\n")

        val primarySegments = primarySplitRegex.split(preSplit)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val refinedSegments = mutableListOf<String>()
        for (segment in primarySegments) {
            refinedSegments.addAll(splitCommaAndClauses(segment))
        }

        return refinedSegments.mapNotNull { rawSegment ->
            val cleanedSegment = stripFillers(rawSegment)
            if (cleanedSegment.isBlank()) {
                null
            } else {
                val parsed = DeadlineParser.extractFromTask(cleanedSegment, today)
                val title = parsed.cleanedTitle.ifBlank { cleanedSegment }
                ParsedSpokenItem(
                    title = title,
                    rawSegment = rawSegment.trim(),
                    deadline = parsed.deadline,
                    matchedDeadlineText = parsed.matchedPhrase
                )
            }
        }
    }

    private fun splitCommaAndClauses(segment: String): List<String> {
        // First split on ", and " or ", " only when the right side starts with a task verb or filler
        val candidateChunks = segment.split(Regex("(?i),\\s*(?:and\\s+)?|\\s+and\\s+(?=(?:i\\s+(?:need|have|want)\\s+to|remind\\s+me\\s+to))"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (candidateChunks.size <= 1) {
            return splitSingleAndIfDistinctTasks(segment)
        }

        val merged = mutableListOf<String>()
        for (chunk in candidateChunks) {
            if (merged.isEmpty()) {
                merged.add(chunk)
            } else {
                val firstWord = stripFillers(chunk)
                    .substringBefore(' ')
                    .lowercase()
                    .trim(',', '.', ':')
                val looksLikeNewTask = firstWord in actionStarterWords ||
                    chunk.matches(Regex("(?i)^(?:i\\s+(?:need|have|want)|remind\\s+me|also|then|next).*"))
                if (looksLikeNewTask) {
                    merged.add(chunk)
                } else {
                    // Keep short phrase attached (e.g. "January 15, 2027" or "bread, milk")
                    val prev = merged.removeAt(merged.lastIndex)
                    merged.add("$prev, $chunk")
                }
            }
        }

        return merged.flatMap { splitSingleAndIfDistinctTasks(it) }
    }

    private fun splitSingleAndIfDistinctTasks(segment: String): List<String> {
        val andMatch = Regex("(?i)\\s+and\\s+").find(segment) ?: return listOf(segment)
        val left = segment.substring(0, andMatch.range.first).trim()
        val right = segment.substring(andMatch.range.last + 1).trim()

        val leftWordCount = left.split(Regex("\\s+")).size
        val rightWordCount = right.split(Regex("\\s+")).size
        val rightFirstWord = stripFillers(right).substringBefore(' ').lowercase()

        // Split only if both halves look like complete task clauses (avoids "clean and organize room")
        if (leftWordCount >= 2 && rightWordCount >= 2 && rightFirstWord in actionStarterWords) {
            return listOf(left) + splitSingleAndIfDistinctTasks(right)
        }
        return listOf(segment)
    }

    private fun stripFillers(text: String): String {
        var current = numberedPrefixRegex.replace(text, "").trim()
        var previous: String
        do {
            previous = current
            current = leadingFillerRegex.replace(current, "").trim()
        } while (current != previous)
        return current
    }
}
