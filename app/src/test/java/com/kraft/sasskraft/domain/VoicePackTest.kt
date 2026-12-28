/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class VoicePackTest {

    @Test
    fun one_female_voice_pack_owns_its_asset_dir() {
        val pack = VoicePack.entries.single()
        assertEquals(VoicePack.FEMALE, pack)
        assertEquals("female", pack.assetDir)
    }
}
