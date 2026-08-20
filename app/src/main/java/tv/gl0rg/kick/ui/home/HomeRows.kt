package tv.gl0rg.kick.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import tv.gl0rg.kick.kick.KickChannel
import tv.gl0rg.kick.kick.KickStream
import tv.gl0rg.kick.ui.components.CategoryCard
import tv.gl0rg.kick.ui.components.ChannelAvatarCard
import tv.gl0rg.kick.ui.components.HomeCategory
import tv.gl0rg.kick.ui.components.SectionHeading
import tv.gl0rg.kick.ui.components.SettingsAction
import tv.gl0rg.kick.ui.components.SettingsActionCard
import tv.gl0rg.kick.ui.components.StreamCard
import tv.gl0rg.kick.ui.navigation.HomeFocusState
import tv.gl0rg.kick.ui.navigation.HomeFocusTarget
import tv.gl0rg.kick.ui.navigation.HomeNavigationPolicy
import tv.gl0rg.kick.ui.navigation.HomeRowKey
import tv.gl0rg.kick.ui.preview.PreviewCoordinator
import tv.gl0rg.kick.ui.preview.PreviewRequest

@Composable
fun FollowedLiveRow(
    channels: List<KickChannel>,
    coordinator: PreviewCoordinator,
    previewPlayer: Player?,
    focusState: HomeFocusState,
    onOpenStream: (KickStream) -> Unit,
    onOpenRail: () -> Unit,
    restoreTarget: HomeFocusTarget? = null,
    modifier: Modifier = Modifier
) {
    val streams = remember(channels) { channels.mapNotNull { it.stream } }
    StreamRow(
        rowKey = HomeRowKey.FOLLOWED_LIVE,
        title = "Followed Live",
        streams = streams,
        coordinator = coordinator,
        previewPlayer = previewPlayer,
        focusState = focusState,
        onOpenStream = onOpenStream,
        onOpenRail = onOpenRail,
        restoreTarget = restoreTarget,
        modifier = modifier
    )
}

@Composable
fun FollowedChannelsRow(
    channels: List<KickChannel>,
    focusState: HomeFocusState,
    onOpenChannel: (String) -> Unit,
    onOpenStream: (KickStream) -> Unit,
    onOpenRail: () -> Unit,
    restoreTarget: HomeFocusTarget? = null,
    modifier: Modifier = Modifier
) {
    val requesters = remember(channels.map { it.slug }) {
        channels.associate { it.slug to FocusRequester() }
    }
    LaunchedEffect(restoreTarget, channels) {
        if (restoreTarget?.row == HomeRowKey.FOLLOWED_CHANNELS) {
            withFrameNanos { }
            requesters[restoreTarget.itemKey]?.let { runCatching { it.requestFocus() } }
        }
    }
    HomeRowContainer("Followed Channels", modifier) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 48.dp)
        ) {
            itemsIndexed(channels, key = { _, channel -> channel.slug }) { index, channel ->
                ChannelAvatarCard(
                    name = channel.safeDisplayName,
                    avatarUrl = channel.avatarUrl,
                    live = channel.stream != null,
                    onClick = {
                        channel.stream?.let(onOpenStream) ?: onOpenChannel(channel.slug)
                    },
                    onFocusChanged = { focused ->
                        if (focused) focusState.record(HomeRowKey.FOLLOWED_CHANNELS, channel.slug)
                    },
                    modifier = Modifier
                        .focusRequester(requesters.getValue(channel.slug))
                        .openRailAtBoundary(index, onOpenRail)
                )
            }
        }
    }
}

@Composable
fun CategoriesRow(
    categories: List<HomeCategory>,
    selectedSlug: String,
    focusState: HomeFocusState,
    onSelect: (String, String) -> Unit,
    onOpenRail: () -> Unit,
    restoreTarget: HomeFocusTarget? = null,
    modifier: Modifier = Modifier
) {
    val requesters = remember(categories.map { it.slug }) {
        categories.associate { it.slug to FocusRequester() }
    }
    LaunchedEffect(restoreTarget, categories) {
        if (restoreTarget?.row == HomeRowKey.CATEGORIES) {
            withFrameNanos { }
            requesters[restoreTarget.itemKey]?.let { runCatching { it.requestFocus() } }
        }
    }
    HomeRowContainer("Categories", modifier) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 48.dp)
        ) {
            itemsIndexed(categories, key = { _, category -> category.slug }) { index, category ->
                CategoryCard(
                    category = category,
                    selected = category.slug == selectedSlug,
                    onClick = { onSelect(category.name, category.slug) },
                    onFocusChanged = { focused ->
                        if (focused) focusState.record(HomeRowKey.CATEGORIES, category.slug)
                    },
                    modifier = Modifier
                        .focusRequester(requesters.getValue(category.slug))
                        .openRailAtBoundary(index, onOpenRail)
                )
            }
        }
    }
}

