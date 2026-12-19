/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package com.metrolist.android.ui.screens

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.model.Chip
import com.metrolist.shared.model.HomeSection
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.ui.components.ChipShelf
import com.metrolist.shared.ui.components.SongListItem
import com.metrolist.shared.ui.components.YTGridItem
import com.metrolist.shared.ui.screens.homeContentText
import com.metrolist.shared.viewmodels.HomeViewModel.HomeUiState

/*
 * The Oud home feed, built to the design sheet: one black, one green, section
 * headers at 24 bold, song rows 68 high with a 48 cover, two-column cards 156
 * wide. Data and playback come from the shared view model; this file only lays
 * it out.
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
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    listState: LazyListState,
) {
    val text = homeContentText()
    val feed = uiState.data.orEmpty().ifEmpty { uiState.sections }
    val sections =
        feed.filter { it.items.isNotEmpty() }.ifEmpty {
            listOfNotNull(
                uiState.keepListening
                    .takeIf { it.isNotEmpty() }
                    ?.let { HomeSection(title = text.keepListening, items = it) },
                uiState.quickPicks
                    .takeIf { it.isNotEmpty() }
                    ?.let { HomeSection(title = text.quickPicks, items = it) },
            )
        }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
    ) {
        if (uiState.chips.isNotEmpty()) {
            item(key = "oud_chips") {
                ChipShelf(
                    options = uiState.chips,
                    selectedOption = uiState.selectedChip,
                    onSelectionChange = { chip -> if (chip != null) onChipSelect(chip) },
                    label = { it.title },
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
        sections.forEach { section ->
            val songs = section.items.filterIsInstance<SongItem>()
            val asRows = songs.isNotEmpty() && songs.size == section.items.size
            item(key = "h_" + section.title) {
                OudSectionHeader(section.title)
            }
            if (asRows) {
                items(songs, key = { "s_" + section.title + "_" + it.id }) { song ->
                    SongListItem(
                        song = song,
                        onClick = { onItemClick(song) },
                        onShowMenu = { onItemLongClick(song) },
                        onLongClick = { onItemLongClick(song) },
                        modifier =
                            Modifier
                                .padding(horizontal = 16.dp)
                                .heightIn(min = 68.dp),
                        isCurrent = song.id == currentSongId,
                        isPlaying = isPlaying && song.id == currentSongId,
                        onArtistClick = onArtistClick,
                        showThumbnail = true,
                    )
                }
            } else {
                oudGridRows(section, onItemClick, onItemLongClick, onArtistClick)
            }
        }
    }
}

/* Two columns of 156 cards, 16 apart, the grid the sheet repeats everywhere. */
private fun LazyListScope.oudGridRows(
    section: HomeSection,
    onItemClick: (YTItem) -> Unit,
    onItemLongClick: (YTItem) -> Unit,
    onArtistClick: (String) -> Unit,
) {
    val rows = section.items.chunked(2)
    items(rows.size, key = { "g_" + section.title + "_" + it }) { index ->
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            rows[index].forEach { item ->
                // Oud: every card on the home screen opens its item. Passing a null click here is
                // what made the grid sections feel dead on the device.
                YTGridItem(
                    item = item,
                    onClick = { onItemClick(item) },
                    onLongClick = { onItemLongClick(item) },
                    onShowMenu = onItemLongClick,
                    onArtistClick = onArtistClick,
                    modifier = Modifier.weight(1f),
                    squareArtwork = true,
                )
            }
            if (rows[index].size == 1) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun OudSectionHeader(title: String) {
    // Oud: a section title never gets cut with an ellipsis. It starts at 24sp and steps down
    // to 16sp until the whole line fits, the way Spotify shrinks its section headings.
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
    ) {
        val measurer = rememberTextMeasurer()
        val available = constraints.maxWidth
        val size =
            remember(title, available) {
                var chosen = 24f
                for (candidate in 24 downTo 16) {
                    val measured =
                        measurer.measure(
                            text = title,
                            style = TextStyle(fontSize = candidate.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                    if (measured.size.width <= available) {
                        chosen = candidate.toFloat()
                        break
                    }
                }
                chosen.sp
            }
        Text(
            text = title,
            color = Color.White,
            fontSize = size,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}
