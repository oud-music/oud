/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

package com.metrolist.shared.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.icons.OudIcons

/**
 * Oud player screen, upper section: header, artwork, lyric preview, title row,
 * progress, transport controls and the utility row. Everything comes from plain
 * state so the screen can be rendered and tested without a player instance.
 */
@Composable
fun OudPlayer(
    title: String,
    artist: String,
    artworkUrl: String?,
    accent: Color,
    sourceLabel: String,
    modifier: Modifier = Modifier,
    contextLabel: String = "سماع من قائمة الأغاني",
    lyricsLine: String? = null,
    positionMs: Long = 0L,
    durationMs: Long = 0L,
    isPlaying: Boolean = true,
    shuffleOn: Boolean = false,
    repeatOn: Boolean = false,
    onCollapse: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    onClose: () -> Unit = {},
    onSeek: (Float) -> Unit = {},
    onTogglePlay: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onToggleShuffle: () -> Unit = {},
    onToggleRepeat: () -> Unit = {},
    onOpenQueue: () -> Unit = {},
    onOpenMenu: () -> Unit = {},
    onOpenConnect: () -> Unit = {},
) {
    val background =
        Brush.verticalGradient(
            0f to accent.copy(alpha = 0.92f),
            0.42f to accent.copy(alpha = 0.55f),
            0.78f to Color(0xFF121212),
            1f to Color(0xFF121212),
        )
    Column(modifier.fillMaxSize().background(background)) {
        PlayerHeader(contextLabel = contextLabel, sourceLabel = sourceLabel, onCollapse = onCollapse)

        Box(
            modifier =
                Modifier
                    // Oud: 58dp margins on a 411dp screen leave the cover 295dp wide, measured
                    // from the Spotify screenshot.
                    .align(Alignment.CenterHorizontally)
                    .requiredWidth(295.dp)
                    .padding(top = 10.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.35f)),
        ) {
            if (artworkUrl != null) {
                AsyncImage(
                    url = artworkUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        if (!lyricsLine.isNullOrBlank()) {
            Text(
                text = lyricsLine,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 18.dp),
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Spacer(Modifier.height(24.dp))
        }

        TitleRow(title = title, artist = artist, onAddToPlaylist = onAddToPlaylist, onClose = onClose)

        ProgressRow(positionMs = positionMs, durationMs = durationMs, onSeek = onSeek)

        TransportRow(
            isPlaying = isPlaying,
            shuffleOn = shuffleOn,
            repeatOn = repeatOn,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            onPrevious = onPrevious,
            onToggleShuffle = onToggleShuffle,
            onToggleRepeat = onToggleRepeat,
        )

        UtilityRow(onOpenQueue = onOpenQueue, onOpenMenu = onOpenMenu, onOpenConnect = onOpenConnect)
    }
}

@Composable
private fun PlayerHeader(
    contextLabel: String,
    sourceLabel: String,
    onCollapse: () -> Unit,
) {
    // Oud: the collapse chevron sits on the right and the overflow dots on the left, exactly
    // as the Spotify player places them, in Arabic too.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = contextLabel,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = sourceLabel,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = MetrolistIcons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.align(Alignment.CenterEnd).size(26.dp),
        )
    }
    }
}

@Composable
private fun TitleRow(
    title: String,
    artist: String,
    onAddToPlaylist: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier =
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MetrolistIcons.Filled.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Icon(
                imageVector = MetrolistIcons.Filled.Close,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.size(16.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProgressRow(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Float) -> Unit,
) {
    val fraction = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.24f))) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
        Spacer(Modifier.height(6.dp))
        // Oud: elapsed on the left and the total on the right, as Spotify shows them, in Arabic too.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(positionMs), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                Text(formatTime(durationMs), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun TransportRow(
    isPlaying: Boolean,
    shuffleOn: Boolean,
    repeatOn: Boolean,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
) {
    // Oud: the transport reads left to right in Arabic too, so shuffle stays on the left and
    // repeat on the right, and the arrows keep their direction.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = OudIcons.Shuffle,
            contentDescription = null,
            tint = if (shuffleOn) Color(0xFF1ED760) else Color.White,
            modifier = Modifier.size(24.dp),
        )
        Icon(
            imageVector = OudIcons.SkipPrevious,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
        )
        Box(
            modifier = Modifier.size(64.dp).clip(CircleShape).background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) OudIcons.Pause else OudIcons.Play,
                contentDescription = null,
                tint = Color(0xFF121212),
                modifier = Modifier.size(24.dp),
            )
        }
        Icon(
            imageVector = OudIcons.SkipNext,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
        )
        Icon(
            imageVector = OudIcons.Repeat,
            contentDescription = null,
            tint = if (repeatOn) Color(0xFF1ED760) else Color.White,
            modifier = Modifier.size(24.dp),
        )
    }
    }
}

@Composable
private fun UtilityRow(
    onOpenQueue: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenConnect: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = MetrolistIcons.AutoMirrored.Rounded.QueueMusic,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(24.dp),
        )
        Icon(
            imageVector = MetrolistIcons.Rounded.MoreVert,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(22.dp),
        )
        Icon(
            imageVector = MetrolistIcons.Outlined.Cast,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(22.dp),
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
