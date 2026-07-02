package tv.gl0rg.kick.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.gl0rg.kick.kick.KickChannel
import tv.gl0rg.kick.kick.KickVideo

@Composable
fun ChannelScreen(
    channel: KickChannel,
    videos: List<KickVideo>,
    onBack: () -> Unit,
    onWatch: () -> Unit,
    onWatchVideo: (KickVideo) -> Unit,
    onFavorite: () -> Unit,
    statusMessage: String?,
    modifier: Modifier = Modifier
) {
    TvShell(
        modifier = modifier,
        navActions = listOf(
            TvNavAction("Back", onClick = onBack),
            TvNavAction("Channel", selected = true) {}
        )
    ) {
        val backdrop = LocalBackdrop.current
        LaunchedEffect(channel.slug) {
            backdrop?.url = channel.stream?.thumbnailUrl ?: channel.bannerUrl ?: channel.avatarUrl
        }
        S0undLikeCanvas {
            // Channel hero: avatar, name, live status.
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarCircle(url = channel.avatarUrl, name = channel.safeDisplayName, size = 96.dp)
                Spacer(Modifier.width(24.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = channel.safeDisplayName,
                            color = Gl0rgText,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.5).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (channel.stream != null) {
                            Spacer(Modifier.width(16.dp))
                            LiveBadge()
                        }
                    }
                    Text(
                        text = channel.stream?.let { stream ->
                            listOfNotNull(
                                stream.category,
                                stream.viewerCount?.let { "${formatViewers(it)} watching" }
                            ).joinToString("  •  ").ifBlank { "Live on Kick" }
                        } ?: "Offline  •  kick.com/${channel.slug}",
                        color = Gl0rgMuted,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
            if (channel.stream != null) {
                InfoTile(
                    title = channel.stream.title.ifBlank { "Live stream" },
                    body = "Streaming now. Jump in with Watch.",
                    modifier = Modifier.fillMaxWidth(0.72f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                TvButton("▶  Watch", onClick = onWatch, enabled = channel.stream != null)
                TvButton("♥  Favorite", onClick = onFavorite)
            }
            StatusText(statusMessage)
            VideoRow(
                title = "Recent Videos (${videos.size})",
                videos = videos,
                emptyText = "No public videos found for this channel.",
                onOpenVideo = onWatchVideo
            )
        }
    }
}

@Composable
fun VideoRow(
    title: String,
    videos: List<KickVideo>,
    emptyText: String,
    onOpenVideo: (KickVideo) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        SectionHeader(title = title)
        Spacer(Modifier.height(16.dp))
        if (videos.isEmpty()) {
            Text(text = emptyText, color = Gl0rgMuted, fontSize = 14.sp)
        } else {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                videos.take(10).forEach { video ->
                    PreviewCard(
                        title = video.title,
                        subtitle = "${video.views ?: 0} views",
                        imageUrl = video.thumbnailUrl,
                        onClick = { onOpenVideo(video) }
                    )
                }
            }
        }
    }
}
