/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.cd_playback_position
import com.metrolist.shared.generated.resources.live
import com.metrolist.shared.generated.resources.playback_position_time
import com.metrolist.shared.playback.PendingSeekPosition
import com.metrolist.shared.playback.interpolatePlaybackPosition
import com.metrolist.shared.ui.components.LiveBadge
import com.metrolist.shared.ui.components.sliders.MetroProgressTransitionState
import com.metrolist.shared.ui.components.sliders.PlaybackProgressSlider
import com.metrolist.shared.ui.components.sliders.collectPlaybackDisplayState
import com.metrolist.shared.ui.components.sliders.progressAtPixel
import com.metrolist.shared.ui.components.sliders.progressStepDelayMs
import com.metrolist.shared.ui.components.sliders.rememberPendingSeekPosition
import com.metrolist.shared.ui.haptics.HapticEvent
import com.metrolist.shared.ui.haptics.rememberMetrolistHaptics
import com.metrolist.shared.utils.Logger
import com.metrolist.shared.utils.formatDuration
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.time.TimeSource

@Composable
internal fun PlayerProgressSlider(
    viewModel: PlayerViewModel,
    duration: Long,
    isPlaying: Boolean,
    textBackgroundColor: Color,
    canSeek: Boolean,
    isCasting: Boolean,
    songId: String? = null,
    showTimers: Boolean = true,
    progressColor: Color? = null,
    // Oud: the mock-up sets the elapsed and total times at 10sp.
    timerTextStyle: TextStyle = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
    isLive: Boolean = false,
) {
    val active = LocalPlayerContentActive.current
    val positionActive = LocalPlayerPositionActive.current
    var trackWidthPx by remember { mutableIntStateOf(0) }
    val progressWidthPx = trackWidthPx
    val sampledPositionState = key(songId) { viewModel.currentPosition.collectWhilePlayerActive(positionActive) }
    val playbackSpeed by viewModel.playbackSpeed.collectWhilePlayerActive(positionActive)
    val interpolationSpeed = if (isCasting) 1f else playbackSpeed
    val isPlaybackLoading by viewModel.isPlaybackLoading.collectWhilePlayerActive(positionActive)
    val isProgressAnimating = active && isPlaying && !isPlaybackLoading && !isLive
    val latestSpeed by rememberUpdatedState(interpolationSpeed)
    val latestDuration by rememberUpdatedState(duration)
    val stepDelayMs = progressStepDelayMs(duration, progressWidthPx, interpolationSpeed)
    val displayedPositionState =
        produceState(
            viewModel.currentPosition.value,
            songId,
            positionActive,
            duration,
            interpolationSpeed,
            isProgressAnimating,
            stepDelayMs,
        ) {
            value = viewModel.currentPosition.value
            if (!positionActive) return@produceState
            if (isProgressAnimating) {
                var sampledPosition = viewModel.currentPosition.value
                var sampleMark = TimeSource.Monotonic.markNow()
                while (true) {
                    val newSample = viewModel.currentPosition.value
                    if (newSample != sampledPosition) {
                        sampledPosition = newSample
                        sampleMark = TimeSource.Monotonic.markNow()
                    }
                    value =
                        interpolatePlaybackPosition(
                            sampledPositionMs = sampledPosition,
                            elapsedRealtimeMs = sampleMark.elapsedNow().inWholeMilliseconds,
                            playbackSpeed = latestSpeed,
                            durationMs = latestDuration,
                        )
                    if (stepDelayMs <= 50L) {
                        delay(stepDelayMs)
                    } else {
                        withTimeoutOrNull(stepDelayMs) {
                            viewModel.currentPosition.first { it != sampledPosition && abs(it - value) >= 1_000L }
                        }
                    }
                }
            } else {
                viewModel.currentPosition.collect { value = it }
            }
        }
    // Read the rendered clock when the slider requests it, including the frame that acknowledges a seek.
    val progress = {
        if (isLive) {
            1f
        } else if (duration > 0L) {
            progressAtPixel(displayedPositionState.value.toFloat() / duration, progressWidthPx)
        } else {
            0f
        }
    }
    val currentSecond by key(songId) {
        viewModel.currentPosition.collectPlaybackDisplayState(positionActive) { it.coerceAtLeast(0L) / 1_000L }
    }
    val bufferedProgress by viewModel.bufferedProgress.collectPlaybackDisplayState(positionActive) {
        progressAtPixel(it, progressWidthPx)
    }
    var sliderValue by remember(songId, duration, isLive) { mutableFloatStateOf(0f) }
    var isDraggingSlider by remember(songId, duration, isLive) { mutableStateOf(false) }
    var pendingSeek by rememberPendingSeekPosition(
        songId = songId,
        durationMs = duration,
        enabled = canSeek && !isLive && duration > 0L,
        position = { sampledPositionState.value },
        renderedPosition = { displayedPositionState.value },
    )
    val hapticManager = rememberMetrolistHaptics()
    val displayedSecond =
        when {
            isDraggingSlider -> (sliderValue.toDouble() * duration).toLong() / 1_000L
            pendingSeek != null -> pendingSeek!!.targetMs / 1_000L
            else -> currentSecond
        }
    val elapsedText = remember(displayedSecond) { formatDuration(displayedSecond * 1_000L) }
    val durationText = remember(duration) { formatDuration(duration) }
    val positionLabel = stringResource(Res.string.cd_playback_position)
    val liveLabel = stringResource(Res.string.live)
    val timeDescription =
        if (isLive) {
            stringResource(Res.string.playback_position_time, elapsedText, liveLabel)
        } else {
            stringResource(Res.string.playback_position_time, elapsedText, durationText)
        }

    val metroTransitionState = remember { MetroProgressTransitionState() }
    val occurrenceId by viewModel.currentTrackOccurrenceId.collectWhilePlayerActive(positionActive)
    key(songId, isLive) {
        // Oud: the reference keeps the progress left to right even in an Arabic layout - elapsed
        // on the left, total on the right, the fill growing from the left edge. Measured on the
        // phone: with the row right to left the bar filled from the right and the numbers swapped.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        PlaybackProgressSlider(
            songId = occurrenceId,
            metroTransitionState = metroTransitionState,
            // Oud: the mock-up draws the progress line at 1.5dp.
            trackThicknessDp = 1.5f,
            modifier =
                Modifier
                    // Oud: the bar runs from one edge of the frame to the other, so it draws
                    // wider than the padded column it sits in, by the column's own margin.
                    .bleedHorizontal(16.dp)
                    .onSizeChanged { trackWidthPx = it.width }
                    .semantics {
                        contentDescription = positionLabel
                        stateDescription = timeDescription
                    },
            // Only seed in composition; subsequent samples update SliderState through the provider.
            value = if (isLive) 1f else remember { progress() },
            valueProvider = {
                if (isLive) {
                    1f
                } else if (isDraggingSlider) {
                    sliderValue
                } else {
                    pendingSeek?.let { it.targetMs.toFloat() / duration } ?: progress()
                }
            },
            onValueChange = { newValue ->
                if (canSeek && !isLive && duration > 0L) {
                    pendingSeek = null
                    isDraggingSlider = true
                    sliderValue = newValue
                }
            },
            onValueChangeFinished = {
                if (isDraggingSlider && canSeek && !isLive && duration > 0L) {
                    Logger.d("Haptics", "Trigger PlayerScreen slider release value=$sliderValue")
                    hapticManager.perform(HapticEvent.CONFIRM)
                    val seek =
                        PendingSeekPosition(
                            targetMs = (sliderValue.coerceIn(0f, 1f).toDouble() * duration).toLong(),
                            previousPositionMs = viewModel.currentPosition.value,
                        )
                    if (viewModel.seekTo(sliderValue, duration, songId)) pendingSeek = seek
                }
                isDraggingSlider = false
            },
            enabled = canSeek && !isLive && duration > 0L,
            showThumb = true,
            isPlaying = isPlaying && !isPlaybackLoading,
            bufferedFraction = if (isLive) 1f else bufferedProgress,
            animate = active,
            colors =
                if (isLive) {
                    val activeColor = progressColor ?: MaterialTheme.colorScheme.primary
                    val inactiveColor = activeColor.copy(alpha = 0.24f)
                    SliderDefaults.colors(
                        thumbColor = activeColor,
                        activeTrackColor = activeColor,
                        inactiveTrackColor = inactiveColor,
                        disabledThumbColor = activeColor,
                        disabledActiveTrackColor = activeColor,
                        disabledInactiveTrackColor = inactiveColor,
                    )
                } else {
                    val activeColor = progressColor ?: MaterialTheme.colorScheme.primary
                    val inactive = activeColor.copy(alpha = activeColor.alpha * (77f / 255f))
                    SliderDefaults.colors(
                        thumbColor = activeColor,
                        activeTrackColor = activeColor,
                        inactiveTrackColor = inactive,
                        disabledThumbColor = activeColor,
                        disabledActiveTrackColor = activeColor,
                        disabledInactiveTrackColor = inactive,
                    )
                },
        )
        }
    }

    if (showTimers) {
        // Oud: the numbers follow the bar, so this row is left to right as well - elapsed on the
        // left, total on the right. It sat outside the bar's direction provider, which is why the
        // numbers stayed mirrored after the bar itself was fixed.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isLive) {
                LiveBadge()
                Text(
                    text = elapsedText,
                    style = timerTextStyle,
                    color = textBackgroundColor.copy(alpha = 0.75f),
                )
            } else {
                // Oud: elapsed on the left, total on the right, the way the reference does it.
                // Measured on the phone, not assumed: with the total as the first child it drew
                // on the left, so this row lays out left to right here and elapsed goes first.
                Text(
                    text = elapsedText,
                    style = timerTextStyle,
                    color = textBackgroundColor.copy(alpha = 0.75f),
                )
                Text(
                    text = durationText,
                    style = timerTextStyle,
                    color = textBackgroundColor.copy(alpha = 0.75f),
                )
            }
        }
        }
    }
}

/** Oud: lets a child draw [amount] wider on each side than the padded column it sits in. */
private fun Modifier.bleedHorizontal(amount: Dp): Modifier =
    layout { measurable, constraints ->
        val px = amount.roundToPx()
        val width = constraints.maxWidth + px * 2
        val placeable =
            measurable.measure(
                Constraints(
                    minWidth = width,
                    maxWidth = width,
                    minHeight = constraints.minHeight,
                    maxHeight = constraints.maxHeight,
                ),
            )
        layout(constraints.maxWidth, placeable.height) { placeable.place(-px, 0) }
    }
