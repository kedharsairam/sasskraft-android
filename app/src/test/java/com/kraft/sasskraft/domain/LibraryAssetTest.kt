/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Guards the bundled assets that the app loads at runtime. */
class LibraryAssetTest {

    private val root = Json.parseToJsonElement(
        File("src/main/assets/sass_library.json").readText()
    ).jsonObject

    private val pools = root.getValue("pools").jsonArray.map { it.jsonObject }
    private val clipsDir = File("src/main/assets/clips")

    @Test
    fun every_trigger_kind_has_a_pool() {
        for (kind in TriggerKind.entries) {
            val pool = pools.firstOrNull { it.getValue("id").jsonPrimitive.content == kind.poolId }
            assertNotNull("missing pool for ${kind.name} (${kind.poolId})", pool)
        }
    }

    @Test
    fun every_pool_has_lines_and_every_line_is_valid() {
        val allIds = mutableListOf<String>()
        for (pool in pools) {
            val lines = pool.getValue("lines").jsonArray
            assertTrue("${pool.getValue("id")} is empty", lines.isNotEmpty())
            for (line in lines) {
                val obj = line.jsonObject
                allIds += obj.getValue("id").jsonPrimitive.content
                assertTrue(obj.getValue("text").jsonPrimitive.content.isNotBlank())
                val tone = obj.getValue("tone").jsonPrimitive.content
                assertTrue("unknown tone $tone", Tone.entries.any { it.name == tone })
            }
        }
        assertEquals("line ids must be unique", allIds.size, allIds.toSet().size)
    }

    @Test
    fun pools_are_large_enough_to_rotate() {
        for (pool in pools) {
            val lines = pool.getValue("lines").jsonArray
            assertTrue(
                "${pool.getValue("id")} needs at least 12 lines to stay fresh",
                lines.size >= 12,
            )
            assertTrue(pool.getValue("cooldownSeconds").jsonPrimitive.content.toInt() >= 0)
        }
    }

    @Test
    fun every_line_has_a_rendered_clip() {
        val missing = mutableListOf<String>()
        for (pool in pools) {
            for (line in pool.getValue("lines").jsonArray) {
                val id = line.jsonObject.getValue("id").jsonPrimitive.content
                val clip = File(clipsDir, "$id.ogg")
                if (!clip.isFile || clip.length() < 1024L) missing += id
            }
        }
        assertTrue("lines without a bundled clip: $missing", missing.isEmpty())
    }

    @Test
    fun no_orphan_clips() {
        val known = pools.flatMap { pool ->
            pool.getValue("lines").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content }
        }.toSet()
        val orphans = clipsDir.listFiles()
            ?.map { it.nameWithoutExtension }
            ?.filter { it !in known }
            .orEmpty()
        assertTrue("clips without a library line: $orphans", orphans.isEmpty())
    }
}
