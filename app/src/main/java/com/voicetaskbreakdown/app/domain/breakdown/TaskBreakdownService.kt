package com.voicetaskbreakdown.app.domain.breakdown

import com.voicetaskbreakdown.app.domain.model.BreakdownResult
import com.voicetaskbreakdown.app.domain.model.BreakdownSource
import com.voicetaskbreakdown.app.domain.model.MiniTaskSuggestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

interface TaskBreakdownService {
    suspend fun breakDownTask(title: String, deadline: LocalDate?): BreakdownResult
}

/**
 * Smart offline breakdown engine using domain-specific templates so the app works
 * immediately out of the box even with no internet connection or Gemini API key.
 */
class OnDeviceTaskBreakdownService : TaskBreakdownService {

    private data class DomainRule(
        val keywords: List<String>,
        val builder: (String) -> List<MiniTaskSuggestion>
    )

    private val domainRules: List<DomainRule> = listOf(
        DomainRule(
            keywords = listOf("clean", "tidy", "organize", "declutter", "garage", "closet", "room", "kitchen", "house", "desk"),
            builder = { task ->
                listOf(
                    MiniTaskSuggestion("Gather trash bags, boxes, and cleaning supplies", 5),
                    MiniTaskSuggestion("Clear out obvious trash and items to donate for: $task", 15),
                    MiniTaskSuggestion("Sort remaining items into keep, relocate, and store piles", 20),
                    MiniTaskSuggestion("Wipe down surfaces and put kept items neatly in place", 15)
                )
            }
        ),
        DomainRule(
            keywords = listOf("tax", "taxes", "budget", "bill", "invoice", "finance", "bank", "expense", "insurance"),
            builder = { task ->
                listOf(
                    MiniTaskSuggestion("Gather required statements, receipts, and account logins", 15),
                    MiniTaskSuggestion("Review amounts, due dates, and discrepancies for: $task", 20),
                    MiniTaskSuggestion("Complete forms or schedule payment/submission", 20),
                    MiniTaskSuggestion("Save confirmation receipt and update records", 5)
                )
            }
        ),
        DomainRule(
            keywords = listOf("presentation", "slides", "deck", "pitch", "speech", "talk", "report", "essay", "paper", "proposal"),
            builder = { task ->
                listOf(
                    MiniTaskSuggestion("Outline 3-5 core points and goal for: $task", 15),
                    MiniTaskSuggestion("Collect supporting data, quotes, or visuals", 20),
                    MiniTaskSuggestion("Create the first complete draft without over-editing", 30),
                    MiniTaskSuggestion("Proofread, tighten formatting, and do a quick run-through", 15)
                )
            }
        ),
        DomainRule(
            keywords = listOf("study", "exam", "test", "quiz", "homework", "assignment", "course", "chapter", "lecture"),
            builder = { task ->
                listOf(
                    MiniTaskSuggestion("List the key topics and materials needed for: $task", 10),
                    MiniTaskSuggestion("Review notes and highlight weak areas", 25),
                    MiniTaskSuggestion("Work through practice questions or active recall prompts", 30),
                    MiniTaskSuggestion("Summarize tricky concepts on a quick cheat sheet", 15)
                )
            }
        ),
        DomainRule(
            keywords = listOf("trip", "travel", "flight", "vacation", "hotel", "pack", "luggage", "passport"),
            builder = { task ->
                listOf(
                    MiniTaskSuggestion("Confirm dates, budget, and bookings for: $task", 20),
                    MiniTaskSuggestion("Check travel documents, IDs, and confirmations", 10),
                    MiniTaskSuggestion("Write packing checklist and gather essentials", 15),
                    MiniTaskSuggestion("Pack bags and double-check itinerary and departure times", 20)
                )
            }
        ),
        DomainRule(
            keywords = listOf("party", "birthday", "wedding", "event", "dinner", "host", "gathering", "celebration"),
            builder = { task ->
                listOf(
                    MiniTaskSuggestion("Confirm date, guest list, and budget for: $task", 15),
                    MiniTaskSuggestion("Send invitations and track RSVPs", 15),
                    MiniTaskSuggestion("Plan menu, supplies, or venue details", 20),
                    MiniTaskSuggestion("Shop for items and prep setup ahead of time", 30)
                )
            }
        ),
        DomainRule(
            keywords = listOf("grocery", "groceries", "shop", "shopping", "buy", "order", "gift", "store"),
            builder = { task ->
                listOf(
                    MiniTaskSuggestion("Check what you already have on hand", 5),
                    MiniTaskSuggestion("Write a quick shopping list with quantities for: $task", 10),
                    MiniTaskSuggestion("Purchase items in-store or place the online order", 25),
                    MiniTaskSuggestion("Put items away or track delivery confirmation", 10)
                )
            }
        ),
        DomainRule(
            keywords = listOf("doctor", "dentist", "appointment", "renew", "license", "dmv", "vet", "haircut", "call", "schedule"),
            builder = { task ->
                listOf(
                    MiniTaskSuggestion("Look up contact info, hours, and required documents", 5),
                    MiniTaskSuggestion("Check your calendar for 2-3 open time slots", 5),
                    MiniTaskSuggestion("Make the call or submit the booking/renewal for: $task", 15),
                    MiniTaskSuggestion("Add confirmed date and reminders to your calendar", 5)
                )
            }
        ),
        DomainRule(
            keywords = listOf("code", "app", "build", "feature", "bug", "deploy", "website", "script", "project", "refactor"),
            builder = { task ->
                listOf(
                    MiniTaskSuggestion("Define acceptance criteria and edge cases for: $task", 15),
                    MiniTaskSuggestion("Sketch the smallest working implementation plan", 15),
                    MiniTaskSuggestion("Implement core logic and wire up components", 35),
                    MiniTaskSuggestion("Write tests, verify edge cases, and clean up", 20)
                )
            }
        ),
        DomainRule(
            keywords = listOf("fix", "repair", "car", "oil", "bike", "plumber", "paint", "yard", "mow", "laundry"),
            builder = { task ->
                listOf(
                    MiniTaskSuggestion("Inspect the issue and list tools or parts needed", 10),
                    MiniTaskSuggestion("Gather tools or order replacement parts", 15),
                    MiniTaskSuggestion("Complete the hands-on work for: $task", 30),
                    MiniTaskSuggestion("Test the result and clean up the work area", 10)
                )
            }
        ),
        DomainRule(
            keywords = listOf("workout", "gym", "run", "exercise", "meal", "cook", "diet", "health"),
            builder = { task ->
                listOf(
                    MiniTaskSuggestion("Pick the exact routine or recipe for: $task", 10),
                    MiniTaskSuggestion("Prep gear, ingredients, or space in advance", 15),
                    MiniTaskSuggestion("Complete the main session", 30),
                    MiniTaskSuggestion("Log progress and tidy up", 5)
                )
            }
        )
    )

