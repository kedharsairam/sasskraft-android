/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the manifest's privacy promise: an offline app with no way to open a network
 * connection, and no permissions beyond the seven the product actually uses.
 */
class ManifestTest {

    private val manifest = File("src/main/AndroidManifest.xml").readText()
    private val permissions = Regex("""<uses-permission\s+android:name="([^"]+)"""")
        .findAll(manifest)
        .map { it.groupValues[1] }
        .toList()

    @Test
    fun manifest_never_asks_for_internet_or_network_access() {
        // Comments may mention INTERNET; only real uses-permission elements count.
        assertFalse(permissions.any { it.endsWith(".INTERNET") })
        assertFalse(permissions.any { it.contains("INTERNET") })
    }

    @Test
    fun manifest_declares_exactly_the_seven_approved_permissions() {
        val approved = setOf(
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK",
            "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
            "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
            "android.permission.RECEIVE_BOOT_COMPLETED",
            "android.permission.ACCESS_NETWORK_STATE",
        )
        assertEquals(approved, permissions.toSet())
        assertEquals("no duplicate permission declarations", approved.size, permissions.size)
    }

    @Test
    fun network_state_permission_has_a_justification_comment_above_it() {
        val match = Regex(
            """<!--([\s\S]*?)-->\s*<uses-permission\s+android:name="android\.permission\.ACCESS_NETWORK_STATE"""",
        ).find(manifest)
        assertNotNull("ACCESS_NETWORK_STATE is missing its justification comment", match)
        assertTrue(
            "the comment should explain why the permission is not network access",
            match!!.groupValues[1].contains("INTERNET"),
        )
    }
}
