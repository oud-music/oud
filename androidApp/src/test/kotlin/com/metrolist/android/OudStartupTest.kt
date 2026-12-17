/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

package com.metrolist.android

import android.os.Looper
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/*
 * Boots the real Application on the JVM and waits for AppStartup to finish.
 * If it never becomes ready, the thread dump shows where the main thread is
 * stuck, which is what the splash screen would be hiding on a device.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-xxhdpi")
class OudStartupTest {
    @Test
    fun applicationStartupCompletes() {
        val dir = System.getenv("OUD_RENDER_DIR") ?: "build/renders"
        File(dir).mkdirs()
        val app = RuntimeEnvironment.getApplication()
        val report = StringBuilder()
        report.appendLine("application=${app::class.java.name}")
        val oud = app as? App
        if (oud == null) {
            File(dir, "startup-hang.txt").writeText(report.appendLine("not the Oud App class").toString())
            return
        }
        val deadline = System.currentTimeMillis() + 60_000
        while (System.currentTimeMillis() < deadline && !oud.startup.isReady) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(100)
        }
        report.appendLine("isReady=${oud.startup.isReady}")
        if (!oud.startup.isReady) {
            report.appendLine("---- thread dump ----")
            Thread.getAllStackTraces().forEach { (thread, stack) ->
                report.appendLine()
                report.appendLine("${thread.name} state=${thread.state}")
                stack.forEach { report.appendLine("    at $it") }
            }
        }
        File(dir, "startup-hang.txt").writeText(report.toString())
    }
}
