/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

package com.metrolist.shared.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Oud's icons.
 *
 * The shapes here are Spotify's own 24x24 vector paths, extracted from the Spotify APK, so
 * they match the screenshots exactly instead of being redrawn by eye. They are parsed at the
 * 24-unit viewport and scaled into this package's 960-unit space (40x, y flipped) so the rest
 * of the code keeps working with one coordinate system.
 */
object OudIcons {


    /** Bottom bar home, filled: the house with the square opening. */
    val Home: ImageVector by lazy {
        spotify(
            "Oud.Home",
            "M13.5,1.515a3,3 0,0 0,-3 0L3,5.845a2,2 0,0 0,-1 1.732V21a1,1 0,0 0,1 1h6a1,1 0,0 0,1 -1v-6h4v6a1,1 0,0 0,1 1h6a1,1 0,0 0,1 -1V7.577a2,2 0,0 0,-1 -1.732z",
        )
    }


    /** Home outline, the inactive tab. */
    val HomeOutlined: ImageVector by lazy {
        spotify(
            "Oud.HomeOutlined",
            "M12.5,3.247a1,1 0,0 0,-1 0L4,7.577L4,20h4.5v-6a1,1 0,0 1,1 -1h5a1,1 0,0 1,1 1v6L20,20L20,7.577z",
            "M10.5,1.515a3,3 0,0 1,3 0l7.5,4.33a2,2 0,0 1,1 1.732L22,21a1,1 0,0 1,-1 1h-6.5a1,1 0,0 1,-1 -1v-6h-3v6a1,1 0,0 1,-1 1L3,22a1,1 0,0 1,-1 -1L2,7.577a2,2 0,0 1,1 -1.732z",
        )
    }


    /** Search: a ring and a handle, exactly as Spotify draws it. */
    val Search: ImageVector by lazy {
        spotify(
            "Oud.Search",
            "M10.533,1.279C5.352,1.279 1.126,5.419 1.126,10.558C1.126,15.697 5.352,19.837 10.533,19.837C12.767,19.837 14.823,19.067 16.44,17.779L20.793,22.132C21.183,22.523 21.817,22.523 22.207,22.132C22.598,21.742 22.598,21.108 22.207,20.718L17.863,16.374C19.162,14.785 19.94,12.763 19.94,10.558C19.94,5.419 15.714,1.279 10.533,1.279Z",
            "M3.126,10.558C3.126,6.552 6.428,3.279 10.533,3.279C14.638,3.279 17.94,6.552 17.94,10.558C17.94,14.564 14.638,17.837 10.533,17.837C6.428,17.837 3.126,14.564 3.126,10.558Z",
        )
    }

    /** Your library: two bars and an open book, all with the same stroke. */
    val Library: ImageVector by lazy {
        stroked("Oud.Library", 91.4f, listOf("M68.7,-891.3L68.7,-68.4" to StrokeCap.Round, "M343,-891.3L343,-68.4" to StrokeCap.Round), "M571.6,-53L571.6,-907Q571.6,-937 598,-922.7L910.6,-753.3Q937,-739 937,-709L937,-53Q937,-23 907,-23L601.6,-23Q571.6,-23 571.6,-53ZM663,-122L663,-807Q663,-815 669.9,-811L839.1,-712Q846,-708 846,-700L846,-122Q846,-114 838,-114L671,-114Q663,-114 663,-122Z")
    }

    /** Three dots, 3dp across and 3dp apart, the overflow menu everywhere in Oud. */
    val MoreVert: ImageVector by lazy {
        filled("Oud.MoreVert", "M540,-720C540,-686.9 513.1,-660 480,-660C446.9,-660 420,-686.9 420,-720C420,-753.1 446.9,-780 480,-780C513.1,-780 540,-753.1 540,-720ZM540,-480C540,-446.9 513.1,-420 480,-420C446.9,-420 420,-446.9 420,-480C420,-513.1 446.9,-540 480,-540C513.1,-540 540,-513.1 540,-480ZM540,-240C540,-206.9 513.1,-180 480,-180C446.9,-180 420,-206.9 420,-240C420,-273.1 446.9,-300 480,-300C513.1,-300 540,-273.1 540,-240Z", color = Color(0xFFB3B3B3))
    }


    /** Two crossing arrows. */
    val Shuffle: ImageVector by lazy {
        spotify(
            "Oud.Shuffle",
            "M18.788,14.289a1,1 0,0 0,0 1.414L20.086,17h-1.518a5,5 0,0 1,-3.826 -1.78l-1.403,-1.668 -1.306,1.554 1.178,1.4A7,7 0,0 0,18.568 19h1.518l-1.298,1.298a1,1 0,1 0,1.414 1.414L23.914,18l-3.712,-3.713a1,1 0,0 0,-1.414 0z",
            "M18.788,3.702a1,1 0,0 1,1.414 -1.414L23.914,6l-3.712,3.712a1,1 0,1 1,-1.414 -1.414L20.086,7h-1.518a5,5 0,0 0,-3.826 1.78l-7.346,8.73a7,7 0,0 1,-5.356 2.494H1v-2h1.04a5,5 0,0 0,3.826 -1.781l7.345,-8.73A7,7 0,0 1,18.569 5h1.518l-1.298,-1.298z",
        )
    }


    /** Skip back. */
    val SkipPrevious: ImageVector by lazy {
        spotify(
            "Oud.SkipPrevious",
            "M6.3,3a0.7,0.7 0,0 1,0.7 0.7v6.805l11.95,-6.899a0.7,0.7 0,0 1,1.05 0.606v15.576a0.7,0.7 0,0 1,-1.05 0.606L7,13.495V20.3a0.7,0.7 0,0 1,-0.7 0.7H4.7a0.7,0.7 0,0 1,-0.7 -0.7V3.7a0.7,0.7 0,0 1,0.7 -0.7z",
        )
    }


