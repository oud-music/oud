/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package com.metrolist.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.BrowseItem
import com.metrolist.shared.model.Chip
import com.metrolist.shared.model.EpisodeItem
import com.metrolist.shared.model.HomeSection
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.PodcastItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.ui.components.ChipShelf
import com.metrolist.shared.ui.components.SongListItem
import com.metrolist.shared.ui.components.YTGridItem
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.theme.OudColors
import com.metrolist.shared.ui.theme.OudDimens
import com.metrolist.shared.ui.theme.OudSpacing
import com.metrolist.shared.ui.theme.OudTextRole
import com.metrolist.shared.ui.theme.oudColumnsFor
import com.metrolist.shared.ui.theme.oudStyle
import com.metrolist.shared.ui.screens.homeContentText
import com.metrolist.shared.viewmodels.HomeViewModel.HomeUiState

/*
 * The Oud home feed, built to the approved home sheet: one black, one green, section
 * headings at 24 bold wrapping over two lines, song rows 68 high with a 55 cover, the
 * playing row on a dark maroon surface with a white play button, two-column cards 156 wide.
 * Data and playback come from the shared view model; this file only lays it out.
 */


@Composable
fun OudHome(
    uiState: HomeUiState,
    onItemClick: (YTItem) -> Unit,
    onItemLongClick: (YTItem) -> Unit,
    onArtistClick: (String) -> Unit,
    onChipSelect: (Chip) -> Unit,
    currentSongId: String?,
    isPlaying: Boolean,
    onSectionClick: (HomeSection) -> Unit = {},
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    listState: LazyListState,
) {
    val text = homeContentText()
    val feed = uiState.data.orEmpty().ifEmpty { uiState.sections }
    val sections = remember(feed) { oudHomeSections(feed) }
    val fallbackSections =
        remember(sections, uiState.keepListening, uiState.quickPicks) {
            oudHomeSections(
                listOfNotNull(
                    uiState.keepListening
                        .takeIf { it.isNotEmpty() }
                        ?.let { HomeSection(title = text.keepListening, items = it) },
                    uiState.quickPicks
                        .takeIf { it.isNotEmpty() }
                        ?.let { HomeSection(title = text.quickPicks, items = it) },
                ),
            )
        }
    val shown = if (sections.isNotEmpty()) sections else fallbackSections
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        // Oud: the column count and the card width come from the width that is actually
        // available, not from a fixed 156dp that only fits a 360dp phone.
        val columns = oudColumnsFor(maxWidth)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = contentPadding,
        ) {
        val chips = uiState.chips.filterNot { oudIsPodcastChip(it.title) }
        if (chips.isNotEmpty()) {
            item(key = "oud_chips") {
                ChipShelf(
                    options = chips,
                    selectedOption = uiState.selectedChip,
                    onSelectionChange = { chip -> if (chip != null) onChipSelect(chip) },
                    label = { it.title },
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
        shown.forEach { section ->
            val songs = section.items.filterIsInstance<SongItem>()
            // Oud: a mix shelf is cards, the way the sheet draws a shelf of mixes, not a long
            // column of song rows.
            val asRows =
                songs.isNotEmpty() &&
                    songs.size == section.items.size &&
                    !oudIsMixSection(section.title)
            // Oud: a shelf of mixes or playlists scrolls sideways as cards with the name on the
            // artwork, the way the reference draws them.
            val asCarousel =
                section.items.size > 2 &&
                    (section.items.all { it is PlaylistItem } || oudIsMixSection(section.title))
            item(key = "h_" + section.title) {
                OudSectionHeader(
                    title = section.title,
                    subtitle = section.subtitle,
                    onShowAll = if (section.browseId != null) ({ onSectionClick(section) }) else null,
                )
            }
            if (asRows) {
                items(songs, key = { "s_" + section.title + "_" + it.id }) { song ->
                    val isCurrent = song.id == currentSongId
                    // Oud: the playing row carries the transport instead of the menu, the
                    // white circle the sheet draws on its left edge.
                    val rowTrailing: (@Composable () -> Unit)? =
                        if (isCurrent) {
                            { OudRowPlayButton(isPlaying = isPlaying) { onItemClick(song) } }
                        } else {
                            null
                        }
                    SongListItem(
                        song = song,
                        onClick = { onItemClick(song) },
                        onShowMenu = { onItemLongClick(song) },
                        onLongClick = { onItemLongClick(song) },
                        modifier =
                            Modifier
                                .padding(horizontal = OudDimens.ScreenPadding)
                                .heightIn(min = OudDimens.TrackRowHeight),
                        isCurrent = isCurrent,
                        isPlaying = isPlaying && isCurrent,
                        onArtistClick = onArtistClick,
                        showThumbnail = true,
                        artworkSize = OudDimens.TrackArtwork,
                        currentSurface = OudColors.CurrentRow,
                        trailingContent = rowTrailing,
                    )
                }
            } else if (asCarousel) {
                oudCarousel(section, onItemClick)
            } else {
                oudGridRows(section, columns, onItemClick, onItemLongClick, onArtistClick)
            }
        }
        }
    }
}

/*
 * Oud: the home page only shows a section if everything in it opens onto real songs.
 * Songs play in place, albums and artists and playlists and podcasts each have their own
 * screen in the app, and a browse card without params is the only item that lands nowhere.
 * Sections left with nothing, and repeated sections, are dropped instead of drawn dead.
 */
private fun YTItem.opensRealContent(): Boolean =
    when (this) {
        is SongItem -> !isUnavailable
        is AlbumItem, is ArtistItem, is PlaylistItem -> true
        // Oud: he does not want podcasts anywhere, so no podcast card and no episode row
        // reaches the home page at all.
        is PodcastItem, is EpisodeItem -> false
        is BrowseItem -> !params.isNullOrBlank() && title.isNotBlank()
    }

/* Oud: no podcast chip on the home page. */
private fun oudIsPodcastChip(title: String): Boolean =
    title.contains("بودكاست") || title.contains("برامج") || title.contains("podcast", ignoreCase = true)

/* Oud: the small grey type line above a card's title, the way the reference draws it. */
private fun oudTypeLabel(item: YTItem): String? =
    when (item) {
        is AlbumItem -> "ألبوم"
        is SongItem -> if (item.isPodcast) "بودكاست" else "أغنية"
        is ArtistItem -> "فنان"
        is PlaylistItem -> "قائمة أغانٍ"
        is PodcastItem -> "بودكاست"
        is EpisodeItem -> "حلقة"
        is BrowseItem -> null
    }

/* Oud: a mix shelf gets cards instead of rows. */
private fun oudIsMixSection(title: String): Boolean = title.contains("ميكس") || title.contains("mix", ignoreCase = true)

private fun oudHomeSections(feed: List<HomeSection>): List<HomeSection> {
    val seen = mutableSetOf<String>()
    val kept = feed.mapNotNull { section ->
        if (section.title.isBlank()) return@mapNotNull null
        // Oud: the moods-and-genres grid is gone from his home, every card and every tile.
        if (section.isCategoryComponent) return@mapNotNull null
        // Oud: a browse tile outside the moods-and-genres grid is an entry point, not content,
        // so it is not drawn on the home page at all.
        val items =
            section.items.filter { item ->
                if (item is BrowseItem && !section.isCategoryComponent) {
                    false
                } else {
                    item.opensRealContent()
                }
            }
        if (items.isEmpty()) return@mapNotNull null
        val key = items.joinToString(",") { it.id }
        if (!seen.add(key)) return@mapNotNull null
        if (items.size == section.items.size) section else section.copy(items = items)
    }
    // Oud: his home ends at the albums-and-singles shelf. Nothing after it is drawn.
    val albumsIndex = kept.indexOfLast { it.title.contains("ألبومات") }
    return if (albumsIndex >= 0) kept.subList(0, albumsIndex + 1).toList() else kept
}

@Composable
private fun OudRowPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isPlaying) MetrolistIcons.Default.Pause else MetrolistIcons.Rounded.PlayArrow,
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier.size(22.dp),
        )
    }
}


