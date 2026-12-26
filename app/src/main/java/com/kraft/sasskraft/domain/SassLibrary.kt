/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

/** The whole content set: pools keyed by id, plus a schema version for future migrations. */
data class SassLibrary(val version: Int, val pools: Map<String, Pool>) {
    fun pool(id: String): Pool? = pools[id]
}
