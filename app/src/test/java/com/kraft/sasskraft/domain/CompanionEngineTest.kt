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

    private fun line(id: String, tone: Tone = Tone.DEADPAN) =
        SassLine(id = id, text = "line $id", tone = tone)

    private val library = SassLibrary(
        version = 1,
        pools = mapOf(
            "battery_low" to Pool("battery_low", cooldownSeconds = 1800, lines = listOf(line("a"), line("b"), line("c"))),
            "charging_started" to Pool("charging_started", cooldownSeconds = 900, lines = listOf(line("d"), line("e"))),
            "battery_hot" to Pool("battery_hot", cooldownSeconds = 1800, lines = listOf(line("h1"), line("h2"))),
            "charging_stopped" to Pool("charging_stopped", cooldownSeconds = 900, lines = listOf(line("p1"), line("p2"))),
            "headset_plugged" to Pool("headset_plugged", cooldownSeconds = 300, lines = listOf(line("hp1"), line("hp2"))),
            "headset_unplugged" to Pool("headset_unplugged", cooldownSeconds = 300, lines = listOf(line("hu1"), line("hu2"))),
            "manual" to Pool("manual", cooldownSeconds = 0, lines = listOf(line("m1"), line("m2"))),
            "morning" to Pool("morning", cooldownSeconds = 36000, lines = listOf(line("g1"), line("g2"))),
            "late_night" to Pool("late_night", cooldownSeconds = 14400, lines = listOf(line("l1"), line("l2"))),
            "unlock" to Pool("unlock", cooldownSeconds = 14400, lines = listOf(line("u1"), line("u2"))),
            "idle" to Pool("idle", cooldownSeconds = 14400, lines = listOf(line("i1"), line("i2"))),
            "scheduled_morning" to Pool("scheduled_morning", cooldownSeconds = 36000, lines = listOf(line("sm1"), line("sm2"))),
            "scheduled_night" to Pool("scheduled_night", cooldownSeconds = 36000, lines = listOf(line("sn1"), line("sn2"))),
            "battery_critical" to Pool("battery_critical", cooldownSeconds = 300, lines = listOf(line("bc1"), line("bc2"))),
            "storage_low" to Pool("storage_low", cooldownSeconds = 3600, lines = listOf(line("sl1"), line("sl2"))),
            "wifi_connected" to Pool("wifi_connected", cooldownSeconds = 900, lines = listOf(line("wc1"), line("wc2"))),
            "wifi_disconnected" to Pool("wifi_disconnected", cooldownSeconds = 900, lines = listOf(line("wd1"), line("wd2"))),
            "bluetooth_connected" to Pool("bluetooth_connected", cooldownSeconds = 300, lines = listOf(line("bt1"), line("bt2"))),
            "bluetooth_disconnected" to Pool("bluetooth_disconnected", cooldownSeconds = 300, lines = listOf(line("bd1"), line("bd2"))),
            "screen_on_late" to Pool("screen_on_late", cooldownSeconds = 14400, lines = listOf(line("so1"), line("so2"))),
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
    fun persisted_global_cooldown_setting_is_honoured() {
        val settings = Settings(globalCooldownSeconds = 300)
        val first = engine.next(EngineState(), settings, event(TriggerKind.BATTERY_LOW, 1000))!!
        assertNull(engine.next(first.state, settings, event(TriggerKind.CHARGING_STARTED, 1200)))
        assertNotNull(engine.next(first.state, settings, event(TriggerKind.CHARGING_STARTED, 1300)))
    }

    @Test
    fun pool_cooldown_blocks_same_pool_even_past_global() {
        val first = engine.next(EngineState(), Settings(), event(TriggerKind.BATTERY_LOW, 1000))
        assertNotNull(first)
        val second = engine.next(first!!.state, Settings(), event(TriggerKind.BATTERY_LOW, 1300))
        assertNull(second)
    }

    @Test
    fun paused_says_nothing_for_automatic_triggers() {
        val paused = Settings(pausedUntilMillis = 2_000_000L) // until t=2000s
        assertNull(engine.next(EngineState(), paused, event(TriggerKind.BATTERY_LOW, 1000)))
        assertNotNull(engine.next(EngineState(), paused, event(TriggerKind.BATTERY_LOW, 2000)))
    }

    @Test
    fun manual_bypasses_pause() {
        val paused = Settings(pausedUntilMillis = 9_999_000L)
        val pick = engine.next(EngineState(), paused, event(TriggerKind.MANUAL, 1000))
        assertNotNull(pick)
        assertTrue(pick!!.line.id.startsWith("m"))
    }

    @Test
    fun disabled_pool_says_nothing_until_switched_back_on() {
        val settings = Settings(disabledPools = setOf("battery_low"))
        assertNull(engine.next(EngineState(), settings, event(TriggerKind.BATTERY_LOW, 1000)))
        val enabled = settings.copy(disabledPools = emptySet())
        assertNotNull(engine.next(EngineState(), enabled, event(TriggerKind.BATTERY_LOW, 1000)))
    }

    @Test
    fun disabled_pool_does_not_bypass_its_switch_via_late_night() {
        val settings = Settings(disabledPools = setOf("late_night"))
        assertNull(engine.next(EngineState(), settings, event(TriggerKind.LATE_NIGHT, 1000, minute = 23 * 60 + 30)))
    }

    @Test
    fun battery_hot_pool_speaks() {
        val pick = engine.next(EngineState(), Settings(), event(TriggerKind.BATTERY_HOT, 1000))
        assertNotNull(pick)
        assertTrue(pick!!.line.id.startsWith("h"))
    }

    @Test
    fun charging_stopped_pool_speaks() {
        val pick = engine.next(EngineState(), Settings(), event(TriggerKind.CHARGING_STOPPED, 1000))
        assertNotNull(pick)
        assertTrue(pick!!.line.id.startsWith("p"))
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

    @Test
    fun scheduled_morning_respects_quiet_hours() {
        assertNull(
            engine.next(EngineState(), Settings(), event(TriggerKind.SCHEDULED_MORNING, 1000, minute = 23 * 60))
        )
        val pick = engine.next(EngineState(), Settings(), event(TriggerKind.SCHEDULED_MORNING, 1000, minute = 8 * 60))
        assertNotNull(pick)
        assertTrue(pick!!.line.id.startsWith("sm"))
    }

    @Test
    fun scheduled_night_ignores_quiet_hours_but_not_mute() {
        val pick = engine.next(
            EngineState(),
            Settings(),
            event(TriggerKind.SCHEDULED_NIGHT, 1000, minute = 23 * 60 + 30),
        )
        assertNotNull(pick)
        assertTrue(pick!!.line.id.startsWith("sn"))
        assertNull(
            engine.next(
                EngineState(),
                Settings(muted = true),
                event(TriggerKind.SCHEDULED_NIGHT, 1000, minute = 23 * 60 + 30),
            )
        )
    }

    @Test
    fun headset_edges_speak_from_their_own_pools() {
        val plugged = engine.next(EngineState(), Settings(), event(TriggerKind.HEADSET_PLUGGED, 1000))!!
        assertTrue(plugged.line.id.startsWith("hp"))
        val unplugged = engine.next(
            plugged.state,
            Settings(),
            event(TriggerKind.HEADSET_UNPLUGGED, 1300),
        )!!
        assertTrue(unplugged.line.id.startsWith("hu"))
    }

    @Test
    fun persona_keeps_only_its_tone() {
        val toneLibrary = SassLibrary(
            version = 1,
            pools = mapOf(
                "manual" to Pool(
                    "manual",
                    cooldownSeconds = 0,
                    lines = listOf(
                        line("m_deadpan", Tone.DEADPAN),
                        line("m_cheeky", Tone.CHEEKY),
                        line("m_warm", Tone.WARM),
                        line("m_blunt", Tone.BLUNT),
                    ),
                ),
            ),
        )
        val toneEngine = CompanionEngine(toneLibrary, Random(1))
        val settings = Settings(voice = VoiceProfile(persona = Persona.WARM))
        var state = EngineState()
        val seen = mutableListOf<String>()
        var at = 1000L
        repeat(4) {
            val pick = toneEngine.next(state, settings, event(TriggerKind.MANUAL, at))!!
            seen += pick.line.id
            state = pick.state
            at += 10
        }
        assertEquals(setOf("m_warm"), seen.toSet())
    }

    @Test
    fun balanced_persona_keeps_every_tone() {
        val toneLibrary = SassLibrary(
            version = 1,
            pools = mapOf(
                "manual" to Pool(
                    "manual",
                    cooldownSeconds = 0,
                    lines = listOf(
                        line("m_deadpan", Tone.DEADPAN),
                        line("m_cheeky", Tone.CHEEKY),
                        line("m_warm", Tone.WARM),
                        line("m_blunt", Tone.BLUNT),
                    ),
                ),
            ),
        )
        val toneEngine = CompanionEngine(toneLibrary, Random(1))
        var state = EngineState()
        val seen = mutableListOf<String>()
        var at = 1000L
        repeat(4) {
            val pick = toneEngine.next(state, Settings(), event(TriggerKind.MANUAL, at))!!
            seen += pick.line.id
            state = pick.state
            at += 10
        }
        assertEquals(4, seen.toSet().size)
    }

    @Test
    fun persona_with_no_matching_tone_falls_back_to_the_whole_pool() {
        val onlyDeadpan = SassLibrary(
            version = 1,
            pools = mapOf("manual" to Pool("manual", 0, listOf(line("d1"), line("d2")))),
        )
        val toneEngine = CompanionEngine(onlyDeadpan, Random(1))
        val settings = Settings(voice = VoiceProfile(persona = Persona.CHEEKY))
        val pick = toneEngine.next(EngineState(), settings, event(TriggerKind.MANUAL, 1000))
        assertNotNull(pick)
    }

    @Test
    fun pool_cooldown_override_replaces_the_library_default() {
        // battery_low ships with 1800 s; the user lowered it to 60 s.
        val settings = Settings(
            globalCooldownSeconds = 0,
            poolCooldownSeconds = mapOf("battery_low" to 60),
        )
        val first = engine.next(EngineState(), settings, event(TriggerKind.BATTERY_LOW, 1000))!!
        assertNull(engine.next(first.state, settings, event(TriggerKind.BATTERY_LOW, 1030)))
        assertNotNull(engine.next(first.state, settings, event(TriggerKind.BATTERY_LOW, 1061)))
    }

    @Test
    fun pool_cooldown_override_of_zero_disables_the_pool_cooldown() {
        val settings = Settings(
            globalCooldownSeconds = 0,
            poolCooldownSeconds = mapOf("battery_low" to 0),
        )
        val first = engine.next(EngineState(), settings, event(TriggerKind.BATTERY_LOW, 1000))!!
        assertNotNull(engine.next(first.state, settings, event(TriggerKind.BATTERY_LOW, 1001)))
    }

    @Test
    fun screen_on_late_ignores_quiet_hours() {
        val pick = engine.next(
            EngineState(),
            Settings(),
            event(TriggerKind.SCREEN_ON_LATE, 1000, minute = 23 * 60 + 45),
        )
        assertNotNull(pick)
    }

    @Test
    fun screen_on_late_still_respects_mute() {
        val pick = engine.next(
            EngineState(),
            Settings(muted = true),
            event(TriggerKind.SCREEN_ON_LATE, 1000, minute = 23 * 60 + 45),
        )
        assertNull(pick)
    }

    @Test
    fun new_trigger_pools_speak_from_their_own_pool() {
        for (kind in listOf(
            TriggerKind.BATTERY_CRITICAL,
            TriggerKind.STORAGE_LOW,
            TriggerKind.WIFI_CONNECTED,
            TriggerKind.WIFI_DISCONNECTED,
            TriggerKind.BLUETOOTH_CONNECTED,
            TriggerKind.BLUETOOTH_DISCONNECTED,
        )) {
            val pick = engine.next(EngineState(), Settings(), event(kind, 1000))
            assertNotNull("${kind.name} should speak", pick)
            val pool = library.pool(kind.poolId)!!
            assertTrue("${kind.name} should speak from ${kind.poolId}", pool.lines.any { it.id == pick!!.line.id })
        }
    }
}
