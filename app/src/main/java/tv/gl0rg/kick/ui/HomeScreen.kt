package tv.gl0rg.kick.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import kotlinx.coroutines.launch
import tv.gl0rg.kick.kick.KickChannel
import tv.gl0rg.kick.kick.KickStream
import tv.gl0rg.kick.ui.components.EmptyRowState
import tv.gl0rg.kick.ui.components.HomeCategory
import tv.gl0rg.kick.ui.components.SectionHeading
import tv.gl0rg.kick.ui.components.SettingsAction
import tv.gl0rg.kick.ui.components.TvIconButton
import tv.gl0rg.kick.ui.home.CategoriesRow
import tv.gl0rg.kick.ui.home.FollowedChannelsRow
import tv.gl0rg.kick.ui.home.FollowedLiveRow
import tv.gl0rg.kick.ui.home.HomeSectionState
import tv.gl0rg.kick.ui.home.SettingsActionsRow
import tv.gl0rg.kick.ui.home.StreamRow
import tv.gl0rg.kick.ui.navigation.HomeFocusState
import tv.gl0rg.kick.ui.navigation.HomeFocusTarget
import tv.gl0rg.kick.ui.navigation.HomeRowKey
import tv.gl0rg.kick.ui.navigation.TvNavDestination
import tv.gl0rg.kick.ui.navigation.TvNavigationShell
import tv.gl0rg.kick.ui.preview.PreviewCoordinator

