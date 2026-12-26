/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * What the engine remembers between triggers:
 * - [recentByPool]: line ids already used in the current cycle (no repeat until the pool cycles)
 * - [lastSpokenByPool]: last time each pool spoke (per-pool cooldown)
 * - [lastSpokenAt]: last time anything was said (global cooldown)
 */
data class EngineState(
    val recentByPool: Map<String, List<String>> = emptyMap(),
    val lastSpokenByPool: Map<String, Long> = emptyMap(),
    val lastSpokenAt: Long = 0L,
)
