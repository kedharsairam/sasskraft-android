/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/**
 * A group of lines for one situation, e.g. "battery_low" or "manual".
 *
 * [cooldownSeconds] is the minimum time between two lines from this pool.
 */
data class Pool(val id: String, val cooldownSeconds: Int, val lines: List<SassLine>)