    override suspend fun breakDownTask(title: String, deadline: LocalDate?): BreakdownResult {
        val cleanTitle = title.trim()
        val lower = cleanTitle.lowercase()
        val words = lower.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }.toSet()

        val matchedRule = domainRules.firstOrNull { rule ->
            rule.keywords.any { keyword -> keyword in words || lower.contains(keyword) }
        }

        val suggestions = if (matchedRule != null) {
            matchedRule.builder(cleanTitle)
        } else {
            listOf(
                MiniTaskSuggestion("Clarify what 'done' looks like for: $cleanTitle", 5),
                MiniTaskSuggestion("Gather any files, tools, or info needed", 10),
                MiniTaskSuggestion("Complete the main work step for: $cleanTitle", 25),
                MiniTaskSuggestion("Do a final review and wrap up loose ends", 10)
            )
        }

        return BreakdownResult(
            miniTasks = suggestions,
            source = BreakdownSource.ON_DEVICE
        )
    }
}

/**
 * Uses the Gemini generateContent REST API when an API key is configured,
 * and falls back gracefully to [OnDeviceTaskBreakdownService] when offline,
 * unconfigured, or on any network/parsing failure.
 */
class HybridTaskBreakdownService(
    private val apiKeyProvider: () -> String,
    private val modelProvider: () -> String = { DEFAULT_GEMINI_MODEL },
    private val fallbackService: TaskBreakdownService = OnDeviceTaskBreakdownService()
) : TaskBreakdownService {

    override suspend fun breakDownTask(title: String, deadline: LocalDate?): BreakdownResult {
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty()) {
            return fallbackService.breakDownTask(title, deadline)
        }

        return withContext(Dispatchers.IO) {
            try {
                val model = modelProvider().trim().ifEmpty { DEFAULT_GEMINI_MODEL }
                val suggestions = requestGeminiBreakdown(
                    apiKey = apiKey,
                    model = model,
                    title = title,
                    deadline = deadline
                )
                if (suggestions.isNotEmpty()) {
                    BreakdownResult(miniTasks = suggestions, source = BreakdownSource.GEMINI)
                } else {
                    fallbackService.breakDownTask(title, deadline)
                }
            } catch (_: Exception) {
                fallbackService.breakDownTask(title, deadline)
            }
        }
    }

    private fun requestGeminiBreakdown(
        apiKey: String,
        model: String,
        title: String,
        deadline: LocalDate?
    ): List<MiniTaskSuggestion> {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }

        val deadlineText = deadline?.toString() ?: "unspecified"
        val prompt = buildString {
            append("Break the following user to-do item into 3 to 5 small, concrete, actionable mini-tasks. ")
            append("Keep each mini-task concise (under 80 characters) and estimate realistic minutes (5 to 60). ")
            append("Return strictly valid JSON as an array of objects with keys \"title\" (string) and \"estimatedMinutes\" (integer). ")
            append("Task: \"").append(title).append("\". ")
            append("Deadline: ").append(deadlineText).append(".")
        }

        val requestBody = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.3)
                    put("responseMimeType", "application/json")
                }
            )
        }

        try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(requestBody.toString())
            }

            if (connection.responseCode !in 200..299) {
                return emptyList()
            }

            val responseText = BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                reader.readText()
            }

            return parseGeminiResponseJson(responseText)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"

        /**
         * Exposed for deterministic unit testing of Gemini JSON response parsing.
         */
        fun parseGeminiResponseJson(responseText: String): List<MiniTaskSuggestion> {
            val root = JSONObject(responseText)
            val candidates = root.optJSONArray("candidates") ?: return emptyList()
            if (candidates.length() == 0) return emptyList()

            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts")
                ?: return emptyList()
            if (parts.length() == 0) return emptyList()

            var rawText = parts.getJSONObject(0).optString("text", "").trim()
            if (rawText.startsWith("```")) {
                rawText = rawText
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
            }

            val jsonArray = if (rawText.startsWith("[")) {
                JSONArray(rawText)
            } else {
                val obj = JSONObject(rawText)
                obj.optJSONArray("miniTasks")
                    ?: obj.optJSONArray("tasks")
                    ?: obj.optJSONArray("steps")
                    ?: return emptyList()
            }

            val results = mutableListOf<MiniTaskSuggestion>()
            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.optJSONObject(i) ?: continue
                val stepTitle = item.optString("title", "").trim()
                if (stepTitle.isNotEmpty()) {
                    val mins = item.optInt("estimatedMinutes", 15).coerceIn(5, 240)
                    results.add(MiniTaskSuggestion(title = stepTitle, estimatedMinutes = mins))
                }
            }
            return results.take(6)
        }
    }
}