@Composable
fun HomeScreen(
    onSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenChannel: (String) -> Unit,
    onOpenStream: (KickStream) -> Unit,
    onBrowseCategory: (String, String) -> Unit,
    followed: HomeSectionState<List<KickChannel>>,
    topStreams: HomeSectionState<List<KickStream>>,
    categoryStreams: HomeSectionState<List<KickStream>>,
    categories: List<HomeCategory>,
    selectedCategorySlug: String,
    settingsActions: List<SettingsAction>,
    previewCoordinator: PreviewCoordinator,
    previewPlayer: Player?,
    focusState: HomeFocusState,
    modifier: Modifier = Modifier
) {
    val colors = Gl0rg.colors
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val searchFocus = remember { FocusRequester() }
    var railOpen by remember { mutableStateOf(false) }
    var restoreTarget by remember { mutableStateOf(focusState.lastTarget()) }

    fun openRail() {
        previewCoordinator.clear()
        railOpen = true
    }

    fun targetFor(row: HomeRowKey): HomeFocusTarget? {
        val saved = focusState.lastItem(row)
        val first = when (row) {
            HomeRowKey.SEARCH -> "search"
            HomeRowKey.FOLLOWED_LIVE -> followed.data.firstOrNull { it.stream != null }?.slug
            HomeRowKey.FOLLOWED_CHANNELS -> followed.data.firstOrNull()?.slug
            HomeRowKey.CATEGORIES -> categories.firstOrNull()?.slug
            HomeRowKey.CATEGORY_STREAMS -> categoryStreams.data.firstOrNull()?.slug
            HomeRowKey.TOP_STREAMERS -> topStreams.data.firstOrNull()?.slug
            HomeRowKey.SETTINGS -> settingsActions.firstOrNull()?.key
        }
        return (saved ?: first)?.let { HomeFocusTarget(row, it) }
    }

    fun scrollTo(row: HomeRowKey) {
        scope.launch {
            listState.animateScrollToItem(row.index)
            restoreTarget = null
            withFrameNanos { }
            restoreTarget = targetFor(row)
            railOpen = false
        }
    }

    val destinations = listOf(
        TvNavDestination("home", "Home", Icons.Default.Home, true) { scrollTo(HomeRowKey.SEARCH) },
        TvNavDestination("followed", "Followed", Icons.Default.Favorite, false) { scrollTo(HomeRowKey.FOLLOWED_LIVE) },
        TvNavDestination("categories", "Categories", Icons.AutoMirrored.Filled.List, false) { scrollTo(HomeRowKey.CATEGORIES) },
        TvNavDestination("top", "Top Streamers", Icons.Default.Person, false) { scrollTo(HomeRowKey.TOP_STREAMERS) },
        TvNavDestination("settings", "Settings", Icons.Default.Settings, false, onOpenSettings)
    )
    val actions = settingsActions.ifEmpty {
        listOf(
            SettingsAction("login", "Login", Icons.Default.AccountCircle, onClick = onOpenLogin),
            SettingsAction("settings", "Settings", Icons.Default.Settings, onClick = onOpenSettings)
        )
    }

    TvNavigationShell(
        railOpen = railOpen,
        destinations = destinations,
        restoreTarget = focusState.lastTarget(),
        onRailOpenChange = { railOpen = it },
        onRestoreFocus = { target ->
            scope.launch {
                listState.scrollToItem(target.row.index)
                restoreTarget = null
                withFrameNanos { }
                restoreTarget = target
            }
        }
    ) {
        LazyColumn(
            state = listState,
            modifier = modifier
                .fillMaxSize()
                .background(colors.background)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Menu) {
                        openRail()
                        true
                    } else false
                },
            contentPadding = PaddingValues(vertical = 26.dp),
            verticalArrangement = Arrangement.spacedBy(30.dp)
        ) {
            item(key = HomeRowKey.SEARCH) {
                Row(Modifier.padding(horizontal = 48.dp)) {
                    TvIconButton(
                        icon = Icons.Default.Search,
                        contentDescription = "Search channels",
                        onClick = onSearch,
                        modifier = Modifier
                            .focusRequester(searchFocus)
                            .onFocusChanged {
                                if (it.isFocused) focusState.record(HomeRowKey.SEARCH, "search")
                            }
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft) {
                                    openRail()
                                    true
                                } else false
                            }
                    )
                }
            }
            item(key = HomeRowKey.FOLLOWED_LIVE) {
                val live = HomeFeed.liveFollowed(followed.data)
                if (live.isEmpty()) {
                    EmptySection("Followed Live", followed.message("No followed channels are live."))
                } else {
                    FollowedLiveRow(
                        live, previewCoordinator, previewPlayer, focusState,
                        onOpenStream, ::openRail, restoreTarget
                    )
                }
            }
            item(key = HomeRowKey.FOLLOWED_CHANNELS) {
                if (followed.data.isEmpty()) {
                    EmptySection("Followed Channels", followed.message("Favorite channels to see them here."))
                } else {
                    FollowedChannelsRow(
                        followed.data, focusState, onOpenChannel, onOpenStream,
                        ::openRail, restoreTarget
                    )
                }
            }
            item(key = HomeRowKey.CATEGORIES) {
                CategoriesRow(
                    categories, selectedCategorySlug, focusState, onBrowseCategory,
                    ::openRail, restoreTarget
                )
            }
            item(key = HomeRowKey.CATEGORY_STREAMS) {
                if (categoryStreams.data.isEmpty()) {
                    EmptySection("Category Live", categoryStreams.message("No live channels in this category."))
                } else {
                    StreamRow(
                        HomeRowKey.CATEGORY_STREAMS, "Category Live",
                        HomeFeed.sortedByViewers(categoryStreams.data), previewCoordinator,
                        previewPlayer, focusState, onOpenStream, ::openRail, restoreTarget
                    )
                }
            }
            item(key = HomeRowKey.TOP_STREAMERS) {
                if (topStreams.data.isEmpty()) {
                    EmptySection("Top Streamers", topStreams.message("Top streams unavailable."))
                } else {
                    StreamRow(
                        HomeRowKey.TOP_STREAMERS, "Top Streamers",
                        HomeFeed.sortedByViewers(topStreams.data), previewCoordinator,
                        previewPlayer, focusState, onOpenStream, ::openRail, restoreTarget
                    )
                }
            }
            item(key = HomeRowKey.SETTINGS) {
                SettingsActionsRow(actions, focusState, ::openRail, restoreTarget)
            }
        }
    }

    LaunchedEffect(restoreTarget) {
        if (restoreTarget?.row == HomeRowKey.SEARCH) {
            withFrameNanos { }
            runCatching { searchFocus.requestFocus() }
        }
    }
    LaunchedEffect(Unit) {
        val savedTarget = focusState.lastTarget()
        if (savedTarget == null) {
            withFrameNanos { }
            runCatching { searchFocus.requestFocus() }
        } else {
            listState.scrollToItem(savedTarget.row.index)
            restoreTarget = null
            withFrameNanos { }
            restoreTarget = savedTarget
        }
    }
}

@Composable
private fun EmptySection(title: String, message: String) {
    Column(Modifier.padding(horizontal = 48.dp)) {
        SectionHeading(title)
        EmptyRowState(message)
    }
}

private fun HomeSectionState<*>.message(emptyMessage: String): String = when {
    loading -> "Loading..."
    error != null -> error
    else -> emptyMessage
}

private val HomeRowKey.index: Int
    get() = when (this) {
        HomeRowKey.SEARCH -> 0
        HomeRowKey.FOLLOWED_LIVE -> 1
        HomeRowKey.FOLLOWED_CHANNELS -> 2
        HomeRowKey.CATEGORIES -> 3
        HomeRowKey.CATEGORY_STREAMS -> 4
        HomeRowKey.TOP_STREAMERS -> 5
        HomeRowKey.SETTINGS -> 6
    }
