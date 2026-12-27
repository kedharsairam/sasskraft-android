/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.data

import android.content.res.AssetManager
import com.kraft.core.AppError
import com.kraft.core.KraftResult
import com.kraft.sasskraft.domain.Pool
import com.kraft.sasskraft.domain.SassLibrary
import com.kraft.sasskraft.domain.SassLine
import com.kraft.sasskraft.domain.Tone
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class LibraryDto(
    val version: Int = 1,
    val pools: List<PoolDto> = emptyList(),
)

@Serializable
private data class PoolDto(
    val id: String,
    val cooldownSeconds: Int = 600,
    val lines: List<LineDto> = emptyList(),
)

@Serializable
private data class LineDto(
    val id: String,
    val text: String,
    val tone: String = "DEADPAN",
    @SerialName("text_te") val textTe: String? = null,
)

/** Reads the bundled line library from assets and maps the wire format to the domain. */
class LibraryLoader(
    private val assets: AssetManager,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    fun load(): KraftResult<SassLibrary> {
        return try {
            val raw = assets.open(ASSET).bufferedReader().use { it.readText() }
            val dto = json.decodeFromString<LibraryDto>(raw)
            val pools = dto.pools.mapNotNull { p ->
                val lines = p.lines.mapNotNull { l ->
                    val tone = Tone.entries.firstOrNull { it.name.equals(l.tone, ignoreCase = true) }
                        ?: return@mapNotNull null
                    SassLine(id = l.id, text = l.text, tone = tone, textTe = l.textTe)
                }
                if (lines.isEmpty()) null else Pool(id = p.id, cooldownSeconds = p.cooldownSeconds, lines = lines)
            }.associateBy { it.id }
            KraftResult.Success(SassLibrary(dto.version, pools))
        } catch (e: Exception) {
            KraftResult.Failure(AppError.Unknown(throwable = e, message = "could not read $ASSET"))
        }
    }

    companion object {
        const val ASSET = "sass_library.json"
    }
}
