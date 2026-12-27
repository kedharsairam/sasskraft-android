/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/** One line that was spoken, kept for the in-app history card. */
data class HistoryEntry(
    val atMillis: Long,
    val kind: TriggerKind,
    val lineId: String,
    val text: String,
)

/** How many entries the history keeps before the oldest drop off. */
const val MAX_HISTORY_ENTRIES = 50

/** Prepends [entry] and keeps the newest [MAX_HISTORY_ENTRIES]. Pure, so it is tested. */
fun withHistoryEntry(existing: List<HistoryEntry>, entry: HistoryEntry): List<HistoryEntry> =
    (listOf(entry) + existing).take(MAX_HISTORY_ENTRIES)