// Oud: browse and genre tiles were a grey square with the same palette icon on every one of
// them, which is what made the bottom of the feed look dead. Each one is now its own colour
// with its own name on it, and it still opens the same browse screen.
private val OudBrowsePalette =
    listOf(
        Color(0xFF1E3A5F),
        Color(0xFF4A1E3A),
        Color(0xFF2D4A1E),
        Color(0xFF4A3A1E),
        Color(0xFF1E4A4A),
        Color(0xFF3A1E4A),
        Color(0xFF4A1E1E),
        Color(0xFF23324A),
    )

private fun oudBrowseColor(id: String): Color = OudBrowsePalette[(id.hashCode() and Int.MAX_VALUE) % OudBrowsePalette.size]

@Composable
private fun OudBrowseCard(
    item: BrowseItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = remember(item.id) { oudBrowseColor(item.id) }
    Box(
        modifier =
            modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(color)
                .clickable(onClick = onClick)
                .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = item.title,
            color = Color.White,
            fontSize = 15.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/* Oud: a sideways shelf of 150 cards with the name on the artwork. */
private fun LazyListScope.oudCarousel(
    section: HomeSection,
    onItemClick: (YTItem) -> Unit,
) {
    item(key = "c_" + section.title) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(section.items, key = { it.id }) { item ->
                OudArtworkCard(
                    item = item,
                    onClick = { onItemClick(item) },
                    modifier = Modifier.width(150.dp),
                )
            }
        }
    }
}

