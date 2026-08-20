package tv.gl0rg.kick.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import tv.gl0rg.kick.kick.KickChannel
import tv.gl0rg.kick.ui.components.DestinationScaffold
import tv.gl0rg.kick.ui.components.StatusMessage
import tv.gl0rg.kick.ui.components.TvActionButton
import tv.gl0rg.kick.ui.components.TvIconButton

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
    var query by remember { mutableStateOf("") }
    DestinationScaffold("Search", onBack, modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                label = { Text("Channel name") },
                modifier = Modifier.width(480.dp).height(60.dp)
            )
            TvActionButton(
                label = "Search",
                icon = Icons.Default.Search,
                enabled = query.isNotBlank(),
                onClick = { onSearch(query) }
            )
        }
        if (history.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                history.forEach { item ->
                    TvActionButton(item, onClick = { query = item; onSearch(item) })
                }
                TvIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = "Clear search history",
                    onClick = onClearHistory
                )
            }
        }
        StatusMessage(statusMessage)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            results.forEach { channel ->
                SearchResultCard(channel) { onOpenChannel(channel.slug) }
            }
        }
    }
}

@Composable
private fun SearchResultCard(channel: KickChannel, onClick: () -> Unit) {
    val colors = Gl0rg.colors
    Row(
        modifier = Modifier
            .width(286.dp)
            .height(88.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(colors.surfaceAlt)
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = channel.avatarUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(62.dp).clip(CircleShape).background(colors.surface)
        )
        Column(Modifier.weight(1f)) {
            Text(channel.safeDisplayName, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("/${channel.slug}", color = colors.muted, fontSize = 13.sp)
            if (channel.stream != null) Text("LIVE", color = colors.live, fontSize = 12.sp)
        }
    }
}
