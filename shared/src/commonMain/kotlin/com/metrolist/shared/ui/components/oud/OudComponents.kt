/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

package com.metrolist.shared.ui.components.oud

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.OudIcons

/** Oud palette, the single source for the shared building blocks. */
object OudColors {
    val Background = Color(0xFF121212)
    val Surface = Color(0xFF1F1F1F)
    val SurfaceRaised = Color(0xFF333333)
    val TextPrimary = Color.White
    val TextSecondary = Color(0xFFB3B3B3)
    val Accent = Color(0xFF1ED760)
    val Divider = Color(0xFF3E3E3E)
}

/**
 * A song row: artwork on the start edge, title and artist, a played check and an
 * overflow menu. Used by home, library, playlists and mixes.
 */
@Composable
fun OudListRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    artworkUrl: String? = null,
    isCurrent: Boolean = false,
    isPlayed: Boolean = false,
    showArtwork: Boolean = true,
    onClick: () -> Unit = {},
    onMoreClick: (() -> Unit)? = null,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showArtwork) {
            Box(
                Modifier
                    .size(55.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(OudColors.SurfaceRaised),
            ) {
                if (artworkUrl != null) {
                    AsyncImage(
                        url = artworkUrl,
                        contentDescription = null,
                        modifier = Modifier.size(55.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            Text(
                text = title,
                color = if (isCurrent) OudColors.Accent else OudColors.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = OudColors.TextSecondary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (isPlayed) {
            Box(
                modifier = Modifier.size(22.dp).clip(CircleShape).background(OudColors.Accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = OudIcons.Check,
                    contentDescription = null,
                    tint = OudColors.Background,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
        }
        if (onMoreClick != null) {
            Icon(
                imageVector = OudIcons.MoreVert,
                contentDescription = null,
                tint = OudColors.TextSecondary,
                modifier = Modifier.size(22.dp).clickable(onClick = onMoreClick),
            )
        }
    }
}

/**
 * Section heading. With a subtitle it renders the two-line variant (small grey
 * line above a heavy title), otherwise just the heavy title.
 */
@Composable
fun OudSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (onAction != null) Modifier.clickable(onClick = onAction) else Modifier)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = OudColors.TextSecondary,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
        }
        Text(
            text = title,
            color = OudColors.TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Filter pill. Selected is solid green with dark text, the rest a dark surface. */
@Composable
fun OudPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .height(41.dp)
                .clip(CircleShape)
                .background(if (selected) OudColors.Accent else OudColors.SurfaceRaised)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (selected) OudColors.Background else OudColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

/** Square card used for mixes, albums and playlists in horizontal rows. */
@Composable
fun OudMediaCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    artworkUrl: String? = null,
    size: Dp = 156.dp,
    onClick: () -> Unit = {},
) {
    Column(modifier.width(size).clickable(onClick = onClick)) {
        Box(
            Modifier
                .size(size)
                .clip(RoundedCornerShape(8.dp))
                .background(OudColors.SurfaceRaised),
        ) {
            if (artworkUrl != null) {
                AsyncImage(
                    url = artworkUrl,
                    contentDescription = null,
                    modifier = Modifier.size(size),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            color = OudColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = OudColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

data class OudTab(
    val label: String,
    val icon: ImageVector,
    val iconOutlined: ImageVector = icon,
)

/**
 * The floating bottom bar: content scrolls behind it, a scrim fades it out, and the
 * panel itself sits 11dp in from each side with 10dp top corners, running to the
 * bottom edge. Icons and labels are white; the selected tab is the filled icon.
 */
@Composable
fun OudBottomBar(
    tabs: List<OudTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                    ),
                ),
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 11.dp)
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                    .background(Color(0xD61E1E1E))
                    .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                Column(
                    modifier = Modifier.weight(1f).clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = if (selected) tab.icon else tab.iconOutlined,
                        contentDescription = tab.label,
                        tint = OudColors.TextPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tab.label,
                        color = OudColors.TextPrimary,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
