/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

package com.metrolist.shared.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Oud's own icons, drawn from the Spotify screenshots instead of taken from Material
 * Symbols. Same 960-unit viewport as the Material Symbols in this package (24dp); the
 * coordinates are measured in that space, y running from the top edge of the 24dp box.
 */
object OudIcons {
    // ---- bottom bar: filled in both states, only the colour changes ----

    /** Filled house: soft peak, wide body, square opening in the middle of the base. */
    val Home: ImageVector by lazy {
        filled("Oud.Home", "M915.4,-727.6L513.2,-972.2Q479,-993 444.9,-972.1L44.6,-727.6Q19,-712 19,-682L19,-42Q19,-4 57,-4L387.6,-4L387.6,-4L387.6,-324L387.6,-324L570.4,-324L570.4,-324L570.4,-4L570.4,-4L903,-4Q941,-4 941,-42L941,-682Q941,-712 915.4,-727.6Z")
    }

    /** The same house as an outline, for the inactive tab. */
    val HomeOutlined: ImageVector by lazy {
        stroked("Oud.HomeOutlined", 88.0f, listOf("M871.8,-702.8L509.9,-923Q479.1,-941.7 448.4,-922.9L88.1,-702.9Q65.1,-688.8 65.1,-661.8L65.1,-85.8Q65.1,-51.6 99.3,-51.6L396.8,-51.6L396.8,-51.6L396.8,-339.6L396.8,-339.6L561.4,-339.6L561.4,-339.6L561.4,-51.6L561.4,-51.6L860.7,-51.6Q894.9,-51.6 894.9,-85.8L894.9,-661.8Q894.9,-688.8 871.8,-702.8Z" to StrokeCap.Round))
    }

    /** Heavy ring with a short rounded handle. */
    val Search: ImageVector by lazy {
        stroked("Oud.Search", 90.0f, listOf("M809,-536C809,-325.6 638.4,-155 428,-155C217.6,-155 47,-325.6 47,-536C47,-746.4 217.6,-917 428,-917C638.4,-917 809,-746.4 809,-536Z" to StrokeCap.Butt, "M729.2,-234.8L926.2,-37.8" to StrokeCap.Round))
    }

    /** Your library: two bars and an open book, all with the same stroke. */
    val Library: ImageVector by lazy {
        stroked("Oud.Library", 91.4f, listOf("M68.7,-891.3L68.7,-68.4" to StrokeCap.Round, "M343,-891.3L343,-68.4" to StrokeCap.Round), "M571.6,-53L571.6,-907Q571.6,-937 598,-922.7L910.6,-753.3Q937,-739 937,-709L937,-53Q937,-23 907,-23L601.6,-23Q571.6,-23 571.6,-53ZM663,-122L663,-807Q663,-815 669.9,-811L839.1,-712Q846,-708 846,-700L846,-122Q846,-114 838,-114L671,-114Q663,-114 663,-122Z")
    }

    /** Three dots, 3dp across and 3dp apart, the overflow menu everywhere in Oud. */
    val MoreVert: ImageVector by lazy {
        filled("Oud.MoreVert", "M540,-720C540,-686.9 513.1,-660 480,-660C446.9,-660 420,-686.9 420,-720C420,-753.1 446.9,-780 480,-780C513.1,-780 540,-753.1 540,-720ZM540,-480C540,-446.9 513.1,-420 480,-420C446.9,-420 420,-446.9 420,-480C420,-513.1 446.9,-540 480,-540C513.1,-540 540,-513.1 540,-480ZM540,-240C540,-206.9 513.1,-180 480,-180C446.9,-180 420,-206.9 420,-240C420,-273.1 446.9,-300 480,-300C513.1,-300 540,-273.1 540,-240Z", color = Color(0xFFB3B3B3))
    }

    // ---- player control row ----

