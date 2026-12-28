/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * One sassy line.
 *
 * [id] is stable and unique across the library — it is the key the selector remembers
 * and the filename a pre-rendered clip uses, so it never changes once shipped.
 */
data class SassLine(
    val id: String,
    val text: String,
    val tone: Tone,
)
