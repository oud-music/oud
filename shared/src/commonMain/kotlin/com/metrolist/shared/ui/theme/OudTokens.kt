/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

package com.metrolist.shared.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color

/*
 * Oud design tokens.
 *
 * One place for every number the app draws with. A screen reads a token; it does not
 * write a hex value, a font size or a gap of its own. Changing a token here changes
 * every screen that already uses it.
 *
 * The scale is the one agreed for Oud: 4dp steps, a 24/20/16/14/12/11 type scale with a
 * matching line height per role, six base colours plus the functional ones, and a column
 * count that comes from the width available rather than from the device name.
 */

object OudColors {
    val Background = Color(0xFF121212)
    val Surface = Color(0xFF242424)
    val Elevated = Color(0xFF333333)

    // Accent is a signal, not decoration: play, the current track, the selected chip.
    val Accent = Color(0xFF1ED760)
    val AccentPressed = Color(0xFF18A94A)
    val OnAccent = Color(0xFF101010)

    val PrimaryText = Color(0xFFFFFFFF)
    val SecondaryText = Color(0xFFB3B3B3)

    val Divider = Color(0xFF383838)
    val Disabled = Color(0xFF777777)

    val Error = Color(0xFFF15E6C)
    val Overlay = Color(0x99000000)

    // Loading placeholders: a shaped block, never a spinner in the middle of a list.
    val Skeleton = Color(0xFF1E1E1E)
    val SkeletonHighlight = Color(0xFF262626)

    // The row that is playing right now sits on its own tinted surface.
    val CurrentRow = Color(0xFF3A1F22)
}

/** 4dp scale. Every gap in the app comes from here. */
object OudSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 40.dp
}

object OudDimens {
    val ScreenPadding = 16.dp
    val SectionSpacing = 24.dp
    val ItemSpacing = 12.dp
    val CardPadding = 12.dp

    val AlbumListHeight = 64.dp
    val TrackRowHeight = 64.dp
    val MiniPlayerHeight = 64.dp
    val BottomNavigationHeight = 64.dp

    val AlbumArtwork = 48.dp
    val TrackArtwork = 48.dp

    val IconSize = 24.dp
    val TouchTarget = 48.dp
    val ChipHeight = 32.dp

    val ArtworkCorner = 4.dp
    val MiniProgressHeight = 2.dp

    const val MaxAlbumColumns = 6
}

/**
 * The type scale. Size and line height are always a pair, and Arabic gets 4sp more line
 * height in the same role: the script needs the room, and a fixed box clips its marks.
 */
enum class OudTextRole(
    val sizeSp: Float,
    val lineHeightSp: Float,
    val weight: FontWeight,
) {
    Display(28f, 36f, FontWeight.Bold),
    HomeHeading(24f, 32f, FontWeight.Bold),
    SectionHeading(20f, 28f, FontWeight.Bold),
    PlaylistTitle(16f, 24f, FontWeight.Medium),
    TrackTitle(14f, 20f, FontWeight.Medium),
    ArtistName(12f, 18f, FontWeight.Normal),
    Metadata(11f, 16f, FontWeight.Normal),
}

/** Sizes stay in sp so the phone's font-scale setting still moves the whole app. */
fun oudTextStyle(
    role: OudTextRole,
    arabic: Boolean,
): TextStyle =
    TextStyle(
        fontWeight = role.weight,
        fontSize = role.sizeSp.sp,
        lineHeight = (role.lineHeightSp + if (arabic) 4f else 0f).sp,
    )

@Composable
fun oudIsArabic(): Boolean = Locale.current.language == "ar"

/** Shorthand for screens: `style = oudStyle(OudTextRole.SectionHeading)`. */
@Composable
fun oudStyle(role: OudTextRole): TextStyle = oudTextStyle(role, oudIsArabic())

/**
 * Columns come from the width that is actually available, not from a device bucket: the
 * same phone in landscape, a foldable and a tablet all get the right answer from one
 * function. Card width follows the spec formula W = (W - 2P - (N-1)G) / N.
 */
fun oudColumnsFor(availableWidth: Dp): Int =
    when {
        availableWidth < 600.dp -> 2
        availableWidth < 840.dp -> 3
        else -> minOf(OudDimens.MaxAlbumColumns, 4 + ((availableWidth.value - 840f) / 240f).toInt())
    }

fun oudCardWidth(
    availableWidth: Dp,
    columns: Int,
): Dp =
    (availableWidth - OudDimens.ScreenPadding * 2 - OudSpacing.sm * (columns - 1)) /
        columns.coerceAtLeast(1)