    /** Shuffle: two crossing arrows with a dot underneath. */
    val Shuffle: ImageVector by lazy {
        stroked(
            "Oud.Shuffle",
            100.0f,
            listOf(
                "M30,-850Q140,-850 200,-800Q300,-710 420,-580L640,-380Q760,-315 880,-308" to StrokeCap.Round,
                "M673,-233L880,-308L770,-498" to StrokeCap.Round,
                "M30,-320Q140,-320 200,-370Q300,-460 420,-590L640,-790Q760,-850 880,-855" to StrokeCap.Round,
                "M673,-930L880,-855L770,-665" to StrokeCap.Round,
            ),
            "M538,-70C538,-38 512,-12 480,-12C448,-12 422,-38 422,-70C422,-102 448,-128 480,-128C512,-128 538,-102 538,-70Z",
            fillLast = true,
        )
    }

    /** Skip previous: filled triangle pointing left, thin bar on its left. */
    val SkipPrevious: ImageVector by lazy {
        filled("Oud.SkipPrevious", "M57,-44L57,-936Q57,-952 73,-952L198,-952Q214,-952 214,-936L214,-44Q214,-28 198,-28L73,-28Q57,-28 57,-44Z", "M863.4,-915.5L225,-486.7Q215,-480 225,-473.3L863.4,-44.5Q885,-30 885,-56L885,-904Q885,-930 863.4,-915.5Z")
    }

    /** Skip next: filled triangle pointing right, thin bar on its right. */
    val SkipNext: ImageVector by lazy {
        filled("Oud.SkipNext", "M735,-486.7L96.6,-915.5Q75,-930 75,-904L75,-56Q75,-30 96.6,-44.5L735,-473.3Q745,-480 735,-486.7Z", "M746,-44L746,-936Q746,-952 762,-952L887,-952Q903,-952 903,-936L903,-44Q903,-28 887,-28L762,-28Q746,-28 746,-44Z")
    }

    /** Play: filled triangle for the white button. */
    val Play: ImageVector by lazy {
        filled("Oud.Play", "M866.5,-501.8L298.5,-872.2Q265,-894 265,-854L265,-106Q265,-66 298.5,-87.8L866.5,-458.2Q900,-480 866.5,-501.8Z")
    }

    /** Pause: two rounded bars for the white button. */
    val Pause: ImageVector by lazy {
        filled("Oud.Pause", "M155,-86L155,-874Q155,-894 175,-894L312,-894Q332,-894 332,-874L332,-86Q332,-66 312,-66L175,-66Q155,-66 155,-86ZM628,-86L628,-874Q628,-894 648,-894L785,-894Q805,-894 805,-874L805,-86Q805,-66 785,-66L648,-66Q628,-66 628,-86Z")
    }

    /** Repeat: ring with a small handle on top and a short bar inside. */
    val Repeat: ImageVector by lazy {
        stroked("Oud.Repeat", 100.0f, listOf("M824,-401C824,-211 670,-57 480,-57C290,-57 136,-211 136,-401C136,-591 290,-745 480,-745C670,-745 824,-591 824,-401Z" to StrokeCap.Butt), "M323,-893L323,-893Q323,-952 382,-952L598,-952Q657,-952 657,-893L657,-893Q657,-834 598,-834L382,-834Q323,-834 323,-893Z", "M441,-839L441,-851Q441,-900 490,-900L490,-900Q539,-900 539,-851L539,-839Q539,-790 490,-790L490,-790Q441,-790 441,-839Z", "M441,-391L441,-588Q441,-637 490,-637L490,-637Q539,-637 539,-588L539,-391Q539,-342 490,-342L490,-342Q441,-342 441,-391Z")
    }

    // ---- list rows ----

    /** Downloaded / played: the check that sits in the 22dp green circle, 2.5dp stroke. */
    val Check: ImageVector by lazy {
        stroked("Oud.Check", 109.0f, listOf("M250,-480L420,-310L710,-630" to StrokeCap.Round), size = 22.dp)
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
}
