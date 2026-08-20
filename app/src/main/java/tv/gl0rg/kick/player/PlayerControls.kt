package tv.gl0rg.kick.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.gl0rg.kick.ui.Gl0rg
import tv.gl0rg.kick.ui.components.TvActionButton

@Composable
fun BottomTransportControls(
    isLive: Boolean,
    isPlaying: Boolean,
    positionMillis: Long,
    durationMillis: Long,
    quality: PlayerQuality,
    onPlayPause: () -> Unit,
    onCatchUp: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onOpenQuality: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstFocus = remember { FocusRequester() }
    val colors = Gl0rg.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF5000000))))
            .padding(horizontal = 38.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!isLive) {
            LinearProgressIndicator(
                progress = {
                    if (durationMillis > 0) {
                        (positionMillis.toFloat() / durationMillis).coerceIn(0f, 1f)
                    } else 0f
                },
                modifier = Modifier.fillMaxWidth(),
                color = colors.accent,
                trackColor = colors.outline
            )
            Text(
                "${formatDuration(positionMillis)} / ${formatDuration(durationMillis)}",
                color = colors.text,
                fontSize = 14.sp
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvActionButton(
                label = if (isPlaying) "Pause" else "Play",
                icon = Icons.Default.PlayArrow,
                onClick = onPlayPause,
                modifier = Modifier.focusRequester(firstFocus)
            )
            if (isLive) {
                TvActionButton("Catch Up", onClick = onCatchUp)
            } else {
                TvActionButton("Back 10s", onClick = onSeekBack)
                TvActionButton("Forward 10s", onClick = onSeekForward)
            }
            TvActionButton(
                label = "Quality: ${quality.label}",
                icon = Icons.Default.Settings,
                onClick = onOpenQuality
            )
        }
    }
    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }
}

@Composable
fun QualityPanel(
    selected: PlayerQuality,
    onSelect: (PlayerQuality) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Gl0rg.colors
    Column(
        modifier = modifier
            .width(270.dp)
            .background(Color(0xF20A0D0A))
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Video Quality", color = colors.text, fontSize = 22.sp)
        PlayerQuality.entries.forEach { quality ->
            TvActionButton(
                label = quality.label,
                selected = selected == quality,
                onClick = { onSelect(quality) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun formatDuration(millis: Long): String {
    val totalSeconds = (millis.coerceAtLeast(0) / 1000)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}
