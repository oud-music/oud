/**
 * Oud Project (C) 2026
 * Licensed under GPL-3.0 | Based on Metrolist, see git history for contributors
 */

package com.metrolist.shared.ui.player

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.ic_heart
import com.metrolist.shared.generated.resources.ic_heart_filled
import com.metrolist.shared.generated.resources.ic_cast
import com.metrolist.shared.generated.resources.ic_lyrics
import com.metrolist.shared.generated.resources.ic_more_vert
import com.metrolist.shared.generated.resources.ic_pause
import com.metrolist.shared.generated.resources.ic_play
import com.metrolist.shared.generated.resources.ic_queue
import com.metrolist.shared.generated.resources.ic_share
import com.metrolist.shared.generated.resources.ic_shuffle
import com.metrolist.shared.generated.resources.ic_skip_next
import com.metrolist.shared.generated.resources.ic_skip_previous
import com.metrolist.shared.generated.resources.ic_timer
import com.metrolist.shared.ui.icons.MetrolistIcons
import org.jetbrains.compose.resources.painterResource

/*
 * The Oud player controls, drawn the way the reference draws them: five transport buttons
 * with one large white circle in the middle, three icons along the bottom, and a plus and a
 * close beside the title. They sit on PlayerLayout, which is what the device draws.
 */

private val OudControlIcon = Color.White
private val OudControlAccent = Color(0xFF1ED760)

@Composable
fun OudTransportRow(
    isPlaying: Boolean,
    isLoading: Boolean,
    isShuffleOn: Boolean,
    onToggleShuffle: (() -> Unit)?,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSleepTimer: () -> Unit,
    modifier: Modifier = Modifier,
    // Oud: the design system's 4dp grid and 16dp margin, and the reference's proportions: the
    // side icons sit at roughly a third of the play circle, not the half they did before.
    playButtonSize: Dp = 64.dp,
    iconSize: Dp = 24.dp,
) {
    // The reference keeps shuffle on the left and the timer on the right in an Arabic layout
    // too, so this row does not mirror with the language.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { onToggleShuffle?.invoke() },
                enabled = onToggleShuffle != null,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_shuffle),
                    contentDescription = null,
                    // Oud: his sheet carries its own colour, so no tint here.
                    tint = Color.Unspecified,
                    modifier = Modifier.size(iconSize),
                )
            }
            IconButton(onClick = onPrevious) {
                Icon(
                    painter = painterResource(Res.drawable.ic_skip_previous),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(iconSize),
                )
            }
            Box(
                modifier =
                    Modifier
                        .size(playButtonSize)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), color = Color.Black)
                } else {
                    // Oud: his play shape; the sheet has no pause, so the pause stays Material.
                    if (isPlaying) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_pause),
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(28.dp),
                        )
                    } else {
                        // Oud: his play icon carries the white disc and the dark triangle itself.
                        Image(
                            painter = painterResource(Res.drawable.ic_play),
                            contentDescription = null,
                            modifier = Modifier.size(playButtonSize),
                        )
                    }
                }
            }
            IconButton(onClick = onNext) {
                Icon(
                    painter = painterResource(Res.drawable.ic_skip_next),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(iconSize),
                )
            }
            IconButton(onClick = onSleepTimer) {
                // Oud: the reference draws a stopwatch here, not a crescent.
                Icon(
                    painter = painterResource(Res.drawable.ic_timer),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

/** Three icons along the bottom of the player: the queue, share, and the device. */
@Composable
fun OudPlayerBottomRow(
    onOpenQueue: () -> Unit,
    onShare: () -> Unit,
    onOpenDevice: (() -> Unit)?,
    // The phone player had the three-dot menu only in this row. It stays here as the first
    // icon, because the player menu is now the only place repeat and lyrics can be reached.
    onShowMenu: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onShowMenu != null) {
                IconButton(onClick = onShowMenu) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_more_vert),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
            IconButton(onClick = onOpenQueue) {
                // Oud: the reference's first bottom icon is a queue, not a hamburger menu.
                Icon(
                    painter = painterResource(Res.drawable.ic_queue),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(iconSize),
                )
            }
            IconButton(onClick = onShare) {
                Icon(
                    painter = painterResource(Res.drawable.ic_share),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(iconSize),
                )
            }
            IconButton(onClick = { onOpenDevice?.invoke() }, enabled = onOpenDevice != null) {
                Icon(
                    painter = painterResource(Res.drawable.ic_cast),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

/**
 * The heart and the lyrics buttons that sit beside the title. The heart likes and unlikes the
 * song and fills in the accent green when it is liked; the lyrics button opens the lyrics and
 * takes them away again.
 */
@Composable
fun OudLikeLyricsRow(
    isLiked: Boolean,
    onToggleLike: () -> Unit,
    onLyrics: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleLike) {
                // Oud: the heart is empty until the song is liked, then it fills in the accent
                // green; every other icon keeps the plain white line colour.
                Icon(
                    painter =
                        painterResource(
                            if (isLiked) Res.drawable.ic_heart_filled else Res.drawable.ic_heart,
                        ),
                    contentDescription = null,
                    tint = if (isLiked) OudControlAccent else Color.Unspecified,
                    modifier = Modifier.size(iconSize),
                )
            }
            IconButton(onClick = onLyrics) {
                Icon(
                    painter = painterResource(Res.drawable.ic_lyrics),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}
