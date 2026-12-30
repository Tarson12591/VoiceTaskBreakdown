package com.voicetaskbreakdown.app.domain.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class SpokenTodoParserTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 30)

    @Test
    fun splitsMultiItemSpokenListAndExtractsDeadlinesPerItem() {
        val utterance = "I need to clean the garage by Saturday, renew my driver's license, and plan Mom's birthday party by January 15"
        val items = SpokenTodoParser.parseUtterance(utterance, today)

        assertEquals(3, items.size)

        assertEquals("Clean the garage", items[0].title)
        assertEquals(LocalDate.of(2027, 1, 2), items[0].deadline)

        assertEquals("Renew my driver's license", items[1].title)
        assertNull(items[1].deadline)

        assertEquals("Plan Mom's birthday party", items[2].title)
        assertEquals(LocalDate.of(2027, 1, 15), items[2].deadline)
    }

    @Test
    fun splitsNumberedAndMultilineLists() {
        val utterance = "1. Buy groceries tomorrow 2. Study for biology exam in 5 days 3. Fix kitchen sink"
        val items = SpokenTodoParser.parseUtterance(utterance, today)

        assertEquals(3, items.size)
        assertEquals("Buy groceries", items[0].title)
        assertEquals(LocalDate.of(2026, 12, 31), items[0].deadline)
        assertEquals("Study for biology exam", items[1].title)
        assertEquals(LocalDate.of(2027, 1, 4), items[1].deadline)
        assertEquals("Fix kitchen sink", items[2].title)
        assertNull(items[2].deadline)
    }

    @Test
    fun preservesDatesWithCommasAndCompoundPhrases() {
        val utterance = "Prepare tax documents by April 15, 2027"
        val items = SpokenTodoParser.parseUtterance(utterance, today)

        assertEquals(1, items.size)
        assertEquals("Prepare tax documents", items[0].title)
        assertEquals(LocalDate.of(2027, 4, 15), items[0].deadline)
    }
}
