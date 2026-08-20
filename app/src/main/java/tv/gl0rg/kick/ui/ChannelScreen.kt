package tv.gl0rg.kick.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import tv.gl0rg.kick.kick.KickChannel
import tv.gl0rg.kick.kick.KickVideo
import tv.gl0rg.kick.ui.components.DestinationScaffold
import tv.gl0rg.kick.ui.components.SectionHeading
import tv.gl0rg.kick.ui.components.StatusMessage
import tv.gl0rg.kick.ui.components.TvActionButton

@Composable
fun ChannelScreen(
    channel: KickChannel,
    videos: List<KickVideo>,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onWatch: () -> Unit,
    onWatchVideo: (KickVideo) -> Unit,
    onFavorite: () -> Unit,
    statusMessage: String?,
    restoreVideoId: Long? = null,
    onVideoFocused: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = Gl0rg.colors
    DestinationScaffold(channel.safeDisplayName, onBack, modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(colors.surfaceAlt)
        ) {
            AsyncImage(
                model = channel.bannerUrl ?: channel.stream?.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.horizontalGradient(listOf(Color(0xE6000000), Color.Transparent)))
            )
            Row(
                modifier = Modifier.align(Alignment.BottomStart).padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = channel.avatarUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                )
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(channel.safeDisplayName, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text(
                        channel.stream?.title ?: "Offline",
                        color = Color.White,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    channel.stream?.viewerCount?.let {
                        Text("$it viewers", color = colors.accent, fontSize = 15.sp)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TvActionButton(
                label = if (channel.stream == null) "Offline" else "Watch Live",
                icon = Icons.Default.PlayArrow,
                enabled = channel.stream != null,
                onClick = onWatch
            )
            TvActionButton(
                label = if (isFavorite) "Favorited" else "Favorite",
                icon = Icons.Default.Favorite,
                selected = isFavorite,
                onClick = onFavorite
            )
        }
        StatusMessage(statusMessage)
        SectionHeading("Past Broadcasts")
        if (videos.isEmpty()) {
            Text("No public broadcasts found.", color = colors.muted, fontSize = 15.sp)
        } else {
            val requesters = remember(videos.map { it.id }) {
                videos.associate { it.id to FocusRequester() }
            }
            val videoListState = rememberLazyListState()
            LaunchedEffect(restoreVideoId, videos) {
                if (restoreVideoId != null) {
                    val index = videos.indexOfFirst { it.id == restoreVideoId }
                    if (index >= 0) videoListState.scrollToItem(index)
                    withFrameNanos { }
                    requesters[restoreVideoId]?.let { runCatching { it.requestFocus() } }
                }
            }
            LazyRow(
                state = videoListState,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(videos, key = { it.id }) { video ->
                    VideoCard(
                        video = video,
                        onClick = onWatchVideo,
                        modifier = Modifier
                            .focusRequester(requesters.getValue(video.id))
                            .onFocusChanged { if (it.isFocused) onVideoFocused(video.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoCard(
    video: KickVideo,
    onClick: (KickVideo) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Gl0rg.colors
    Column(
        modifier = modifier
            .testTag("video-${video.id}")
            .width(252.dp)
            .clickable { onClick(video) }
            .focusable(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        AsyncImage(
            model = video.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(colors.surfaceAlt)
        )
        Text(video.title, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${video.views ?: 0} views", color = colors.muted, fontSize = 13.sp)
    }
}
