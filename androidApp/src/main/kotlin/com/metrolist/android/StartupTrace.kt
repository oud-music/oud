/**
 * Oud: the numbers Ahmed actually feels when the app opens.
 *
 * Every startup step records how far it landed from process start, the first drawn frame records
 * the whole trip, and the whole thing is written into the crash-log store so the share-log button
 * in settings sends it in one tap. No cable, no adb.
 *
 * The five marks the report always names, in the order they should happen:
 *   process-start, application-onCreate-end, activity-onCreate-end, library-ready, first-frame.
 */
package com.metrolist.android

import android.os.Process
import android.os.SystemClock

internal object StartupTrace {
    private val processStartUptime = Process.getStartUptimeMillis()

    /** name to milliseconds since process start, in the order the marks first landed. */
    private val marks = mutableListOf<Pair<String, Long>>()

    @Volatile
    private var firstFrameMs: Long = -1L

    private fun offsetMs(): Long = (SystemClock.uptimeMillis() - processStartUptime).coerceAtLeast(0L)

    /** Records a mark once. A name that already landed is ignored, so recomposition cannot spam it. */
    fun mark(name: String) {
        val offset = offsetMs()
        synchronized(marks) {
            if (marks.any { it.first == name }) return
            marks += name to offset
        }
    }

    fun markFirstFrame() {
        if (firstFrameMs >= 0) return
        firstFrameMs = offsetMs()
        mark(FIRST_FRAME)
    }

    const val FIRST_FRAME = "first-frame"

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
            appendLine("marks, in order (ms since process start, then the gap from the one before):")
            synchronized(marks) {
                if (marks.isEmpty()) {
                    appendLine("  none recorded")
                } else {
                    var previous = 0L
                    marks.forEach { (name, offset) ->
                        appendLine("  $name: $offset ms (+${offset - previous} ms)")
                        previous = offset
                    }
                }
            }
        }
}
