package tv.gl0rg.kick.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import tv.gl0rg.kick.kick.KickStream
import tv.gl0rg.kick.ui.Gl0rg
import tv.gl0rg.kick.ui.preview.PreviewState
import tv.gl0rg.kick.ui.preview.PreviewSurface

@Composable
fun StreamCard(
    stream: KickStream,
    focused: Boolean,
    previewState: PreviewState,
    previewPlayer: Player?,
    onFocusChanged: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Gl0rg.colors
    val width by animateDpAsState(if (focused) 460.dp else 308.dp, label = "stream-card-width")
    val shape = RoundedCornerShape(7.dp)
    val previewActive = focused && previewState == PreviewState.Playing(stream.slug)

    Column(
        modifier = modifier
            .width(width)
            .clip(shape)
            .background(if (focused) colors.accent else colors.surface)
            .border(3.dp, if (focused) colors.text else colors.outline, shape)
            .onFocusChanged { onFocusChanged(it.isFocused) }
            .clickable(onClick = onClick)
            .focusable()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(colors.surfaceAlt)
        ) {
            AsyncImage(
                model = stream.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (previewActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("preview-${stream.slug}")
                ) {
                    previewPlayer?.let { PreviewSurface(it, Modifier.fillMaxSize()) }
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .background(colors.live, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("live-badge-${stream.slug}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "LIVE",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stream.slug,
                    color = if (focused) colors.accentText else colors.text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                stream.viewerCount?.let {
                    Text(
                        text = "${formatViewerCount(it)} viewers",
                        color = if (focused) colors.accentText else colors.muted,
                        fontSize = 13.sp
                    )
                }
            }
            Text(
                text = stream.title.ifBlank { stream.category ?: "Live" },
                color = if (focused) colors.accentText else colors.text,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun formatViewerCount(count: Int): String = when {
    count >= 1_000_000 -> "%.1fM".format(count / 1_000_000f)
    count >= 1_000 -> "%.1fK".format(count / 1_000f)
    else -> count.toString()
}.replace(".0", "")
