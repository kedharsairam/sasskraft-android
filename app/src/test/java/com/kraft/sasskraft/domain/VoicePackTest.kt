/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class VoicePackTest {

    @Test
    fun every_voice_pack_has_a_unique_asset_dir() {
        assertEquals(4, VoicePack.entries.size)
        assertEquals(
            VoicePack.entries.size,
            VoicePack.entries.map { it.assetDir }.toSet().size,
        )
    }
}
