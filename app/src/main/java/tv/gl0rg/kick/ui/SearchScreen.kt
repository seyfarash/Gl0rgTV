package tv.gl0rg.kick.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.gl0rg.kick.kick.KickChannel

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenChannel: (String) -> Unit,
    results: List<KickChannel>,
    history: List<String>,
    statusMessage: String?,
    modifier: Modifier = Modifier
) {
    val query = remember { mutableStateOf("") }
    TvShell(
        modifier = modifier,
        navActions = listOf(
            TvNavAction("Back", onClick = onBack),
            TvNavAction("Search", selected = true) {}
        )
    ) {
        S0undLikeCanvas {
            ScreenTitle(
                title = "Search",
                subtitle = "Find a Kick channel by name, or paste a channel URL."
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = query.value,
                    onValueChange = { query.value = it },
                    singleLine = true,
                    placeholder = { Text("Channel name or URL", color = Gl0rgMuted) },
                    shape = RoundedCornerShape(26.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Gl0rgText,
                        unfocusedTextColor = Gl0rgText,
                        focusedBorderColor = KickGreen,
                        unfocusedBorderColor = Color(0x1FFFFFFF),
                        focusedContainerColor = Color(0x14FFFFFF),
                        unfocusedContainerColor = Color(0x14FFFFFF),
                        cursorColor = KickGreen
                    ),
                    modifier = Modifier
                        .fillMaxWidth(0.56f)
                        .height(60.dp)
                )
                TvButton(
                    label = "Search",
                    onClick = { onSearch(query.value) },
                    enabled = query.value.isNotBlank()
                )
            }
            if (history.isNotEmpty()) {
                Column {
                    SectionHeader("Recent")
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        history.take(4).forEach { previous ->
                            TvButton(
                                label = previous,
                                onClick = {
                                    query.value = previous
                                    onSearch(previous)
                                }
                            )
                        }
                        TvButton("Clear", onClick = onClearHistory)
                    }
                }
            }
            StatusText(statusMessage)
            Column {
                SectionHeader("Results")
                Spacer(Modifier.height(14.dp))
                if (results.isEmpty()) {
                    Text("No results yet.", color = Gl0rgMuted, fontSize = 14.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        results.take(8).forEach { channel ->
                            SearchResultRow(channel = channel, onClick = { onOpenChannel(channel.slug) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    channel: KickChannel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val backdrop = LocalBackdrop.current
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .fillMaxWidth(0.72f)
            .clip(shape)
            .background(if (focused) Color(0x22FFFFFF) else Color(0x14FFFFFF))
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) KickGreen else Color(0x1FFFFFFF),
                shape = shape
            )
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused && !channel.avatarUrl.isNullOrBlank()) backdrop?.url = channel.avatarUrl
            }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarCircle(url = channel.avatarUrl, name = channel.safeDisplayName, size = 46.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = channel.safeDisplayName,
                color = if (focused) KickGreen else Gl0rgText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "kick.com/${channel.slug}",
                color = Gl0rgMuted,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (channel.stream != null) {
            LiveBadge()
        }
    }
}
