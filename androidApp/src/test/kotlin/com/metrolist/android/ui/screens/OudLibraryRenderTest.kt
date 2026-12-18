/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

package com.metrolist.android.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.metrolist.shared.ui.screens.LibraryContent
import com.metrolist.shared.ui.screens.LibraryContentText
import com.metrolist.shared.ui.screens.LibraryFilter
import com.metrolist.shared.ui.screens.LibrarySortType
import com.metrolist.shared.viewmodels.LibraryPresentation
import com.metrolist.shared.youtube.playback.AndroidContextProvider
import kotlinx.coroutines.Dispatchers
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the library screen with real sample rows, so the filter row, the section titles and the
 * spacing can be reviewed without a device.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(manifest = Config.NONE, sdk = [34], qualifiers = "ar-rEG-xxhdpi")
class OudLibraryRenderTest {
    private val oudScheme =
        darkColorScheme(
            primary = Color(0xFF1ED760),
            onPrimary = Color(0xFF121212),
            background = Color(0xFF121212),
            onBackground = Color.White,
            surface = Color(0xFF121212),
            onSurface = Color.White,
            surfaceVariant = Color(0xFF333333),
            onSurfaceVariant = Color(0xFFB3B3B3),
            surfaceContainer = Color(0xFF1F1F1F),
            surfaceContainerHigh = Color(0xFF2A2A2A),
            surfaceContainerHighest = Color(0xFF333333),
            secondary = Color(0xFF1ED760),
            onSecondary = Color(0xFF121212),
            secondaryContainer = Color(0xFF2A2A2A),
            onSecondaryContainer = Color.White,
            tertiary = Color(0xFF1ED760),
            onTertiary = Color(0xFF121212),
            primaryContainer = Color(0xFF1ED760),
            onPrimaryContainer = Color(0xFF121212),
            outline = Color(0xFF3E3E3E),
            outlineVariant = Color(0xFF3E3E3E),
        )

    private fun text() =
        LibraryContentText(
            filterLabels =
                LibraryFilter.entries.associateWith { filter ->
                    when (filter) {
                        LibraryFilter.TRACKS -> "الأغاني"
                        LibraryFilter.PLAYLISTS -> "قوايم التشغيل"
                        LibraryFilter.ARTISTS -> "الفنانون"
                        LibraryFilter.ALBUMS -> "الألبومات"
                        LibraryFilter.PODCASTS -> "البودكاست"
                        LibraryFilter.DOWNLOADED -> "المحمّل"
                        LibraryFilter.LIKED -> "المفضلة"
                    }
                },
            sortLabels = LibrarySortType.entries.associateWith { it.name },
            empty = "مكتبتك فاضية",
            sortOptions = "ترتيب",
            grid = "شبكة",
            list = "قائمة",
            artist = "فنان",
            loading = "بيحمّل…",
            search = "بحث",
            searchPlaceholder = "دوّر في مكتبتك",
            searchNoResults = "مفيش نتايج",
        )

    private fun sampleItems(): List<com.metrolist.shared.model.SongItem> =
        listOf(
            "3la Bali" to "Amr Diab",
            "Tenzi Feen" to "Cairokee",
            "Layali" to "Sherine",
            "Nour El Ein" to "Amr Diab",
            "Bahebbik" to "Tamer Hosny",
        ).mapIndexed { index, (title, artist) ->
            com.metrolist.shared.model.SongItem(
                id = "song-${index + 1}",
                title = title,
                thumbnail = null,
                artists = listOf(com.metrolist.shared.model.ArtistTiny(id = "artist-$index", name = artist)),
                album = null,
                duration = 214,
            )
        }

    @Test
    fun renderLibrary() {
        AndroidContextProvider.applicationContext = org.robolectric.RuntimeEnvironment.getApplication()
        val controller = Robolectric.buildActivity(ComponentActivity::class.java)
        controller.get().requestWindowFeature(Window.FEATURE_NO_TITLE)
        val activity = controller.setup().get()
        var probe = "launched-effect-did-not-run"
        activity.setContent {
            MaterialTheme(colorScheme = oudScheme) {
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    probe = "launched-effect-ran"
                }
                Box(Modifier.fillMaxSize().background(Color(0xFF121212))) {
                    LibraryContent(
                        text = text(),
                        items = sampleItems(),
                        autoPlaylists = emptyList(),
                        hiddenItemKeys = emptySet(),
                        isLoading = false,
                        isGridView = false,
                        selectedFilter = null,
                        manualOrder = "",
                        topPadding = androidx.compose.ui.unit.Dp(0f),
                        onFilterChange = {},
                        onGridViewChange = {},
                        onManualOrderChange = {},
                        onItemClick = {},
                        onPlaySongs = { _, _ -> },
                        currentSongId = null,
                        isPlaying = false,
                        onAutoPlaylistClick = {},
                        itemContainer = { _, item, isActive, onClick, _ ->
                            val song = item as? com.metrolist.shared.model.SongItem
                            if (song != null) {
                                com.metrolist.shared.ui.components.SongListItem(
                                    song = song,
                                    onClick = onClick,
                                    onShowMenu = {},
                                    isCurrent = isActive,
                                    showThumbnail = true,
                                )
                            }
                        },
                        scrollState = rememberLazyGridState(),
                        presentation = LibraryPresentation(Dispatchers.Unconfined),
                    )
                }
            }
        }
        // The library prepares its sorted items in a LaunchedEffect, which Compose dispatches on a
        // Choreographer frame. Unpause the frame clock and advance the main looper so those frames
        // actually run, otherwise the screen keeps drawing its loading indicator.
        runCatching {
            val choreographer = Class.forName("org.robolectric.shadows.ShadowChoreographer")
            choreographer.getMethod("setPaused", Boolean::class.javaPrimitiveType).invoke(null, false)
        }
        val main = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        repeat(20) {
            main.idleFor(50, java.util.concurrent.TimeUnit.MILLISECONDS)
        }
        val diag = System.getenv("OUD_RENDER_DIR") ?: "build/renders"
        File(diag, "oud-library-probe.txt").writeText(probe)
        captureTo(activity, "oud-library.png")
    }

    private fun captureTo(
        activity: ComponentActivity,
        name: String,
    ) {
        val dir = System.getenv("OUD_RENDER_DIR") ?: "build/renders"
        File(dir).mkdirs()
        try {
            activity.window.decorView.setBackgroundColor(0xFF121212.toInt())
            capture(activity.window.decorView, "$dir/$name")
        } catch (th: Throwable) {
            File(dir, "render-error.txt").appendText("\n" + name + ": " + th.stackTraceToString())
            throw th
        }
    }

    private fun capture(
        root: View,
        path: String,
    ) {
        val width = 1080
        val height = 2211
        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(bitmap))
        val out = File(path)
        out.parentFile?.mkdirs()
        FileOutputStream(out).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