@Composable
fun StreamRow(
    rowKey: HomeRowKey,
    title: String,
    streams: List<KickStream>,
    coordinator: PreviewCoordinator,
    previewPlayer: Player?,
    focusState: HomeFocusState,
    onOpenStream: (KickStream) -> Unit,
    onOpenRail: () -> Unit,
    restoreTarget: HomeFocusTarget? = null,
    modifier: Modifier = Modifier
) {
    val previewState by coordinator.state.collectAsState()
    var focusedSlug by remember(rowKey) { mutableStateOf<String?>(null) }
    val requesters = remember(streams.map { it.slug }) {
        streams.associate { it.slug to FocusRequester() }
    }
    LaunchedEffect(restoreTarget, streams) {
        if (restoreTarget?.row == rowKey) {
            withFrameNanos { }
            requesters[restoreTarget.itemKey]?.let { runCatching { it.requestFocus() } }
        }
    }
    HomeRowContainer(title, modifier) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 48.dp)
        ) {
            itemsIndexed(streams, key = { _, stream -> stream.slug }) { index, stream ->
                StreamCard(
                    stream = stream,
                    focused = focusedSlug == stream.slug,
                    previewState = previewState,
                    previewPlayer = previewPlayer,
                    onFocusChanged = { focused ->
                        if (focused) {
                            focusedSlug = stream.slug
                            focusState.record(rowKey, stream.slug)
                            coordinator.focus(PreviewRequest(stream.slug, stream.hlsUrl))
                        } else {
                            coordinator.blur(stream.slug)
                            if (focusedSlug == stream.slug) focusedSlug = null
                        }
                    },
                    onClick = { onOpenStream(stream) },
                    modifier = Modifier
                        .focusRequester(requesters.getValue(stream.slug))
                        .openRailAtBoundary(index, onOpenRail)
                )
            }
        }
    }
}

@Composable
fun SettingsActionsRow(
    actions: List<SettingsAction>,
    focusState: HomeFocusState,
    onOpenRail: () -> Unit,
    restoreTarget: HomeFocusTarget? = null,
    modifier: Modifier = Modifier
) {
    val requesters = remember(actions.map { it.key }) {
        actions.associate { it.key to FocusRequester() }
    }
    LaunchedEffect(restoreTarget, actions) {
        if (restoreTarget?.row == HomeRowKey.SETTINGS) {
            withFrameNanos { }
            requesters[restoreTarget.itemKey]?.let { runCatching { it.requestFocus() } }
        }
    }
    HomeRowContainer("Settings", modifier) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(horizontal = 48.dp)
        ) {
            itemsIndexed(actions, key = { _, action -> action.key }) { index, action ->
                SettingsActionCard(
                    action = action,
                    onFocusChanged = { focused ->
                        if (focused) focusState.record(HomeRowKey.SETTINGS, action.key)
                    },
                    modifier = Modifier
                        .focusRequester(requesters.getValue(action.key))
                        .openRailAtBoundary(index, onOpenRail)
                )
            }
        }
    }
}

@Composable
private fun HomeRowContainer(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(modifier) {
        SectionHeading(title, Modifier.padding(horizontal = 48.dp))
        Spacer(Modifier.height(12.dp))
        content()
    }
}

private fun Modifier.openRailAtBoundary(
    index: Int,
    onOpenRail: () -> Unit
): Modifier = onPreviewKeyEvent { event ->
    if (
        event.type == KeyEventType.KeyDown &&
        HomeNavigationPolicy.opensRail(index, event.key)
    ) {
        onOpenRail()
        true
    } else {
        false
    }
}
