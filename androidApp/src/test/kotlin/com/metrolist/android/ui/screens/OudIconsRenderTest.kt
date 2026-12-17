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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.components.oud.OudBottomBar
import com.metrolist.shared.ui.components.oud.OudTab
import com.metrolist.shared.ui.icons.OudIcons
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/*
 * Renders Oud's own icons at their real 24dp size, in the two tab colours, and zoomed
 * up so the shape can be compared with the Spotify screenshot.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(manifest = Config.NONE, sdk = [34], qualifiers = "ar-rEG-xxhdpi")
class OudIconsRenderTest {
    private val background = Color(0xFF121212)
    private val tabActive = Color(0xFFFFFFFF)
    private val tabInactive = Color(0xFF8A8A8A)

    private val icons: List<Pair<String, ImageVector>> =
        listOf(
            "home" to OudIcons.Home,
            "search" to OudIcons.Search,
            "library" to OudIcons.Library,
            "more" to OudIcons.MoreVert,
        )

    @Test
    fun renderIcons() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = background, surface = background)) {
                Column(
                    Modifier.fillMaxSize().background(background).padding(horizontal = 16.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Text("24dp, active", color = Color(0xFF6A6A6A), fontSize = 11.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        icons.forEach { (name, icon) ->
                            Icon(
                                imageVector = icon,
                                contentDescription = name,
                                tint = if (name == "more") Color.Unspecified else tabActive,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    Text("24dp, inactive", color = Color(0xFF6A6A6A), fontSize = 11.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        icons.forEach { (name, icon) ->
                            Icon(
                                imageVector = icon,
                                contentDescription = name,
                                tint = if (name == "more") Color.Unspecified else tabInactive,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    Text("zoomed 3.7x", color = Color(0xFF6A6A6A), fontSize = 11.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        icons.forEach { (name, icon) ->
                            Icon(
                                imageVector = icon,
                                contentDescription = name,
                                tint = if (name == "more") Color.Unspecified else tabActive,
                                modifier = Modifier.size(88.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text("bottom bar", color = Color(0xFF6A6A6A), fontSize = 11.sp)
                }
            }
        }
        captureTo(activity, "oud-icons.png", 1080, 1080)
    }

    @Test
    fun renderBottomBar() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = background, surface = background)) {
                Box(Modifier.fillMaxSize().background(background)) {
                    // rows behind the bar, to show it is translucent
                    Column(Modifier.fillMaxSize()) {
                        repeat(9) { i ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier.size(48.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF3A3A3A)),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text("Song ${i + 1}", color = Color.White, fontSize = 17.sp)
                            }
                        }
                    }
                    OudBottomBar(
                        tabs =
                            listOf(
                                OudTab("الرئيسية", OudIcons.Home, OudIcons.HomeOutlined),
                                OudTab("بحث", OudIcons.Search),
                                OudTab("مكتبتك الموسيقية", OudIcons.Library),
                            ),
                        selectedIndex = 0,
                        onSelect = {},
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
        captureTo(activity, "oud-bottombar.png", 1080, 900)
    }

    @Test
    fun renderTransport() {
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        activity.setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = background, surface = background)) {
                Column(
                    Modifier.fillMaxSize().background(background).padding(horizontal = 16.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    Text("control row", color = Color(0xFF6A6A6A), fontSize = 11.sp)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(OudIcons.Shuffle, null, tint = Color(0xFF1ED760), modifier = Modifier.size(24.dp))
                        Icon(OudIcons.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        Box(
                            Modifier.size(64.dp).clip(CircleShape).background(Color.White),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(OudIcons.Pause, null, tint = Color(0xFF121212), modifier = Modifier.size(24.dp))
                        }
                        Icon(OudIcons.SkipNext, null, tint = Color.White, modifier = Modifier.size(24.dp))
                        Icon(OudIcons.Repeat, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Text("play, downloaded, overflow", color = Color(0xFF6A6A6A), fontSize = 11.sp)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(OudIcons.Play, null, tint = Color.White, modifier = Modifier.size(48.dp))
                        Box(
                            Modifier.size(22.dp).clip(CircleShape).background(Color(0xFF1ED760)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(OudIcons.Check, null, tint = Color(0xFF121212), modifier = Modifier.size(22.dp))
                        }
                        Icon(OudIcons.MoreVert, null, tint = Color(0xFFB3B3B3), modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
        captureTo(activity, "oud-transport.png", 1080, 700)
    }

    private fun captureTo(activity: ComponentActivity, name: String, width: Int, height: Int) {
        val dir = System.getenv("OUD_RENDER_DIR") ?: "build/renders"
        File(dir).mkdirs()
        try {
            activity.window.decorView.setBackgroundColor(0xFF121212.toInt())
            val root: View = activity.window.decorView
            root.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
            )
            root.layout(0, 0, width, height)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            root.draw(Canvas(bitmap))
            FileOutputStream(File(dir, name)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } catch (th: Throwable) {
            File(dir, "render-error.txt").appendText("\n" + name + ": " + th.stackTraceToString())
            throw th
        }
    }
}
