/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

package com.metrolist.android.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.Chip
import com.metrolist.shared.model.HomeSection
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.viewmodels.HomeViewModel.HomeUiState
import com.metrolist.shared.youtube.playback.AndroidContextProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/*
 * Renders the real Oud home composables on the JVM and writes PNGs, so the
 * layout can be looked at without a device. Sample data only; the widgets and
 * theme are the shipped ones.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(manifest = Config.NONE, sdk = [34], qualifiers = "ar-rEG-xxhdpi")
class OudHomeRenderTest {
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

    @Test
    fun renderHome() {
        // Settings.shared needs an application context, exactly as Application.onCreate sets it.
        AndroidContextProvider.applicationContext = org.robolectric.RuntimeEnvironment.getApplication()
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            MaterialTheme(colorScheme = oudScheme) {
                OudHome(
                    uiState = sampleState(),
                    onItemClick = {},
                    onItemLongClick = {},
                    onArtistClick = {},
                    onChipSelect = {},
                    currentSongId = "song-3",
                    isPlaying = true,
                    contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp),
                    listState = rememberLazyListState(),
                )
            }
        }
        val dir = System.getenv("OUD_RENDER_DIR") ?: "build/renders"
        File(dir).mkdirs()
        try {
            activity.window.decorView.setBackgroundColor(0xFF121212.toInt())
            capture(activity.window.decorView, "$dir/oud-home.png")
        } catch (th: Throwable) {
            File(dir, "render-error.txt").writeText(th.stackTraceToString())
            throw th
        }
    }

    private fun capture(root: View, path: String) {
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

    private fun sampleState(): HomeUiState {
        val songs =
            listOf(
                "3la Bali" to "Amr Diab",
                "Tenzi Feen" to "Cairokee",
                "Layali" to "Sherine",
                "Nour El Ein" to "Amr Diab",
                "Bahebbik" to "Tamer Hosny",
            )
        val songItems =
            songs.mapIndexed { index, (title, artist) ->
                SongItem(
                    id = "song-${index + 1}",
                    title = title,
                    thumbnail = null,
                    artists = listOf(ArtistTiny(id = "artist-$index", name = artist)),
                    album = null,
                    duration = null,
                )
            }
        val albums =
            listOf("Zala el Tareeq", "Khalas", "Wahshni", "El Donya")
        val albumItems =
            albums.mapIndexed { index, title ->
                AlbumItem(
                    id = "album-$index",
                    title = title,
                    artists = listOf(ArtistTiny(id = "artist-$index", name = "Various")),
                    year = "2026",
                    thumbnail = null,
                )
            }
        return HomeUiState(
            data =
                listOf(
                    HomeSection(title = "أغاني فضلت تسمعها اليومين اللي فاتو", items = songItems),
                    HomeSection(title = "ألبومات وإصدارات منفردة مشهورة", items = albumItems),
                ),
            chips =
                listOf(
                    Chip(title = "الكل"),
                    Chip(title = "الموسيقى"),
                    Chip(title = "برامج البودكاست"),
                ),
            selectedChip = Chip(title = "الكل"),
        )
    }
}
