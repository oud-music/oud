/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

package com.metrolist.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.metrolist.shared.ui.components.PlayerMenuAction
import com.metrolist.shared.ui.components.PlayerMenuActionGroup
import com.metrolist.shared.ui.icons.MetrolistIcons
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
 * Renders the song menu rows, so the single vertical list with its leading icons can be reviewed
 * without a device.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-xxhdpi")
class OudMenuRenderTest {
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

    private fun actions(): List<PlayerMenuAction> =
        listOf(
            "مشاركة" to MetrolistIcons.Outlined.Share,
            "تنزيل" to MetrolistIcons.Outlined.Download,
            "إضافة للمفضلة" to MetrolistIcons.Rounded.FavoriteBorder,
            "معلومات عن الأغنية" to MetrolistIcons.Outlined.Info,
            "حظر الفنان" to MetrolistIcons.Outlined.Block,
            "حذف من المكتبة" to MetrolistIcons.Outlined.Delete,
        ).map { (title, icon) ->
            PlayerMenuAction(icon = icon, title = title, onClick = {})
        }

    @Test
    fun renderMenu() {
        AndroidContextProvider.applicationContext = org.robolectric.RuntimeEnvironment.getApplication()
        compose.setContent {
            MaterialTheme(colorScheme = oudScheme) {
                Box(Modifier.fillMaxSize().background(Color(0xFF121212))) {
                    Column(Modifier.fillMaxSize().background(Color(0xFF1F1F1F)).padding(top = 12.dp)) {
                        Text(
                            text = "Nassam Alayna El Hawa",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                        )
                        Text(
                            text = "فيروز",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB3B3B3),
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                        )
                        PlayerMenuActionGroup(
                            actions = actions(),
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val dir = System.getenv("OUD_RENDER_DIR") ?: "build/renders"
        File(dir).mkdirs()
        FileOutputStream(File(dir, "oud-menu.png")).use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