@Composable
private fun OudArtworkCard(
    item: YTItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF282828))
                .clickable(onClick = onClick),
    ) {
        AsyncImage(
            url = item.thumbnail,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        // The name sits on the artwork, so it needs a dark floor under it to stay readable.
        Box(
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))),
        )
        Text(
            text = item.title,
            color = Color.White,
            fontSize = 15.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
        )
    }
}

/* Two columns of 156 cards, 16 apart, the grid the sheet repeats everywhere. */
private fun LazyListScope.oudGridRows(
    section: HomeSection,
    columns: Int,
    onItemClick: (YTItem) -> Unit,
    onItemLongClick: (YTItem) -> Unit,
    onArtistClick: (String) -> Unit,
) {
    val rows = section.items.chunked(columns.coerceAtLeast(1))
    items(rows.size, key = { "g_" + section.title + "_" + it }) { index ->
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OudDimens.ScreenPadding, vertical = OudSpacing.xxs),
            horizontalArrangement = Arrangement.spacedBy(OudSpacing.sm),
        ) {
            rows[index].forEach { item ->
                // Oud: every card on the home screen opens its item. Passing a null click here is
                // what made the grid sections feel dead on the device.
                if (item is BrowseItem) {
                    OudBrowseCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    YTGridItem(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongClick = { onItemLongClick(item) },
                        onShowMenu = onItemLongClick,
                        onArtistClick = onArtistClick,
                        modifier = Modifier.weight(1f),
                        squareArtwork = true,
                        largeText = true,
                        topLabel = oudTypeLabel(item),
                    )
                }
            }
            if (rows[index].size == 1) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun OudSectionHeader(
    title: String,
    subtitle: String?,
    onShowAll: (() -> Unit)? = null,
) {
    // Oud: the heading wraps over two lines at full size the way the sheet draws it, instead
    // of shrinking to fit one line.
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = OudDimens.ScreenPadding,
                    end = OudDimens.ScreenPadding,
                    top = OudSpacing.lg,
                    bottom = OudSpacing.xs,
                ),
    ) {
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = OudColors.SecondaryText,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                color = OudColors.PrimaryText,
                style = oudStyle(OudTextRole.HomeHeading),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onShowAll != null) {
                Text(
                    text = "عرض الكل",
                    color = OudColors.SecondaryText,
                    style = oudStyle(OudTextRole.ArtistName),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.clickable(onClick = onShowAll).padding(start = 12.dp),
                )
            }
        }
    }
}
