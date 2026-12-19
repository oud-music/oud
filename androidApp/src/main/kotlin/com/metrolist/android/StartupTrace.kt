/**
 * Oud: the numbers Ahmed actually feels when the app opens.
 *
 * Every startup step records how long it took, the first drawn frame records how long the
 * process took to get there, and the whole thing is written into the crash-log store so the
 * share-log button in settings sends it in one tap. No cable, no adb.
 */
package com.metrolist.android

import android.os.Process
import android.os.SystemClock

internal object StartupTrace {
    private val steps = mutableListOf<Pair<String, Long>>()
    private var lastMarkAt = SystemClock.uptimeMillis()

    @Volatile
    private var firstFrameMs: Long = -1L

    fun mark(name: String) {
        val now = SystemClock.uptimeMillis()
        synchronized(steps) {
            steps += name to (now - lastMarkAt)
        }
        lastMarkAt = now
    }

    fun markFirstFrame() {
        if (firstFrameMs >= 0) return
        firstFrameMs = SystemClock.uptimeMillis() - Process.getStartUptimeMillis()
    }

    fun report(): String =
        buildString {
            appendLine("Oud startup report")
            appendLine(
                if (firstFrameMs >= 0) {
                    "process start to first frame: $firstFrameMs ms"
                } else {
                    "process start to first frame: not drawn yet"
                },
            )
            appendLine("steps, in order:")
            synchronized(steps) {
                if (steps.isEmpty()) appendLine("  none recorded")
                steps.forEach { (name, ms) -> appendLine("  $name: $ms ms") }
            }
        }
}
