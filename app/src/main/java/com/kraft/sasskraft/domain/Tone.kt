/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * How a line is meant to land.
 *
 * [pitch] and [rate] are the multipliers the voice engine applies on top of its base
 * voice — small, deliberate offsets so a deadpan and a cheeky line do not sound alike.
 * Kept in the domain so the mapping is testable and a future clip engine can use the
 * tone to pick takes.
 */
enum class Tone(val pitch: Float, val rate: Float) {
    DEADPAN(1.0f, 1.0f),
    CHEEKY(1.12f, 1.06f),
    WARM(0.94f, 0.92f),
    BLUNT(0.88f, 1.08f),
}
