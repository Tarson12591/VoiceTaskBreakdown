package com.voicetaskbreakdown.app.domain.breakdown

import com.voicetaskbreakdown.app.domain.model.BreakdownSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TaskBreakdownServiceTest {

    @Test
    fun onDeviceServiceProducesActionableMiniTasksForDomainAndGenericGoals() = runTest {
        val service = OnDeviceTaskBreakdownService()

        val garage = service.breakDownTask("Clean the garage", LocalDate.of(2027, 1, 2))
        assertEquals(BreakdownSource.ON_DEVICE, garage.source)
        assertTrue(garage.miniTasks.size >= 3)
        assertTrue(garage.miniTasks.any { it.title.contains("trash", ignoreCase = true) })

        val generic = service.breakDownTask("Adopt a bonsai tree", LocalDate.of(2027, 2, 1))
        assertEquals(BreakdownSource.ON_DEVICE, generic.source)
        assertEquals(4, generic.miniTasks.size)
    }

    @Test
    fun hybridServiceFallsBackToOnDeviceWhenApiKeyBlank() = runTest {
        val hybrid = HybridTaskBreakdownService(apiKeyProvider = { "" })
        val result = hybrid.breakDownTask("Prepare Q1 presentation", LocalDate.of(2027, 1, 8))

        assertEquals(BreakdownSource.ON_DEVICE, result.source)
        assertTrue(result.miniTasks.size >= 3)
    }

    @Test
    fun parsesGeminiJsonResponseCleanly() {
        val rawResponse = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "[{\"title\":\"Outline slide deck\",\"estimatedMinutes\":15},{\"title\":\"Add charts\",\"estimatedMinutes\":25}]"
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val parsed = HybridTaskBreakdownService.parseGeminiResponseJson(rawResponse)
        assertEquals(2, parsed.size)
        assertEquals("Outline slide deck", parsed[0].title)
        assertEquals(15, parsed[0].estimatedMinutes)
        assertEquals("Add charts", parsed[1].title)
        assertEquals(25, parsed[1].estimatedMinutes)
    }
}
