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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.metrolist.android.R
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.Chip
import com.metrolist.shared.model.HomeSection
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.components.MiniPlayer
import com.metrolist.shared.ui.player.OudPlayer
import com.metrolist.shared.ui.components.sliders.PlaybackProgressSlider
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.components.SongListItem
import com.metrolist.shared.ui.components.YTGridItem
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


    private val plexFamily =
        androidx.compose.ui.text.font.FontFamily(
            androidx.compose.ui.text.font.Font(R.font.oud_plex_regular, androidx.compose.ui.text.font.FontWeight.Normal),
            androidx.compose.ui.text.font.Font(R.font.oud_plex_bold, androidx.compose.ui.text.font.FontWeight.Bold),
        )
    private val rubikFamily =
        androidx.compose.ui.text.font.FontFamily(
            androidx.compose.ui.text.font.Font(R.font.oud_rubik),
        )
    private val cairoFamily =
        androidx.compose.ui.text.font.FontFamily(
            androidx.compose.ui.text.font.Font(R.font.oud_cairo),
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


    @Test
    fun renderLists() {
        AndroidContextProvider.applicationContext = org.robolectric.RuntimeEnvironment.getApplication()
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val songs = sampleSongs()
        activity.setContent {
            MaterialTheme(colorScheme = oudScheme) {
                Column(Modifier.fillMaxSize().background(Color(0xFF121212)).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    songs.forEachIndexed { index, song ->
                        SongListItem(
                            song = song,
                            onClick = {},
                            onShowMenu = {},
                            index = null,
                            isCurrent = index == 2,
                            isPlaying = index == 2,
                            showThumbnail = true,
                        )
                        if (index != songs.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = Color(0xFF3E3E3E))
                        }
                    }
                }
            }
        }
        captureTo(activity, "oud-list.png")
    }

    @Test
    fun renderGrid() {
        AndroidContextProvider.applicationContext = org.robolectric.RuntimeEnvironment.getApplication()
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val albums = sampleAlbums()
        activity.setContent {
            MaterialTheme(colorScheme = oudScheme) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize().background(Color(0xFF121212)),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    items(albums.size) { index ->
                        YTGridItem(item = albums[index], onClick = {})
                    }
                }
            }
        }
        captureTo(activity, "oud-grid.png")
    }

    @Test
    fun renderMiniPlayer() {
        AndroidContextProvider.applicationContext = org.robolectric.RuntimeEnvironment.getApplication()
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val song = sampleSongs().first()
        activity.setContent {
            MaterialTheme(colorScheme = oudScheme) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(Modifier.fillMaxSize().background(Color(0xFF121212))) {
                    MiniPlayer(
                        song = song,
                        isPlaying = true,
                        isLoading = false,
                        positionMs = { 96000L },
                        durationMs = 214000L,
                        onTogglePlay = {},
                        onSkipNext = {},
                        onSkipPrevious = {},
                        onExpand = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                }
            }
        }
        captureTo(activity, "oud-miniplayer.png")
    }


    @Test
    fun renderPlayerIbmPlex() = renderPlayerWithFont(plexFamily, "oud-player-ibm-plex-sans-arabic.png")

    @Test
    fun renderPlayerRubik() = renderPlayerWithFont(rubikFamily, "oud-player-rubik.png")

    @Test
    fun renderPlayerCairo() = renderPlayerWithFont(cairoFamily, "oud-player-cairo.png")

    private fun renderPlayerWithFont(
        family: androidx.compose.ui.text.font.FontFamily,
        fileName: String,
    ) {
        AndroidContextProvider.applicationContext = org.robolectric.RuntimeEnvironment.getApplication()
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            MaterialTheme(colorScheme = oudScheme) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalTextStyle provides
                        androidx.compose.material3.LocalTextStyle.current.copy(fontFamily = family),
                ) {
                OudPlayer(
                    title = "احلي حاجة فيكي",
                    artist = "محمد حماقي",
                    artworkUrl = null,
                    accent = Color(0xFF6B4A33),
                    sourceLabel = "3la Bali راديو",
                    lyricsLine = "عارفة احلي حاجة فيكي ايه",
                    positionMs = 8_000L,
                    durationMs = 222_000L,
                    isPlaying = true,
                    shuffleOn = true,
                    repeatOn = false,
                    modifier = Modifier.fillMaxSize(),
                )
                }
            }
        }
        captureTo(activity, fileName)
    }

    private fun captureTo(activity: ComponentActivity, name: String) {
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

    private fun sampleSongs(): List<SongItem> =
        listOf(
            "3la Bali" to "Amr Diab",
            "Tenzi Feen" to "Cairokee",
            "Layali" to "Sherine",
            "Nour El Ein" to "Amr Diab",
            "Bahebbik" to "Tamer Hosny",
            "Tamally Maak" to "Amr Diab",
            "Sahran" to "Amr Diab",
        ).mapIndexed { index, (title, artist) ->
            SongItem(
                id = "song-${index + 1}",
                title = title,
                thumbnail = null,
                artists = listOf(ArtistTiny(id = "artist-$index", name = artist)),
                album = null,
                duration = 214,
            )
        }

    private fun sampleAlbums(): List<AlbumItem> =
        listOf("Zala el Tareeq", "Khalas", "Wahshni", "El Donya", "Leily Leily", "W El Nas").mapIndexed { index, title ->
            AlbumItem(
                id = "album-$index",
                title = title,
                artists = listOf(ArtistTiny(id = "artist-$index", name = "Various")),
                year = "2026",
                thumbnail = null,
            )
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