    /** Skip forward. */
    val SkipNext: ImageVector by lazy {
        spotify(
            "Oud.SkipNext",
            "M17.7,3a0.7,0.7 0,0 0,-0.7 0.7v6.805L5.05,3.606A0.7,0.7 0,0 0,4 4.212v15.576a0.7,0.7 0,0 0,1.05 0.606L17,13.495V20.3a0.7,0.7 0,0 0,0.7 0.7h1.6a0.7,0.7 0,0 0,0.7 -0.7V3.7a0.7,0.7 0,0 0,-0.7 -0.7z",
        )
    }


    /** Play triangle. */
    val Play: ImageVector by lazy {
        spotify(
            "Oud.Play",
            "M3,1.713a0.7,0.7 0,0 1,1.05 -0.607l10.89,6.288a0.7,0.7 0,0 1,0 1.212L4.05,14.894A0.7,0.7 0,0 1,3 14.288z",
        )
    }


    /** Two rounded bars. */
    val Pause: ImageVector by lazy {
        spotify(
            "Oud.Pause",
            "M5.7,3a0.7,0.7 0,0 0,-0.7 0.7v16.6a0.7,0.7 0,0 0,0.7 0.7h2.6a0.7,0.7 0,0 0,0.7 -0.7L9,3.7a0.7,0.7 0,0 0,-0.7 -0.7z",
            "M15.7,3a0.7,0.7 0,0 0,-0.7 0.7v16.6a0.7,0.7 0,0 0,0.7 0.7h2.6a0.7,0.7 0,0 0,0.7 -0.7L19,3.7a0.7,0.7 0,0 0,-0.7 -0.7z",
        )
    }


    /** Rounded rectangle with an arrow. */
    val Repeat: ImageVector by lazy {
        spotify(
            "Oud.Repeat",
            "M6,2a5,5 0,0 0,-5 5v8a5,5 0,0 0,5 5h1v-2H6a3,3 0,0 1,-3 -3V7a3,3 0,0 1,3 -3h12a3,3 0,0 1,3 3v8a3,3 0,0 1,-3 3h-4.798l1.298,-1.298a1,1 0,1 0,-1.414 -1.414L9.373,19l3.713,3.712a1,1 0,0 0,1.414 -1.414L13.202,20H18a5,5 0,0 0,5 -5V7a5,5 0,0 0,-5 -5z",
        )
    }


    /** Filled circle with a check, for downloaded rows. */
    val Check: ImageVector by lazy {
        spotify(
            "Oud.Check",
            "M1,12C1,5.925 5.925,1 12,1s11,4.925 11,11 -4.925,11 -11,11S1,18.075 1,12m16.398,-2.38a1,1 0,0 0,-1.414 -1.413l-6.011,6.01 -1.894,-1.893a1,1 0,0 0,-1.414 1.414l3.308,3.308z",
        )
    }


    private fun filled(
        name: String,
        vararg paths: String,
        color: Color = Color.White,
        size: androidx.compose.ui.unit.Dp = 24.dp,
    ): ImageVector =
        builder(name, size).apply {
            addGroup(translationY = 960f)
            paths.forEach { p ->
                addPath(
                    pathData = PathParser().parsePathString(p).toNodes(),
                    fill = SolidColor(color),
                    pathFillType = PathFillType.EvenOdd,
                )
            }
            clearGroup()
        }.build()

    private fun stroked(
        name: String,
        width: Float,
        strokes: List<Pair<String, StrokeCap>>,
        vararg fills: String,
        fillLast: Boolean = false,
        size: androidx.compose.ui.unit.Dp = 24.dp,
    ): ImageVector =
        builder(name, size).apply {
            addGroup(translationY = 960f)
            if (fillLast && fills.isNotEmpty()) {
                fills.forEach { p ->
                    addPath(
                        pathData = PathParser().parsePathString(p).toNodes(),
                        fill = SolidColor(Color.White),
                        pathFillType = PathFillType.EvenOdd,
                    )
                }
            }
            strokes.forEach { (p, cap) ->
                addPath(
                    pathData = PathParser().parsePathString(p).toNodes(),
                    stroke = SolidColor(Color.White),
                    strokeLineWidth = width,
                    strokeLineCap = cap,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
            if (!fillLast) {
                fills.forEach { p ->
                    addPath(
                        pathData = PathParser().parsePathString(p).toNodes(),
                        fill = SolidColor(Color.White),
                        pathFillType = PathFillType.EvenOdd,
                    )
                }
            }
            clearGroup()
        }.build()

    private fun builder(
        name: String,
        size: androidx.compose.ui.unit.Dp = 24.dp,
    ): ImageVector.Builder =
        ImageVector.Builder(
            name = name,
            defaultWidth = size,
            defaultHeight = size,
            viewportWidth = 960f,
            viewportHeight = 960f,
        )

    /**
     * Builds an icon from Spotify's 24-unit paths. The group scales them into the 960-unit
     * space this package uses, flipping y because Compose's vector space runs upward.
     */
    private fun spotify(
        name: String,
        vararg paths: String,
    ): ImageVector =
        ImageVector
            .Builder(
                name = name,
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 960f,
                viewportHeight = 960f,
            ).apply {
                addGroup(scaleX = 40f, scaleY = -40f, translationY = 960f)
                paths.forEach { p ->
                    addPath(
                        pathData = PathParser().parsePathString(p).toNodes(),
                        fill = SolidColor(Color.White),
                        pathFillType = PathFillType.EvenOdd,
                    )
                }
                clearGroup()
            }.build()
}
