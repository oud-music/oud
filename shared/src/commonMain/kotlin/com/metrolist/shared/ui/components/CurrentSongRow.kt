package com.metrolist.shared.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.queue_current_paused
import com.metrolist.shared.generated.resources.queue_current_playing
import org.jetbrains.compose.resources.stringResource

data class CurrentSongColors(
    val container: Color,
    val content: Color,
    val subtitle: Color,
    val link: Color,
)

private val OudCurrentRowSurface = Color(0xFF1F1F1F)
private val OudCurrentRowSubtitle = Color(0xFFB3B3B3)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun animateCurrentSongColors(
    isCurrent: Boolean,
    colorScheme: ColorScheme = MaterialTheme.colorScheme,
    container: Color = Color.Transparent,
    content: Color = colorScheme.onSurface,
    subtitle: Color = colorScheme.onSurfaceVariant,
): CurrentSongColors {
    val initialCurrent = remember { isCurrent }
    var hasBeenCurrent by remember { mutableStateOf(initialCurrent) }
    if (isCurrent) hasBeenCurrent = true
    if (!hasBeenCurrent) {
        return CurrentSongColors(
            container = container,
            content = content,
            subtitle = subtitle,
            link = colorScheme.primary,
        )
    }
    val progress = remember { Animatable(if (initialCurrent) 1f else 0f) }
    val spec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    LaunchedEffect(isCurrent, spec) {
        val target = if (isCurrent) 1f else 0f
        if (progress.value != target) {
            progress.animateTo(target, spec)
        }
    }
    val value = progress.value
    // Oud: the playing row is a subtle #1F1F1F surface with a green title, not a full green pill.
    return CurrentSongColors(
        container = lerp(container, OudCurrentRowSurface, value),
        content = lerp(content, colorScheme.primary, value),
        subtitle = lerp(subtitle, OudCurrentRowSubtitle, value),
        link = lerp(colorScheme.primary, colorScheme.primary, value),
    )
}

@Composable
fun Modifier.currentSongSemantics(
    isCurrent: Boolean,
    isPlaying: Boolean,
): Modifier {
    if (!isCurrent) return this
    val description = stringResource(if (isPlaying) Res.string.queue_current_playing else Res.string.queue_current_paused)
    return semantics { stateDescription = description }
}
