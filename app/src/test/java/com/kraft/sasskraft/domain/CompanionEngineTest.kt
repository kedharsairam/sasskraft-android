/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CompanionEngineTest {

    private fun line(id: String) = SassLine(id = id, text = "line $id", tone = Tone.DEADPAN)

    private val library = SassLibrary(
        version = 1,
        pools = mapOf(
            "battery_low" to Pool("battery_low", cooldownSeconds = 1800, lines = listOf(line("a"), line("b"), line("c"))),
            "charging_started" to Pool("charging_started", cooldownSeconds = 900, lines = listOf(line("d"), line("e"))),
            "manual" to Pool("manual", cooldownSeconds = 0, lines = listOf(line("m1"), line("m2"))),
            "morning" to Pool("morning", cooldownSeconds = 36000, lines = listOf(line("g1"), line("g2"))),
            "late_night" to Pool("late_night", cooldownSeconds = 14400, lines = listOf(line("l1"), line("l2"))),
            "unlock" to Pool("unlock", cooldownSeconds = 14400, lines = listOf(line("u1"), line("u2"))),
            "idle" to Pool("idle", cooldownSeconds = 14400, lines = listOf(line("i1"), line("i2"))),
        ),
    )

    private val engine = CompanionEngine(library, Random(7))
    private val noon = 12 * 60

    private fun event(kind: TriggerKind, atSec: Long, minute: Int = noon) =
        TriggerEvent(kind = kind, atMillis = atSec * 1000L, minuteOfDay = minute)

    @Test
    fun muted_says_nothing() {
        val pick = engine.next(EngineState(), Settings(muted = true), event(TriggerKind.BATTERY_LOW, 1000))
        assertNull(pick)
    }

    @Test
    fun quiet_hours_say_nothing() {
        val pick = engine.next(EngineState(), Settings(), event(TriggerKind.BATTERY_LOW, 1000, minute = 23 * 60))
        assertNull(pick)
    }

    @Test
    fun global_cooldown_blocks_second_pool() {
        val first = engine.next(EngineState(), Settings(), event(TriggerKind.BATTERY_LOW, 1000))
        assertNotNull(first)
        val second = engine.next(first!!.state, Settings(), event(TriggerKind.CHARGING_STARTED, 1060))
        assertNull(second)
    }

    @Test
    fun pool_cooldown_blocks_same_pool_even_past_global() {
        val first = engine.next(EngineState(), Settings(), event(TriggerKind.BATTERY_LOW, 1000))
        assertNotNull(first)
        val second = engine.next(first!!.state, Settings(), event(TriggerKind.BATTERY_LOW, 1300))
        assertNull(second)
    }

    @Test
    fun no_repeat_until_pool_is_exhausted() {
        var state = EngineState()
        val seen = mutableListOf<String>()
        var at = 1000L
        repeat(3) {
            val pick = engine.next(state, Settings(), event(TriggerKind.BATTERY_LOW, at))!!
            seen += pick.line.id
            state = pick.state
            at += 3600
        }
        assertEquals(3, seen.toSet().size)
        assertTrue(seen.all { it in setOf("a", "b", "c") })
        // the 4th pick starts a new cycle and may repeat, but must be a valid line
        val fourth = engine.next(state, Settings(), event(TriggerKind.BATTERY_LOW, at))!!
        assertTrue(fourth.line.id in setOf("a", "b", "c"))
        assertEquals(listOf(fourth.line.id), fourth.state.recentByPool["battery_low"])
    }

    @Test
    fun manual_bypasses_mute_and_quiet_hours() {
        val settings = Settings(muted = true, quietHoursEnabled = true, quietStartMinuteOfDay = 22 * 60, quietEndMinuteOfDay = 7 * 60)
        val pick = engine.next(EngineState(), settings, event(TriggerKind.MANUAL, 1000, minute = 2 * 60))
        assertNotNull(pick)
        assertTrue(pick!!.line.id.startsWith("m"))
    }

    @Test
    fun unknown_pool_says_nothing() {
        val pick = engine.next(EngineState(), Settings(), event(TriggerKind.BATTERY_FULL, 1000))
        assertNull(pick)
    }

    @Test
    fun state_remembers_last_spoken_time_and_pool() {
        val pick = engine.next(EngineState(), Settings(), event(TriggerKind.BATTERY_LOW, 5000))!!
        assertEquals(5_000_000L, pick.state.lastSpokenAt)
        assertEquals(5_000_000L, pick.state.lastSpokenByPool["battery_low"])
        assertEquals(1, pick.state.recentByPool["battery_low"]?.size)
    }

    @Test
    fun late_night_ignores_quiet_hours() {
        val pick = engine.next(EngineState(), Settings(), event(TriggerKind.LATE_NIGHT, 1000, minute = 23 * 60 + 30))
        assertNotNull(pick)
        assertTrue(pick!!.line.id.startsWith("l"))
    }

    @Test
    fun late_night_still_respects_mute() {
        val pick = engine.next(
            EngineState(),
            Settings(muted = true),
            event(TriggerKind.LATE_NIGHT, 1000, minute = 23 * 60 + 30),
        )
        assertNull(pick)
    }

    @Test
    fun late_night_still_respects_cooldowns() {
        val first = engine.next(EngineState(), Settings(), event(TriggerKind.LATE_NIGHT, 1000, minute = 23 * 60 + 30))
        assertNotNull(first)
        val second = engine.next(first!!.state, Settings(), event(TriggerKind.LATE_NIGHT, 1000 + 300, minute = 0))
        assertNull(second)
    }

    @Test
    fun plain_unlock_is_silent_in_quiet_hours() {
        val pick = engine.next(EngineState(), Settings(), event(TriggerKind.UNLOCK, 1000, minute = 23 * 60 + 30))
        assertNull(pick)
    }

    @Test
    fun morning_unlock_speaks_after_quiet_hours() {
        val pick = engine.next(EngineState(), Settings(), event(TriggerKind.MORNING, 1000, minute = 7 * 60 + 15))
        assertNotNull(pick)
        assertTrue(pick!!.line.id.startsWith("g"))
    }

    @Test
    fun idle_screen_off_speaks_during_the_day() {
        val pick = engine.next(EngineState(), Settings(), event(TriggerKind.IDLE, 1000, minute = 14 * 60))
        assertNotNull(pick)
        assertTrue(pick!!.line.id.startsWith("i"))
    }
}
