/*
 * SPDX-License-Identifier: MIT
 * Copyright (c) 2026 Kedhar Sairam
 */
package com.kraft.sasskraft.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.kraft.sasskraft.ui.theme.SassMetrics
import com.kraft.ui.motion.rememberReduceMotion

/** Every destination in the app. Each tab keeps one level of pushed detail pages. */
internal enum class Page {
    NOW, HISTORY,
    TRIGGERS, BATTERY, CONNECTIONS, SCREEN_UNLOCK, SCHEDULE, STORAGE, SENSORS, DEVICE,
    VOICE, PERSONA, SYSTEM_VOICE,
    SETTINGS, ABOUT,
}

private val Page.tab: SassTab
    get() = when (this) {
        Page.NOW, Page.HISTORY -> SassTab.NOW
        Page.TRIGGERS, Page.BATTERY, Page.CONNECTIONS, Page.SCREEN_UNLOCK, Page.SCHEDULE, Page.STORAGE,
        Page.SENSORS, Page.DEVICE -> SassTab.TRIGGERS
        Page.VOICE, Page.PERSONA, Page.SYSTEM_VOICE -> SassTab.VOICE
        Page.SETTINGS, Page.ABOUT -> SassTab.SETTINGS
    }

private val SassTab.root: Page
    get() = when (this) {
        SassTab.NOW -> Page.NOW
        SassTab.TRIGGERS -> Page.TRIGGERS
        SassTab.VOICE -> Page.VOICE
        SassTab.SETTINGS -> Page.SETTINGS
    }

/** 0 on a tab root, 1 on a pushed detail page — drives the push/pop transition direction. */
private val Page.depth: Int
    get() = if (this == tab.root) 0 else 1

/**
 * Four tabs — Now, Triggers, Voice, Settings — over a system back stack that pops a detail
 * page to its tab root and, on a root, leaves the app. Pushes slide in from the trailing
 * edge and pops slide back out; tab switches cross-fade. Reduce Motion collapses all of it
 * to a short fade.
 */
@Composable
fun MainScreen(
    state: UiState,
    actions: MainActions,
    modifier: Modifier = Modifier,
) {
    var page by rememberSaveable { mutableStateOf(Page.NOW) }
    val reduceMotion = rememberReduceMotion()
    BackHandler(enabled = page != page.tab.root) { page = page.tab.root }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            SassTabBar(current = page.tab, onSelect = { page = it.root })
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedContent(
                modifier = Modifier
                    .widthIn(max = SassMetrics.ContentMaxWidth)
                    .fillMaxSize(),
                targetState = page,
                transitionSpec = {
                    when {
                        reduceMotion -> fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                        targetState.depth > initialState.depth ->
                            (slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(180))) togetherWith
                                fadeOut(tween(140))
                        targetState.depth < initialState.depth ->
                            fadeIn(tween(180)) togetherWith
                                (slideOutHorizontally(tween(260)) { it / 4 } + fadeOut(tween(140)))
                        else -> fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                    }
                },
                label = "page",
            ) { current ->
                when (current) {
                    Page.NOW -> NowScreen(
                        state = state,
                        actions = actions,
                        onOpenHistory = { page = Page.HISTORY },
                    )
                    Page.HISTORY -> HistoryScreen(
                        state = state,
                        actions = actions,
                        onBack = { page = Page.NOW },
                    )
                    Page.TRIGGERS -> TriggersScreen(
                        state = state,
                        actions = actions,
                        onOpenCategory = { page = it },
                    )
                    Page.BATTERY -> BatteryScreen(
                        state = state,
                        actions = actions,
                        onBack = { page = Page.TRIGGERS },
                    )
                    Page.CONNECTIONS -> ConnectionsScreen(
                        state = state,
                        actions = actions,
                        onBack = { page = Page.TRIGGERS },
                    )
                    Page.SCREEN_UNLOCK -> ScreenUnlockScreen(
                        state = state,
                        actions = actions,
                        onBack = { page = Page.TRIGGERS },
                    )
                    Page.SCHEDULE -> ScheduleScreen(
                        state = state,
                        actions = actions,
                        onBack = { page = Page.TRIGGERS },
                    )
                    Page.STORAGE -> StorageScreen(
                        state = state,
                        actions = actions,
                        onBack = { page = Page.TRIGGERS },
                    )
                    Page.SENSORS -> SensorsScreen(
                        state = state,
                        actions = actions,
                        onBack = { page = Page.TRIGGERS },
                    )
                    Page.DEVICE -> DeviceScreen(
                        state = state,
                        actions = actions,
                        onBack = { page = Page.TRIGGERS },
                    )
                    Page.VOICE -> VoiceScreen(
                        state = state,
                        actions = actions,
                        onOpenPersona = { page = Page.PERSONA },
                        onOpenSystemVoice = { page = Page.SYSTEM_VOICE },
                    )
                    Page.PERSONA -> PersonaScreen(
                        state = state,
                        actions = actions,
                        onBack = { page = Page.VOICE },
                    )
                    Page.SYSTEM_VOICE -> SystemVoiceScreen(
                        state = state,
                        actions = actions,
                        onBack = { page = Page.VOICE },
                    )
                    Page.SETTINGS -> SettingsScreen(
                        state = state,
                        actions = actions,
                        onOpenAbout = { page = Page.ABOUT },
                    )
                    Page.ABOUT -> AboutScreen(onBack = { page = Page.SETTINGS })
                }
            }
        }
    }
}
