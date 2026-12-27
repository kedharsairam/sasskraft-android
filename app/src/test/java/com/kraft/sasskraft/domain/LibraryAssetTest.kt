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

    private val knownIds: Set<String> = pools.flatMap { pool ->
        pool.getValue("lines").jsonArray.map { it.jsonObject.getValue("id").jsonPrimitive.content }
    }.toSet()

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
                val textTe = obj["text_te"]?.jsonPrimitive?.content
                assertTrue(
                    "${obj.getValue("id").jsonPrimitive.content} has no Telugu text",
                    !textTe.isNullOrBlank(),
                )
                // Telugu script must actually be Telugu (U+0C00..U+0C7F), not English pasted in.
                assertTrue(
                    "${obj.getValue("id").jsonPrimitive.content} text_te is not in Telugu script",
                    textTe!!.any { it in '\u0C00'..'\u0C7F' },
                )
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
                "${pool.getValue("id")} needs 24 lines to stay fresh",
                lines.size >= 24,
            )
            assertTrue(pool.getValue("cooldownSeconds").jsonPrimitive.content.toInt() >= 0)
        }
    }

    @Test
    fun every_pool_carries_every_tone_equally() {
        // The persona filter narrows a pool to one tone; a tone with no lines would make
        // that persona silently fall back to the whole pool in that situation. Six lines per
        // tone keeps the four personas evenly balanced and rotation long enough to feel fresh.
        for (pool in pools) {
            val id = pool.getValue("id").jsonPrimitive.content
            val counts = pool.getValue("lines").jsonArray
                .map { it.jsonObject.getValue("tone").jsonPrimitive.content }
                .groupingBy { it }
                .eachCount()
            for (tone in Tone.entries) {
                assertEquals("$id has the wrong number of ${tone.name} lines", 6, counts[tone.name] ?: 0)
            }
        }
    }

    @Test
    fun every_line_has_a_rendered_clip_in_every_voice_pack() {
        val missing = mutableListOf<String>()
        for (pack in VoicePack.entries) {
            val dir = File(clipsDir, pack.assetDir)
            for (id in knownIds) {
                val clip = File(dir, "$id.ogg")
                if (!clip.isFile || clip.length() < MIN_CLIP_BYTES) missing += "${pack.name}:$id"
            }
        }
        assertTrue("lines without a bundled clip: $missing", missing.isEmpty())
    }

    @Test
    fun no_orphan_clips() {
        val orphans = mutableListOf<String>()
        for (entry in clipsDir.listFiles().orEmpty()) {
            if (entry.isDirectory) {
                assertTrue(
                    "unknown voice pack directory ${entry.name}",
                    VoicePack.entries.any { it.assetDir == entry.name },
                )
                continue
            }
            orphans += entry.name
        }
        for (pack in VoicePack.entries) {
            val dir = File(clipsDir, pack.assetDir)
            val files = dir.listFiles()?.filter { it.isFile }.orEmpty()
            assertEquals("${pack.name} should hold one clip per line", knownIds.size, files.size)
            for (file in files) {
                if (file.nameWithoutExtension !in knownIds || file.extension != "ogg") {
                    orphans += "${pack.assetDir}/${file.name}"
                }
            }
        }
        assertTrue("clips without a library line: $orphans", orphans.isEmpty())
    }

    private companion object {
        // Opus clips run ~20 kbps; even the shortest line lands near 3.5 KB.
        const val MIN_CLIP_BYTES = 2048L
    }
}
