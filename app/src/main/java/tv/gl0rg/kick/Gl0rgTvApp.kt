package tv.gl0rg.kick

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.room.Room
import tv.gl0rg.kick.kick.KickChannel
import tv.gl0rg.kick.kick.KickStream
import tv.gl0rg.kick.kick.KickVideo
import tv.gl0rg.kick.kick.LocalCookieLoginServer
import tv.gl0rg.kick.kick.LoginPhase
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import tv.gl0rg.kick.kick.KickResult
import tv.gl0rg.kick.kick.WebKickClient
import tv.gl0rg.kick.kick.WebViewKickSessionProvider
import tv.gl0rg.kick.library.FavoriteEntity
import tv.gl0rg.kick.library.LibraryDatabase
import tv.gl0rg.kick.library.RoomLibraryRepository
import tv.gl0rg.kick.navigation.AppNavigator
import tv.gl0rg.kick.navigation.LatestRequestGate
import tv.gl0rg.kick.player.PlaybackRoute
import tv.gl0rg.kick.player.PlayerScreen
import tv.gl0rg.kick.player.StreamResolver
import tv.gl0rg.kick.ui.ChannelScreen
import tv.gl0rg.kick.ui.HomeScreen
import tv.gl0rg.kick.ui.LoginScreen
import tv.gl0rg.kick.ui.SearchScreen
import tv.gl0rg.kick.ui.SettingsScreen
import tv.gl0rg.kick.ui.ThemeOption
import tv.gl0rg.kick.ui.components.HomeCategory
import tv.gl0rg.kick.ui.components.SettingsAction
import tv.gl0rg.kick.ui.home.HomeSectionState
import tv.gl0rg.kick.ui.navigation.HomeFocusState
import tv.gl0rg.kick.ui.preview.KickPreviewSourceResolver
import tv.gl0rg.kick.ui.preview.Media3PreviewEngine
import tv.gl0rg.kick.ui.preview.PreviewCoordinator
import tv.gl0rg.kick.update.AppUpdate
import tv.gl0rg.kick.update.GitHubUpdateClient
import tv.gl0rg.kick.update.InstallLaunchResult
import tv.gl0rg.kick.update.UpdateCheckResult
import tv.gl0rg.kick.update.UpdateInstaller

sealed interface AppRoute {
    data object Home : AppRoute
    data object Search : AppRoute
    data object Login : AppRoute
    data object Settings : AppRoute
    data class Channel(val channel: KickChannel, val videos: List<KickVideo>) : AppRoute
    data class Player(val route: PlaybackRoute) : AppRoute
}

