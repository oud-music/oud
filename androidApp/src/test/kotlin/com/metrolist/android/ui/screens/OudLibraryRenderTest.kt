/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

package com.metrolist.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.junit4.createComposeRule
import com.metrolist.shared.ui.screens.LibraryContent
import com.metrolist.shared.ui.screens.LibraryContentText
import com.metrolist.shared.ui.screens.LibraryFilter
import com.metrolist.shared.ui.screens.LibrarySortType
import com.metrolist.shared.ui.screens.libraryAutoPlaylists
import com.metrolist.shared.viewmodels.LibraryPresentation
import com.metrolist.shared.youtube.playback.AndroidContextProvider
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the library screen with real sample rows, so the header, the filter chips and the row
 * spacing can be reviewed without a device.
 *
 * The screen loads its items from a LaunchedEffect, so the test composes through the Compose test
 * rule, whose idling drives the recomposer. A plain setContent plus looper idling never runs it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-xxhdpi")
class OudLibraryRenderTest {
    @get:Rule
    val compose = createComposeRule()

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
            sortLabels =
                LibrarySortType.entries.associateWith { type ->
                    when (type) {
                        LibrarySortType.RECENTLY_ADDED -> "المضاف حديثًا"
                        LibrarySortType.NAME -> "الاسم"
                        LibrarySortType.ARTIST -> "الفنان"
                        LibrarySortType.YEAR -> "السنة"
                        LibrarySortType.MOST_PLAYED -> "الأكثر تشغيلًا"
                        LibrarySortType.RECENTLY_PLAYED -> "اتشغلت قريب"
                        else -> type.name
                    }
                },
            sortButtonLabels =
                mapOf(
                    LibrarySortType.RECENTLY_ADDED to "الأحدث",
                    LibrarySortType.NAME to "أبجدي",
                    LibrarySortType.ARTIST to "الفنان",
                    LibrarySortType.MOST_PLAYED to "الأكثر تشغيلًا",
                ),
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
    fun renderMixes() {
        AndroidContextProvider.applicationContext = org.robolectric.RuntimeEnvironment.getApplication()
        compose.setContent {
            MaterialTheme(colorScheme = oudScheme) {
                Box(Modifier.fillMaxSize().background(Color(0xFF121212))) {
                    LibraryContent(
                        text = text(),
                        items = emptyList(),
                        autoPlaylists = libraryAutoPlaylists(),
                        hiddenItemKeys = emptySet(),
                        isLoading = false,
                        isGridView = false,
                        selectedFilter = LibraryFilter.PLAYLISTS,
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
                        itemContainer = { _, _, _, _, content -> content() },
                        scrollState = rememberLazyGridState(),
                        presentation = LibraryPresentation(Dispatchers.Unconfined),
                    )
                }
            }
        }
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = System.getenv("OUD_RENDER_DIR") ?: "build/renders"
        File(dir).mkdirs()
        FileOutputStream(File(dir, "oud-mixes.png")).use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun renderLibrary() {
        AndroidContextProvider.applicationContext = org.robolectric.RuntimeEnvironment.getApplication()
        compose.setContent {
                MaterialTheme(colorScheme = oudScheme) {
                    Box(Modifier.fillMaxSize().background(Color(0xFF121212))) {
                        LibraryContent(
                            text = text(),
                            items = sampleItems(),
                            autoPlaylists = emptyList(),
                            hiddenItemKeys = emptySet(),
                            isLoading = false,
                            isGridView = false,
                            // Songs only appear when a song filter is active; the app itself hides them
                            // in the all-items view, which is why the first render came out empty.
                            selectedFilter = LibraryFilter.TRACKS,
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
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = System.getenv("OUD_RENDER_DIR") ?: "build/renders"
        File(dir).mkdirs()
        FileOutputStream(File(dir, "oud-library.png")).use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
