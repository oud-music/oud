/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

package com.metrolist.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.metrolist.shared.ui.screens.SearchContent
import com.metrolist.shared.ui.screens.searchContentText
import com.metrolist.shared.viewmodels.SearchViewModel
import com.metrolist.shared.youtube.playback.AndroidContextProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the search screen with a query and recent items, so the search field, the history rows
 * and the result sections can be reviewed without a device.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-xxhdpi")
class OudSearchRenderTest {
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

    private fun sampleItems(): List<com.metrolist.shared.model.SongItem> =
        listOf(
            "3la Bali" to "Amr Diab",
            "Tenzi Feen" to "Cairokee",
            "Layali" to "Sherine",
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
    fun renderSearch() {
        AndroidContextProvider.applicationContext = org.robolectric.RuntimeEnvironment.getApplication()
        compose.setContent {
            MaterialTheme(colorScheme = oudScheme) {
                Box(Modifier.fillMaxSize().background(Color(0xFF121212))) {
                    SearchContent(
                        uiState =
                            SearchViewModel.SearchUiState(
                                query = "عمرو دياب",
                                isQuerySubmitted = true,
                                hasSearched = true,
                                searchHistory = listOf("عمرو دياب", "كايروكي", "شيرين"),
                                recentSearchItems = sampleItems(),
                            ),
                        text = searchContentText(),
                        onItemClick = {},
                        onItemLongClick = {},
                        onSongSave = {},
                        onHistoryItemClick = {},
                        onHistoryItemInsert = {},
                        onClearHistory = {},
                        onFilterSelected = {},
                        onLoadMore = {},
                        onRetryLoadMore = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = System.getenv("OUD_RENDER_DIR") ?: "build/renders"
        File(dir).mkdirs()
        FileOutputStream(File(dir, "oud-search.png")).use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