@Composable
internal fun PreviewLifecycleEffect(
    coordinator: PreviewCoordinator,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current
) {
    DisposableEffect(coordinator, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) coordinator.clear()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

@Composable
fun Gl0rgTvApp(
    themeOption: ThemeOption,
    onThemeChange: (ThemeOption) -> Unit
) {
    val appContext = LocalContext.current.applicationContext
    val navigator = remember { AppNavigator() }
    val statusMessage = remember { mutableStateOf<String?>(null) }
    val loginPhase = remember { mutableStateOf(LoginPhase.Waiting) }
    val scope = rememberCoroutineScope()
    val sessionProvider = remember { WebViewKickSessionProvider() }
    val httpClient = remember { OkHttpClient() }
    val kickClient = remember { WebKickClient(httpClient, sessionProvider) }
    val updateClient = remember { GitHubUpdateClient(httpClient) }
    val availableUpdate = remember { mutableStateOf<AppUpdate?>(null) }
    val localLoginServer = remember { LocalCookieLoginServer(sessionProvider) }
    val localLoginUrl = remember { mutableStateOf<String?>(null) }
    val isLoggedIn = remember { mutableStateOf(sessionProvider.hasSession()) }
    val favoriteChannels = remember { mutableStateOf<List<KickChannel>>(emptyList()) }
    val followedSection = remember { mutableStateOf(HomeSectionState<List<KickChannel>>(emptyList(), loading = true)) }
    val topSection = remember { mutableStateOf(HomeSectionState<List<KickStream>>(emptyList(), loading = true)) }
    val categorySection = remember { mutableStateOf(HomeSectionState<List<KickStream>>(emptyList(), loading = true)) }
    val selectedCategory = remember { mutableStateOf("Just Chatting") }
    val selectedCategorySlug = remember { mutableStateOf("just-chatting") }
    val searchResults = remember { mutableStateOf<List<KickChannel>>(emptyList()) }
    val searchHistory = remember { mutableStateOf<List<String>>(emptyList()) }
    val channelVideoFocus = remember { mutableStateMapOf<String, Long>() }
    val categoryRequestGate = remember { LatestRequestGate() }
    val searchRequestGate = remember { LatestRequestGate() }
    val libraryRepository = remember(appContext) {
        val database = Room.databaseBuilder(appContext, LibraryDatabase::class.java, "gl0rgtv-library.db").build()
        RoomLibraryRepository(database.libraryDao())
    }
    val previewEngine = remember(appContext) { Media3PreviewEngine(appContext) }
    val previewSourceResolver = remember(kickClient) { KickPreviewSourceResolver(kickClient) }
    val previewCoordinator = remember(previewSourceResolver, previewEngine, scope) {
        PreviewCoordinator(scope, previewSourceResolver, previewEngine)
    }
    val homeFocusState = remember { HomeFocusState() }
    val homeCategories = remember {
        listOf(
            HomeCategory("Just Chatting", "just-chatting", null),
            HomeCategory("IRL", "irl", null),
            HomeCategory("Minecraft", "minecraft", null),
            HomeCategory("Grand Theft Auto V", "grand-theft-auto-v", null),
            HomeCategory("Sports", "sports", null),
            HomeCategory("Slots", "slots", null)
        )
    }

    suspend fun refreshFavorites() {
        followedSection.value = followedSection.value.copy(loading = true, error = null)
        favoriteChannels.value = libraryRepository.favorites().map { favorite ->
            when (val result = kickClient.getChannel(favorite.slug)) {
                is KickResult.Success -> result.value.copy(
                    displayName = result.value.safeDisplayName.ifBlank { favorite.displayName },
                    avatarUrl = result.value.avatarUrl ?: favorite.avatarUrl
                )
                is KickResult.Failure -> favorite.toKickChannel()
            }
        }
        followedSection.value = HomeSectionState(favoriteChannels.value)
    }

    suspend fun refreshBrowse() {
        topSection.value = topSection.value.copy(loading = true, error = null)
        when (val result = kickClient.getLiveStreams()) {
            is KickResult.Success -> topSection.value = HomeSectionState(result.value)
            is KickResult.Failure -> {
                topSection.value = topSection.value.copy(loading = false, error = result.reason)
                statusMessage.value = "Browse load failed (${result.reason})"
            }
        }
    }

    suspend fun refreshCategory(name: String, slug: String, announce: Boolean) {
        val request = categoryRequestGate.next()
        selectedCategory.value = name
        selectedCategorySlug.value = slug
        categorySection.value = categorySection.value.copy(loading = true, error = null)
        if (announce) statusMessage.value = "Loading $name"
        val result = kickClient.getCategoryStreams(slug)
        if (!categoryRequestGate.isCurrent(request)) return
        when (result) {
            is KickResult.Success -> {
                categorySection.value = HomeSectionState(result.value)
                if (announce) statusMessage.value = "${result.value.size} live in $name"
            }
            is KickResult.Failure -> {
                categorySection.value = categorySection.value.copy(loading = false, error = result.reason)
                if (announce) statusMessage.value = "Category load failed (${result.reason})"
            }
        }
    }

    fun navigate(route: AppRoute) {
        previewCoordinator.clear()
        navigator.navigate(route)
    }

    fun navigateBack() {
        previewCoordinator.clear()
        navigator.back()
    }

    fun openLiveStream(stream: KickStream) {
        previewCoordinator.clear()
        scope.launch {
            val source = previewSourceResolver.resolve(
                tv.gl0rg.kick.ui.preview.PreviewRequest(stream.slug, stream.hlsUrl)
            )
            navigate(
                AppRoute.Player(
                    source?.let { PlaybackRoute.Native(it, isLive = true) }
                        ?: StreamResolver.resolve(stream)
                )
            )
        }
    }

    fun loadCategory(name: String, slug: String) {
        scope.launch {
            refreshCategory(name, slug, announce = true)
        }
    }

    fun runSearch(input: String) {
        val query = input.trim()
        if (query.isBlank()) {
            statusMessage.value = "Enter search text"
            return
        }
        searchHistory.value = (listOf(query) + searchHistory.value.filterNot { it.equals(query, ignoreCase = true) }).take(8)
        statusMessage.value = "Searching $query"
        val request = searchRequestGate.next()
        scope.launch {
            when (val result = kickClient.searchChannels(query)) {
                is KickResult.Success -> {
                    val exactFallback = if (result.value.channels.isEmpty()) {
                        when (val exact = kickClient.getChannel(query.toKickChannelSlug())) {
                            is KickResult.Success -> listOf(exact.value)
                            is KickResult.Failure -> emptyList()
                        }
                    } else {
                        emptyList()
                    }
                    if (!searchRequestGate.isCurrent(request)) return@launch
                    searchResults.value = (result.value.channels + exactFallback).distinctBy { it.slug }
                    statusMessage.value = "${searchResults.value.size} results"
                }
                is KickResult.Failure -> if (searchRequestGate.isCurrent(request)) {
                    statusMessage.value = "Search failed (${result.reason})"
                }
            }
        }
    }

    fun startLocalLoginServer() {
        loginPhase.value = LoginPhase.Waiting
        localLoginServer.start(
            scope = scope,
            onPhase = { phase -> scope.launch { loginPhase.value = phase } },
            onLogin = {
                scope.launch {
                    isLoggedIn.value = true
                    loginPhase.value = LoginPhase.Linked
                    statusMessage.value = "Kick session linked"
                    localLoginServer.stop()
                    previewCoordinator.clear()
                    navigator.reset(AppRoute.Home)
                }
            },
            onError = { reason -> scope.launch { statusMessage.value = "Login server error ($reason)" } }
        )
        localLoginUrl.value = localLoginServer.url
        statusMessage.value = localLoginUrl.value?.let { "Open $it" } ?: "Login server unavailable"
    }

    LaunchedEffect(Unit) {
        refreshFavorites()
        refreshBrowse()
        refreshCategory("Just Chatting", "just-chatting", announce = true)
        while (true) {
            delay(120_000)
            refreshFavorites()
            refreshBrowse()
            refreshCategory(selectedCategory.value, selectedCategorySlug.value, announce = false)
        }
    }

    val openChannel: (String) -> Unit = { input ->
        val slug = input.toKickChannelSlug()
        if (slug.isBlank()) {
            statusMessage.value = "Enter channel slug"
        } else {
            statusMessage.value = "Loading $slug"
            scope.launch {
                when (val result = kickClient.getChannel(slug)) {
                    is KickResult.Success -> {
                        val videos = when (val videoResult = kickClient.getChannelVideos(slug)) {
                            is KickResult.Success -> videoResult.value
                            is KickResult.Failure -> emptyList()
                        }
                        statusMessage.value = null
                        navigate(AppRoute.Channel(result.value, videos))
                    }
                    is KickResult.Failure -> statusMessage.value = "Could not open $slug (${result.reason})"
                }
            }
        }
    }

    PreviewLifecycleEffect(previewCoordinator)
    DisposableEffect(previewCoordinator, localLoginServer) {
        onDispose {
            previewCoordinator.close()
            localLoginServer.stop()
        }
    }

    BackHandler(enabled = navigator.current != AppRoute.Home) {
        navigateBack()
    }

    when (val currentRoute = navigator.current) {
        AppRoute.Home -> HomeScreen(
            onSearch = { navigate(AppRoute.Search) },
            onOpenSettings = { navigate(AppRoute.Settings) },
            onOpenLogin = { navigate(AppRoute.Settings) },
            onOpenChannel = openChannel,
            onOpenStream = ::openLiveStream,
            onBrowseCategory = { name, slug ->
                loadCategory(name, slug)
            },
            followed = followedSection.value,
            topStreams = topSection.value,
            categoryStreams = categorySection.value,
            categories = homeCategories,
            selectedCategorySlug = selectedCategorySlug.value,
            settingsActions = listOf(
                SettingsAction(
                    key = "settings",
                    label = "Settings",
                    icon = Icons.Default.Settings,
                    onClick = { navigate(AppRoute.Settings) }
                )
            ),
            previewCoordinator = previewCoordinator,
            previewPlayer = previewEngine.player,
            focusState = homeFocusState
        )
        AppRoute.Search -> SearchScreen(
            onBack = ::navigateBack,
            onSearch = { runSearch(it) },
            onClearHistory = {
                searchHistory.value = emptyList()
            },
            onOpenChannel = openChannel,
            results = searchResults.value,
            history = searchHistory.value,
            statusMessage = statusMessage.value
        )
        AppRoute.Login -> LoginScreen(
            localLoginUrl = localLoginUrl.value,
            statusMessage = statusMessage.value,
            phase = loginPhase.value,
            onBack = {
                localLoginServer.stop()
                navigateBack()
            },
            onRestartServer = {
                localLoginServer.stop()
                startLocalLoginServer()
            }
        )
        AppRoute.Settings -> SettingsScreen(
            onBack = ::navigateBack,
            themeOption = themeOption,
            onThemeChange = onThemeChange,
            onSignOut = {
                sessionProvider.clear {
                    isLoggedIn.value = false
                    statusMessage.value = "Signed out"
                    previewCoordinator.clear()
                    navigator.reset(AppRoute.Home)
                }
            },
            isLoggedIn = isLoggedIn.value,
            onRefreshLogin = {
                navigate(AppRoute.Login)
                localLoginServer.stop()
                startLocalLoginServer()
            },
            updateStatus = statusMessage.value,
            updateAvailable = availableUpdate.value != null,
            onCheckUpdate = {
                statusMessage.value = "Checking for update"
                scope.launch {
                    when (val result = updateClient.check(BuildConfig.VERSION_NAME)) {
                        is UpdateCheckResult.Available -> {
                            availableUpdate.value = result.update
                            statusMessage.value = "Update ${result.update.latestVersion} available"
                        }
                        is UpdateCheckResult.Current -> {
                            availableUpdate.value = null
                            statusMessage.value = "Up to date (${result.latestVersion})"
                        }
                        is UpdateCheckResult.Failed -> statusMessage.value = "Update check failed (${result.reason})"
                    }
                }
            },
            onInstallUpdate = {
                val update = availableUpdate.value
                if (update == null) {
                    statusMessage.value = "Check for update first"
                } else {
                    statusMessage.value = "Downloading ${update.latestVersion}"
                    scope.launch {
                        runCatching { updateClient.download(appContext, update) }
                            .onSuccess { apkFile ->
                                statusMessage.value = when (val installResult = UpdateInstaller.launch(appContext, apkFile)) {
                                    InstallLaunchResult.InstallerOpened -> "Installer opened"
                                    InstallLaunchResult.PermissionSettingsOpened -> "Allow installs, then install again"
                                    is InstallLaunchResult.Failed -> "Installer failed (${installResult.reason})"
                                }
                            }
                            .onFailure { statusMessage.value = "Download failed (${it.message ?: "unknown"})" }
                    }
                }
            }
        )
        is AppRoute.Channel -> ChannelScreen(
            channel = currentRoute.channel,
            videos = currentRoute.videos,
            isFavorite = favoriteChannels.value.any { it.slug == currentRoute.channel.slug },
            onBack = ::navigateBack,
            onWatch = {
                val stream = currentRoute.channel.stream
                if (stream == null) {
                    statusMessage.value = "Channel offline"
                } else {
                    scope.launch {
                        libraryRepository.markWatched(
                            slug = currentRoute.channel.slug,
                            displayName = currentRoute.channel.safeDisplayName,
                            thumbnailUrl = stream.thumbnailUrl,
                            watchedAtMillis = System.currentTimeMillis()
                        )
                    }
                    openLiveStream(stream)
                }
            },
            onWatchVideo = { video ->
                val source = video.playbackUrl
                if (source == null) {
                    statusMessage.value = "Video source unavailable"
                } else {
                    navigate(AppRoute.Player(PlaybackRoute.Native(source, isLive = false)))
                }
            },
            onFavorite = {
                scope.launch {
                    val favorite = favoriteChannels.value.none { it.slug == currentRoute.channel.slug }
                    libraryRepository.setFavorite(
                        slug = currentRoute.channel.slug,
                        displayName = currentRoute.channel.safeDisplayName,
                        avatarUrl = currentRoute.channel.avatarUrl,
                        favorite = favorite
                    )
                    refreshFavorites()
                    statusMessage.value = if (favorite) {
                        "Favorited ${currentRoute.channel.safeDisplayName}"
                    } else {
                        "Removed ${currentRoute.channel.safeDisplayName} from favorites"
                    }
                }
            },
            statusMessage = statusMessage.value,
            restoreVideoId = channelVideoFocus[currentRoute.channel.slug],
            onVideoFocused = { channelVideoFocus[currentRoute.channel.slug] = it }
        )
        is AppRoute.Player -> PlayerScreen(
            route = currentRoute.route,
            onExit = ::navigateBack
        )
    }
}

private fun FavoriteEntity.toKickChannel(): KickChannel =
    KickChannel(
        slug = slug,
        displayName = displayName,
        avatarUrl = avatarUrl,
        bannerUrl = null,
        stream = null
    )

private fun String.toKickChannelSlug(): String {
    val cleaned = trim().removePrefix("@")
    val withoutScheme = cleaned.removePrefix("https://").removePrefix("http://")
    val withoutHost = when {
        withoutScheme.startsWith("www.kick.com/") -> withoutScheme.removePrefix("www.kick.com/")
        withoutScheme.startsWith("kick.com/") -> withoutScheme.removePrefix("kick.com/")
        else -> withoutScheme
    }
    return withoutHost
        .substringBefore("?")
        .substringBefore("#")
        .trim('/')
        .substringBefore("/")
        .trim()
}
