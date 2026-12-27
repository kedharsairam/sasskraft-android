/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryTest {

    private fun entry(second: Long) = HistoryEntry(
        atMillis = second * 1000L,
        kind = TriggerKind.BATTERY_LOW,
        lineId = "line_$second",
        text = "line $second",
    )

    @Test
    fun new_entry_goes_first() {
        val existing = listOf(entry(1), entry(2))
        val updated = withHistoryEntry(existing, entry(3))
        assertEquals(listOf("line_3", "line_1", "line_2"), updated.map { it.lineId })
    }

    @Test
    fun history_is_capped_and_drops_the_oldest() {
        var entries = emptyList<HistoryEntry>()
        for (i in 1..(MAX_HISTORY_ENTRIES + 5)) {
            entries = withHistoryEntry(entries, entry(i.toLong()))
        }
        assertEquals(MAX_HISTORY_ENTRIES, entries.size)
        assertEquals("line_${MAX_HISTORY_ENTRIES + 5}", entries.first().lineId)
        assertEquals("line_6", entries.last().lineId)
    }

    @Test
    fun existing_list_is_not_modified() {
        val existing = mutableListOf(entry(1))
        withHistoryEntry(existing, entry(2))
        assertEquals(1, existing.size)
    }
}
