/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import kotlin.random.Random

/** The chosen line and the state to persist after speaking it. */
data class Pick(val line: SassLine, val state: EngineState)

/**
 * The decision-maker. Given what happened, the current state and the settings, either
 * says nothing (null) or picks a line and the state that follows.
 *
 * Gates, in order: mute, pause, the pool's own switch, quiet hours (unless the trigger
 * is exempt), the global cooldown, then the pool cooldown. The manual button bypasses
 * every gate.
 *
 * Pure: no clocks, no storage, no Android. Deterministic for a given [random].
 */
class CompanionEngine(
    private val library: SassLibrary,
    private val random: Random = Random.Default,
) {
    fun next(state: EngineState, settings: Settings, event: TriggerEvent): Pick? {
        val pool = library.pool(event.kind.poolId) ?: return null
        if (pool.lines.isEmpty()) return null

        if (!event.kind.bypassesGates) {
            if (settings.muted) return null
            if (settings.isPausedAt(event.atMillis)) return null
            if (!settings.isPoolEnabled(pool.id)) return null
            if (!event.kind.exemptFromQuietHours && settings.isQuietAt(event.minuteOfDay)) return null
            if (event.atMillis - state.lastSpokenAt < settings.globalCooldownSeconds * 1000L) return null
            val lastPool = state.lastSpokenByPool[pool.id]
            val cooldownSeconds = settings.cooldownFor(pool.id, pool.cooldownSeconds)
            if (lastPool != null && event.atMillis - lastPool < cooldownSeconds * 1000L) return null
        }

        // The persona narrows the pool to one tone; every pool carries all four tones, and an
        // empty subset (a future pool that forgot one) falls back to the whole pool.
        val personaTone = settings.voice.persona.tone
        val eligible = if (personaTone == null) pool.lines else pool.lines.filter { it.tone == personaTone }
        val poolLines = eligible.ifEmpty { pool.lines }

        // no repeat until the pool is exhausted; then the cycle starts over
        val recent = state.recentByPool[pool.id].orEmpty()
        val fresh = poolLines.filter { it.id !in recent }
        val cycleReset = fresh.isEmpty()
        val candidates = if (cycleReset) poolLines else fresh
        val line = candidates[random.nextInt(candidates.size)]
        val newRecent = (if (cycleReset) emptyList() else recent) + line.id

        val updated = state.copy(
            recentByPool = state.recentByPool + (pool.id to newRecent),
            lastSpokenByPool = state.lastSpokenByPool + (pool.id to event.atMillis),
            lastSpokenAt = event.atMillis,
        )
        return Pick(line, updated)
    }
}
