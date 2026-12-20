package com.metrolist.android

import androidx.compose.runtime.staticCompositionLocalOf

internal val LocalStartupPresentation = staticCompositionLocalOf<StartupPresentation?> { null }

internal class StartupPresentation(
    private val startedAtMs: Long,
) {
    var contentLaidOut = false
    var homeRequired = false
    var homeLaidOut = false
    var homeCacheReady = false
    var avatarReady = true

    fun keepSplash(
        nowMs: Long,
        startupReady: Boolean,
        recovering: Boolean,
        restoringBackup: Boolean,
    ): Boolean {
        if (recovering || restoringBackup) return false
        // Oud: never trap the user on the splash if a startup step stalls.
        if (nowMs - startedAtMs > SPLASH_TIMEOUT_MS) return false
        // Oud: the splash leaves the moment the real screen has laid out. It used to also hold
        // for a fixed 1.2s and wait on the avatar and the home cache, which added more than a
        // second to every cold start for no reason the user could see.
        return !startupReady || !contentLaidOut || (homeRequired && !homeLaidOut)
    }
}

private const val SPLASH_TIMEOUT_MS = 12_000L
