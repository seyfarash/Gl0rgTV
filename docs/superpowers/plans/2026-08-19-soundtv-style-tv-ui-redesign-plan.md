# Gl0rgTV S0undTV-Style TV UI Redesign Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rebuild Gl0rgTV as a full-width, D-pad-native Android TV feed with a hidden navigation overlay, fast shared live previews, modern channel/settings screens, and reliable full-player controls.

**Architecture:** Replace the monolithic `TvUi.kt` and permanent rail with focused feature packages. Pure navigation and player state machines make remote behavior unit-testable; Compose renders `LazyColumn`/`LazyRow` destinations; one app-scoped preview coordinator owns one Media3 player and resolves HLS only after stable focus.

**Tech Stack:** Kotlin 2.x, Jetpack Compose 1.7.6, AndroidX TV Foundation/Material, Media3 ExoPlayer 1.5.1, coroutines/StateFlow, Robolectric Compose tests, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-08-19-soundtv-style-tv-ui-redesign-design.md`

## Global Constraints

- Base source is `origin/claude/soundtv-ui-login-flow-azdywz` commit `817bb35`; implementation branch is `codex/soundtv-redesign`.
- Android TV only, `minSdk = 26`, `targetSdk = 35`, sideload distribution.
- Preserve Kick data clients, cookie login helper, favorites, search/history, themes, updater, Room data, live playback, and VOD playback.
- Add no backend, OAuth service, chat feature, or Play Store dependency.
- Closed navigation occupies `0 dp`; Left from a row's first item opens it; Right restores the exact prior card.
- Preview debounce is exactly `350L` milliseconds, audio enabled, with one preview player globally.
- Preview and player media stop on focus loss, route change, Back, Home, lifecycle `ON_STOP`, and composition disposal.
- Full playback alone owns `FLAG_KEEP_SCREEN_ON`.
- Card radius is at most `8.dp`; Kick green is reserved for focus, live metadata, and active state.
- Use stable row/item keys and keep all controls inside TV safe margins.

---

### Task 1: Deterministic Focus Memory and Navigation Policy

**Files:**
- Create: `app/src/main/java/tv/gl0rg/kick/ui/navigation/HomeFocusState.kt`
- Create: `app/src/test/java/tv/gl0rg/kick/ui/navigation/HomeFocusStateTest.kt`

**Interfaces:**
- Produces: `enum class HomeRowKey`, `data class HomeFocusTarget(val row: HomeRowKey, val itemKey: String)`, `class HomeFocusState`, and `object HomeNavigationPolicy`.
- `HomeFocusState.record(row, itemKey)`, `lastItem(row): String?`, `lastTarget(): HomeFocusTarget?`, and `clear()` are consumed by the home screen and navigation shell.
- `HomeNavigationPolicy.opensRail(itemIndex: Int, key: Key): Boolean` is consumed by every home row item.

- [ ] **Step 1: Write the failing focus-policy tests**

```kotlin
class HomeFocusStateTest {
    @Test fun leftOnFirstItemOpensRail() {
        assertTrue(HomeNavigationPolicy.opensRail(0, Key.DirectionLeft))
        assertFalse(HomeNavigationPolicy.opensRail(1, Key.DirectionLeft))
        assertFalse(HomeNavigationPolicy.opensRail(0, Key.DirectionRight))
    }

    @Test fun remembersLastItemPerRowAndOverallTarget() {
        val state = HomeFocusState()
        state.record(HomeRowKey.FOLLOWED_LIVE, "alice")
        state.record(HomeRowKey.CATEGORIES, "minecraft")
        assertEquals("alice", state.lastItem(HomeRowKey.FOLLOWED_LIVE))
        assertEquals(HomeFocusTarget(HomeRowKey.CATEGORIES, "minecraft"), state.lastTarget())
    }
}
```

- [ ] **Step 2: Run the focused test and confirm the missing symbols fail compilation**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.ui.navigation.HomeFocusStateTest" --no-daemon`

Expected: FAIL with unresolved references to `HomeFocusState` and `HomeNavigationPolicy`.

- [ ] **Step 3: Implement the pure focus model**

```kotlin
enum class HomeRowKey {
    SEARCH, FOLLOWED_LIVE, FOLLOWED_CHANNELS, CATEGORIES,
    CATEGORY_STREAMS, TOP_STREAMERS, SETTINGS
}

data class HomeFocusTarget(val row: HomeRowKey, val itemKey: String)

class HomeFocusState {
    private val rowItems = mutableMapOf<HomeRowKey, String>()
    private var target: HomeFocusTarget? = null

    fun record(row: HomeRowKey, itemKey: String) {
        rowItems[row] = itemKey
        target = HomeFocusTarget(row, itemKey)
    }

    fun lastItem(row: HomeRowKey): String? = rowItems[row]
    fun lastTarget(): HomeFocusTarget? = target
    fun clear() { rowItems.clear(); target = null }
}

object HomeNavigationPolicy {
    fun opensRail(itemIndex: Int, key: Key): Boolean =
        itemIndex == 0 && key == Key.DirectionLeft
}
```

- [ ] **Step 4: Run the focused test and full unit suite**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.ui.navigation.HomeFocusStateTest" --no-daemon`

Expected: PASS.

Run: `./gradlew.bat testDebugUnitTest --no-daemon`

Expected: PASS with the existing baseline tests unchanged.

- [ ] **Step 5: Commit the focus model**

```powershell
git add app/src/main/java/tv/gl0rg/kick/ui/navigation/HomeFocusState.kt app/src/test/java/tv/gl0rg/kick/ui/navigation/HomeFocusStateTest.kt
git commit -m "Add deterministic TV focus model"
```

---

### Task 2: Hidden Navigation Overlay and Shared TV Primitives

**Files:**
- Create: `app/src/main/java/tv/gl0rg/kick/ui/navigation/TvNavigationShell.kt`
- Create: `app/src/main/java/tv/gl0rg/kick/ui/components/TvComponents.kt`
- Create: `app/src/test/java/tv/gl0rg/kick/ui/navigation/TvNavigationShellTest.kt`

**Interfaces:**
- Consumes: `HomeFocusTarget` from Task 1.
- Produces: `data class TvNavDestination(val key: String, val label: String, val icon: ImageVector, val selected: Boolean, val onClick: () -> Unit)`.
- Produces: `TvNavigationShell(railOpen, destinations, restoreTarget, onRailOpenChange, onRestoreFocus, content)`.
- Produces shared `TvIconButton`, `TvActionButton`, `SectionHeading`, `StatusMessage`, `DestinationScaffold`, and `EmptyRowState` composables.

- [ ] **Step 1: Write a Compose test proving closed rail has no node and Right restores content**

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TvNavigationShellTest {
    @get:Rule val compose = createComposeRule()

    @Test fun closedRailIsAbsentAndRightRestoresTarget() {
        var open by mutableStateOf(false)
        var restored: HomeFocusTarget? = null
        val target = HomeFocusTarget(HomeRowKey.TOP_STREAMERS, "alice")
        compose.setContent {
            TvNavigationShell(
                railOpen = open,
                destinations = listOf(
                    TvNavDestination(
                        key = "home",
                        label = "Home",
                        icon = Icons.Default.Home,
                        selected = true,
                        onClick = {}
                    )
                ),
                restoreTarget = target,
                onRailOpenChange = { open = it },
                onRestoreFocus = { restored = it }
            ) { Text("Feed", Modifier.testTag("feed")) }
        }
        compose.onNodeWithTag("nav-rail").assertDoesNotExist()
        compose.runOnIdle { open = true }
        compose.onNodeWithTag("nav-rail").performKeyInput { pressKey(Key.DirectionRight) }
        compose.runOnIdle { assertEquals(target, restored) }
    }
}
```

- [ ] **Step 2: Run the shell test and verify failure**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.ui.navigation.TvNavigationShellTest" --no-daemon`

Expected: FAIL because `TvNavigationShell` and `TvNavDestination` do not exist.

- [ ] **Step 3: Implement an overlay shell, not a measured sidebar**

```kotlin
@Composable
fun TvNavigationShell(
    railOpen: Boolean,
    destinations: List<TvNavDestination>,
    restoreTarget: HomeFocusTarget?,
    onRailOpenChange: (Boolean) -> Unit,
    onRestoreFocus: (HomeFocusTarget) -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        content()
        AnimatedVisibility(
            visible = railOpen,
            enter = slideInHorizontally { -it },
            exit = slideOutHorizontally { -it },
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            NavigationRail(
                Modifier
                    .testTag("nav-rail")
                    .fillMaxHeight()
                    .width(260.dp)
                    .focusable()
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionRight) {
                            onRailOpenChange(false)
                            restoreTarget?.let(onRestoreFocus)
                            true
                        } else false
                    }
            ) { destinations.forEach { TvNavigationItem(it) } }
        }
    }
    BackHandler(railOpen) { onRailOpenChange(false) }
}
```

Implement the shared controls in `TvComponents.kt` with `8.dp` maximum shape radius, fixed control heights, visible focus outline/scale, Material icons, and semantic test tags. Do not import the old `TvShell` into the new files.

- [ ] **Step 4: Run shell and regression tests**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.ui.navigation.TvNavigationShellTest" --no-daemon`

Expected: PASS; `nav-rail` is absent when closed and Right invokes restoration.

Run: `./gradlew.bat testDebugUnitTest --no-daemon`

Expected: PASS.

- [ ] **Step 5: Commit navigation shell and primitives**

```powershell
git add app/src/main/java/tv/gl0rg/kick/ui/navigation app/src/main/java/tv/gl0rg/kick/ui/components app/src/test/java/tv/gl0rg/kick/ui/navigation
git commit -m "Add hidden TV navigation overlay"
```

---

### Task 3: One Shared Debounced Preview Player

**Files:**
- Create: `app/src/main/java/tv/gl0rg/kick/ui/preview/PreviewCoordinator.kt`
- Create: `app/src/main/java/tv/gl0rg/kick/ui/preview/KickPreviewSourceResolver.kt`
- Create: `app/src/main/java/tv/gl0rg/kick/ui/preview/Media3PreviewEngine.kt`
- Create: `app/src/main/java/tv/gl0rg/kick/ui/preview/PreviewSurface.kt`
- Create: `app/src/test/java/tv/gl0rg/kick/ui/preview/PreviewCoordinatorTest.kt`
- Create: `app/src/test/java/tv/gl0rg/kick/ui/preview/KickPreviewSourceResolverTest.kt`

**Interfaces:**
- Produces: `data class PreviewRequest(val slug: String, val hlsUrl: String?)`.
- Produces: `sealed interface PreviewState { Idle; Loading(slug); Playing(slug); Failed(slug) }`.
- Produces: `interface PreviewSourceResolver { suspend fun resolve(request: PreviewRequest): String? }`.
- Produces: `interface PreviewEngine { fun play(url: String); fun stop(); fun release() }`.
- Produces: `PreviewCoordinator(scope, resolver, engine, delayMillis = 350L)` with `val state: StateFlow<PreviewState>`, `focus(request)`, `blur(slug)`, `clear()`, and `close()`.
- Produces: `Media3PreviewEngine.player: ExoPlayer` consumed by `PreviewSurface`.

- [ ] **Step 1: Write coroutine tests for debounce, cancellation, one owner, and cleanup**

```kotlin
@Test fun previewStartsAt350MsAndReplacementStopsOldPlayback() = runTest {
    val engine = FakePreviewEngine()
    val coordinator = PreviewCoordinator(this, FakeResolver(), engine, 350L)
    coordinator.focus(PreviewRequest("alice", "https://cdn/alice.m3u8"))
    advanceTimeBy(349)
    assertTrue(engine.played.isEmpty())
    advanceTimeBy(1); runCurrent()
    assertEquals(listOf("https://cdn/alice.m3u8"), engine.played)

    coordinator.focus(PreviewRequest("bob", "https://cdn/bob.m3u8"))
    assertEquals(2, engine.stopCount)
    coordinator.blur("alice")
    assertEquals(2, engine.stopCount)
    advanceTimeBy(350); runCurrent()
    assertEquals("https://cdn/bob.m3u8", engine.played.last())
}

@Test fun clearAndCloseCancelPendingMedia() = runTest {
    val engine = FakePreviewEngine()
    val coordinator = PreviewCoordinator(this, FakeResolver(), engine)
    coordinator.focus(PreviewRequest("alice", null))
    coordinator.clear(); advanceUntilIdle()
    assertTrue(engine.played.isEmpty())
    coordinator.close()
    assertEquals(1, engine.releaseCount)
}

private class FakeResolver : PreviewSourceResolver {
    override suspend fun resolve(request: PreviewRequest): String? = request.hlsUrl
}

private class FakePreviewEngine : PreviewEngine {
    val played = mutableListOf<String>()
    var stopCount = 0
    var releaseCount = 0
    override fun play(url: String) { played += url }
    override fun stop() { stopCount++ }
    override fun release() { releaseCount++ }
}
```

Add resolver tests proving a direct URL performs no channel request, a missing URL calls `KickClient.getChannel(slug)`, failures return `null`, and the same slug is served from the bounded session cache.

- [ ] **Step 2: Run both preview test classes and confirm failure**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.ui.preview.*" --no-daemon`

Expected: FAIL because preview classes do not exist.

- [ ] **Step 3: Implement coordinator, resolver, Media3 engine, and surface**

```kotlin
class PreviewCoordinator(
    private val scope: CoroutineScope,
    private val resolver: PreviewSourceResolver,
    private val engine: PreviewEngine,
    private val delayMillis: Long = 350L
) {
    private val mutableState = MutableStateFlow<PreviewState>(PreviewState.Idle)
    val state: StateFlow<PreviewState> = mutableState.asStateFlow()
    private var job: Job? = null
    private var requestedSlug: String? = null

    fun focus(request: PreviewRequest) {
        job?.cancel()
        engine.stop()
        requestedSlug = request.slug
        mutableState.value = PreviewState.Loading(request.slug)
        job = scope.launch {
            delay(delayMillis)
            val url = resolver.resolve(request)
            if (url == null) mutableState.value = PreviewState.Failed(request.slug)
            else { engine.play(url); mutableState.value = PreviewState.Playing(request.slug) }
        }
    }

    fun blur(slug: String) {
        if (requestedSlug == slug) clear()
    }

    fun clear() {
        job?.cancel(); job = null; requestedSlug = null
        engine.stop(); mutableState.value = PreviewState.Idle
    }
    fun close() { clear(); engine.release() }
}
```

`KickPreviewSourceResolver` must validate `.m3u8` URLs, use `KickClient.getChannel`, and keep a 24-entry access-ordered map. `Media3PreviewEngine` uses the same Kick `Origin`, `Referer`, and Android TV user-agent headers as full playback, sets volume to `1f`, and disables Media3 UI controls. `PreviewSurface` attaches/detaches only; it never creates another player.

- [ ] **Step 4: Run preview tests and full suite**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.ui.preview.*" --no-daemon`

Expected: PASS with virtual time proving the exact debounce.

Run: `./gradlew.bat testDebugUnitTest --no-daemon`

Expected: PASS.

- [ ] **Step 5: Commit shared preview ownership**

```powershell
git add app/src/main/java/tv/gl0rg/kick/ui/preview app/src/test/java/tv/gl0rg/kick/ui/preview
git commit -m "Add shared fast live preview player"
```

---

### Task 4: Modern Stream, Channel, Category, and Settings Cards

**Files:**
- Create: `app/src/main/java/tv/gl0rg/kick/ui/components/StreamCard.kt`
- Create: `app/src/main/java/tv/gl0rg/kick/ui/components/ChannelAvatarCard.kt`
- Create: `app/src/main/java/tv/gl0rg/kick/ui/components/CategoryCard.kt`
- Create: `app/src/main/java/tv/gl0rg/kick/ui/components/SettingsActionCard.kt`
- Create: `app/src/main/java/tv/gl0rg/kick/ui/home/HomeRows.kt`
- Create: `app/src/test/java/tv/gl0rg/kick/ui/components/StreamCardTest.kt`
- Delete: `app/src/test/java/tv/gl0rg/kick/ui/BigPreviewCardTest.kt`

**Interfaces:**
- Consumes: `PreviewCoordinator`, `PreviewState`, `Media3PreviewEngine.player`, `HomeRowKey`, and `HomeNavigationPolicy`.
- Produces: `StreamCard(stream, focused, previewState, previewPlayer, onFocusChanged, onClick, modifier)`.
- Produces: `FollowedLiveRow`, `FollowedChannelsRow`, `CategoriesRow`, `StreamRow`, and `SettingsActionsRow`, each accepting stable keys and `onOpenRail`.
- Produces: `data class HomeCategory(val name: String, val slug: String, val posterUrl: String?)`.
- Produces: `data class SettingsAction(val key: String, val label: String, val icon: ImageVector, val selected: Boolean = false, val onClick: () -> Unit)`.

- [ ] **Step 1: Replace the old card test with focused/unfocused semantic tests**

```kotlin
@Test fun focusedLiveCardShowsIdentityMetadataAndPreviewSlot() {
    compose.setContent {
        StreamCard(
            stream = KickStream(
                slug = "alice",
                title = "Night stream",
                category = "Just Chatting",
                thumbnailUrl = null,
                viewerCount = 4200,
                isMature = false,
                hlsUrl = null
            ),
            focused = true,
            previewState = PreviewState.Playing("alice"),
            previewPlayer = null,
            onFocusChanged = {},
            onClick = {}
        )
    }
    compose.onNodeWithText("alice").assertIsDisplayed()
    compose.onNodeWithText("4.2K viewers").assertIsDisplayed()
    compose.onNodeWithTag("live-badge-alice").assertIsDisplayed()
    compose.onNodeWithTag("preview-alice").assertExists()
}

@Test fun unfocusedCardKeepsMetadataReadableWithoutPreviewSurface() {
    compose.setContent {
        StreamCard(
            stream = KickStream(
                slug = "alice",
                title = "Night stream",
                category = "Just Chatting",
                thumbnailUrl = null,
                viewerCount = 4200,
                isMature = false,
                hlsUrl = null
            ),
            focused = false,
            previewState = PreviewState.Idle,
            previewPlayer = null,
            onFocusChanged = {},
            onClick = {}
        )
    }
    compose.onNodeWithText("alice").assertIsDisplayed()
    compose.onNodeWithText("Night stream").assertIsDisplayed()
    compose.onNodeWithTag("preview-alice").assertDoesNotExist()
}
```

- [ ] **Step 2: Run the component test and verify failure**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.ui.components.StreamCardTest" --no-daemon`

Expected: FAIL because the new card does not exist.

- [ ] **Step 3: Build fixed-format card components and lazy rows**

```kotlin
var focusedSlug by rememberSaveable(rowKey) { mutableStateOf<String?>(null) }
LazyRow(
    state = rowState,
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
                }
            },
            onClick = { onOpenStream(stream) },
            modifier = Modifier.onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    HomeNavigationPolicy.opensRail(index, event.key)
                ) { onOpenRail(); true } else false
            }
        )
    }
}
```

Use Coil thumbnails, fixed 16:9 geometry, stable row height, one-line ellipsis, visible outline plus restrained scale on focus, LIVE/viewer labels, and a Kick-green detail strip for active cards. Category cards use posters; followed channels use avatars and live badges; settings actions use Material icons and equal dimensions.

- [ ] **Step 4: Run card and regression tests**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.ui.components.StreamCardTest" --no-daemon`

Expected: PASS.

Run: `./gradlew.bat testDebugUnitTest --no-daemon`

Expected: PASS after removing the obsolete `BigPreviewCardTest`.

- [ ] **Step 5: Commit cards and rows**

```powershell
git add app/src/main/java/tv/gl0rg/kick/ui/components app/src/main/java/tv/gl0rg/kick/ui/home app/src/test/java/tv/gl0rg/kick/ui/components app/src/test/java/tv/gl0rg/kick/ui/BigPreviewCardTest.kt
git commit -m "Build modern TV feed cards and rows"
```

---

### Task 5: Full-Width Lazy Home Feed and In-Place Categories

**Files:**
- Rewrite: `app/src/main/java/tv/gl0rg/kick/ui/HomeScreen.kt`
- Modify: `app/src/main/java/tv/gl0rg/kick/ui/HomeFeed.kt`
- Create: `app/src/main/java/tv/gl0rg/kick/ui/home/HomeSectionState.kt`
- Create: `app/src/test/java/tv/gl0rg/kick/ui/HomeScreenTest.kt`
- Modify: `app/src/test/java/tv/gl0rg/kick/ui/HomeFeedTest.kt`

**Interfaces:**
- Consumes: row/card APIs from Task 4 and `TvNavigationShell` from Task 2.
- Produces: `data class HomeSectionState<T>(val data: T, val loading: Boolean = false, val error: String? = null)`.
- Replaces `HomeScreen` parameters with independent `HomeSectionState` values plus `previewCoordinator`, `previewPlayer`, and `focusState`.
- `onBrowseCategory(name, slug)` updates `CATEGORY_STREAMS` in the same route; `onOpenStream` opens player directly.
- Exact public signature:

```kotlin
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
)
```

- [ ] **Step 1: Write home composition and sorting tests**

```kotlin
@Test fun homeShowsSectionsInReferenceOrderWithoutPermanentRail() {
    compose.setContent {
        val scope = rememberCoroutineScope()
        val coordinator = remember {
            PreviewCoordinator(
                scope = scope,
                resolver = object : PreviewSourceResolver {
                    override suspend fun resolve(request: PreviewRequest) = request.hlsUrl
                },
                engine = object : PreviewEngine {
                    override fun play(url: String) = Unit
                    override fun stop() = Unit
                    override fun release() = Unit
                }
            )
        }
        HomeScreen(
            onSearch = {}, onOpenSettings = {}, onOpenLogin = {},
            onOpenChannel = {}, onOpenStream = {}, onBrowseCategory = { _, _ -> },
            followed = HomeSectionState(emptyList()),
            topStreams = HomeSectionState(emptyList()),
            categoryStreams = HomeSectionState(emptyList()),
            categories = listOf(HomeCategory("Minecraft", "minecraft", null)),
            selectedCategorySlug = "minecraft",
            settingsActions = emptyList(),
            previewCoordinator = coordinator,
            previewPlayer = null,
            focusState = HomeFocusState()
        )
    }
    compose.onNodeWithText("Followed Live").assertIsDisplayed()
    compose.onNodeWithText("Followed Channels").assertExists()
    compose.onNodeWithText("Categories").assertExists()
    compose.onNodeWithText("Top Streamers").assertExists()
    compose.onNodeWithTag("nav-rail").assertDoesNotExist()
}

@Test fun categoryStreamsAreSortedHighestViewerCountFirst() {
    fun stream(slug: String, viewers: Int) = KickStream(
        slug, slug, "Games", null, viewers, false, null
    )
    val sorted = HomeFeed.sortedByViewers(listOf(stream("small", 5), stream("big", 500)))
    assertEquals(listOf("big", "small"), sorted.map { it.slug })
}
```

Add a D-pad test that focuses the first item, presses Left, and asserts `nav-rail` exists. Add a callback test selecting `Minecraft` and verifying `onBrowseCategory("Minecraft", "minecraft")` without route navigation.

- [ ] **Step 2: Run home tests and verify failure**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.ui.HomeScreenTest" --tests "tv.gl0rg.kick.ui.HomeFeedTest" --no-daemon`

Expected: FAIL because the new section state, tags, and sort function are absent.

- [ ] **Step 3: Rewrite home as one `LazyColumn` of `LazyRow` sections**

```kotlin
LazyColumn(
    state = columnState,
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(vertical = 28.dp),
    verticalArrangement = Arrangement.spacedBy(30.dp)
) {
    item(key = HomeRowKey.SEARCH) { HomeHeader(onSearch) }
    item(key = HomeRowKey.FOLLOWED_LIVE) {
        FollowedLiveRow(followed, previewCoordinator, previewPlayer, focusState, onOpenStream, ::openRail)
    }
    item(key = HomeRowKey.FOLLOWED_CHANNELS) {
        FollowedChannelsRow(followed, focusState, onOpenChannel, onOpenStream, ::openRail)
    }
    item(key = HomeRowKey.CATEGORIES) {
        CategoriesRow(categories, selectedCategorySlug, focusState, onBrowseCategory, ::openRail)
    }
    item(key = HomeRowKey.CATEGORY_STREAMS) {
        StreamRow(HomeRowKey.CATEGORY_STREAMS, categoryStreams, previewCoordinator, previewPlayer, focusState, onOpenStream, ::openRail)
    }
    item(key = HomeRowKey.TOP_STREAMERS) {
        StreamRow(HomeRowKey.TOP_STREAMERS, topStreams, previewCoordinator, previewPlayer, focusState, onOpenStream, ::openRail)
    }
    item(key = HomeRowKey.SETTINGS) {
        SettingsActionsRow(settingsActions, focusState, ::openRail)
    }
}
```

Each row renders its own loading skeleton, retry/empty message, or retained data. The selected category row updates in place and calls `HomeFeed.sortedByViewers`. The hidden rail destinations scroll the column to row keys; no permanent width/padding is allocated. Search is one icon in `HomeHeader`. Restore focus only after the target key appears.

- [ ] **Step 4: Run home, Compose, and full unit tests**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.ui.HomeScreenTest" --tests "tv.gl0rg.kick.ui.HomeFeedTest" --no-daemon`

Expected: PASS including Left-to-rail and category callback tests.

Run: `./gradlew.bat testDebugUnitTest --no-daemon`

Expected: PASS.

- [ ] **Step 5: Commit the new home feed**

```powershell
git add app/src/main/java/tv/gl0rg/kick/ui/HomeScreen.kt app/src/main/java/tv/gl0rg/kick/ui/HomeFeed.kt app/src/main/java/tv/gl0rg/kick/ui/home/HomeSectionState.kt app/src/test/java/tv/gl0rg/kick/ui/HomeScreenTest.kt app/src/test/java/tv/gl0rg/kick/ui/HomeFeedTest.kt
git commit -m "Replace home with full-width lazy TV feed"
```

---

### Task 6: Player Overlay State, Quality Panel, VOD Seeking, and Lifecycle Stop

**Files:**
- Create: `app/src/main/java/tv/gl0rg/kick/player/PlayerOverlayState.kt`
- Create: `app/src/main/java/tv/gl0rg/kick/player/PlayerControls.kt`
- Rewrite: `app/src/main/java/tv/gl0rg/kick/player/PlayerScreen.kt`
- Create: `app/src/test/java/tv/gl0rg/kick/player/PlayerOverlayStateTest.kt`
- Modify: `app/src/test/java/tv/gl0rg/kick/player/StreamResolverTest.kt`

**Interfaces:**
- Produces: `enum class PlayerQuality(label, maxWidth, maxHeight)`.
- Produces: `enum class PlayerBackResult { CLOSE_QUALITY, CLOSE_CONTROLS, EXIT_PLAYER }`.
- Produces: `class PlayerOverlayState` with `controlsVisible`, `qualityVisible`, `showControls()`, `showQuality()`, `selectQuality()`, `onBack()`.
- Changes: `PlayerScreen(route: PlaybackRoute, onExit: () -> Unit, modifier: Modifier = Modifier)`.
- Produces: separate `BottomTransportControls` and `QualityPanel` composables.

- [ ] **Step 1: Write pure tests for Back ordering and quality limits**

```kotlin
@Test fun backClosesQualityThenControlsThenPlayer() {
    val state = PlayerOverlayState()
    state.showControls(); state.showQuality()
    assertEquals(PlayerBackResult.CLOSE_QUALITY, state.onBack())
    assertEquals(PlayerBackResult.CLOSE_CONTROLS, state.onBack())
    assertEquals(PlayerBackResult.EXIT_PLAYER, state.onBack())
}

@Test fun qualityDefinitionsMapToTrackLimits() {
    assertEquals(1920 to 1080, PlayerQuality.HIGH.maxWidth to PlayerQuality.HIGH.maxHeight)
    assertEquals(1280 to 720, PlayerQuality.MEDIUM.maxWidth to PlayerQuality.MEDIUM.maxHeight)
    assertEquals(854 to 480, PlayerQuality.LOW.maxWidth to PlayerQuality.LOW.maxHeight)
}
```

- [ ] **Step 2: Run player tests and verify failure**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.player.PlayerOverlayStateTest" --no-daemon`

Expected: FAIL because the state machine is absent/private.

- [ ] **Step 3: Implement state machine and rebuild the player overlay**

```kotlin
BackHandler {
    when (overlayState.onBack()) {
        PlayerBackResult.CLOSE_QUALITY -> Unit
        PlayerBackResult.CLOSE_CONTROLS -> Unit
        PlayerBackResult.EXIT_PLAYER -> {
            player.stop()
            onExit()
        }
    }
}

DisposableEffect(lifecycleOwner, player) {
    val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_STOP) player.stop()
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
        lifecycleOwner.lifecycle.removeObserver(observer)
        player.stop()
        player.release()
    }
}
```

Render bottom controls only when visible. Render quality as a right-aligned fixed-width panel with Auto/1080p/720p/480p rows; selecting one updates `DefaultTrackSelector` and closes the panel. Live gets Catch Up (`seekToDefaultPosition(); play()`); VOD gets ±10-second D-pad/media-key seeking, elapsed/duration labels, and progress. Auto-hide controls after 5 seconds only when quality is closed. Add/clear `FLAG_KEEP_SCREEN_ON` around `PlayerScreen`, covering native and fallback full playback but never previews. Observe lifecycle in `WebViewPlayer` too: `ON_STOP` must call `onPause()`, `pauseTimers()`, and `stopLoading()`; disposal and Back must detach the client and destroy the WebView.

- [ ] **Step 4: Run player and full tests**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.player.*" --no-daemon`

Expected: PASS.

Run: `./gradlew.bat testDebugUnitTest --no-daemon`

Expected: PASS.

- [ ] **Step 5: Commit player behavior**

```powershell
git add app/src/main/java/tv/gl0rg/kick/player app/src/test/java/tv/gl0rg/kick/player
git commit -m "Rebuild live and VOD player controls"
```

---

### Task 7: Immersive Channel and Modern Search, Settings, and Login Destinations

**Files:**
- Rewrite: `app/src/main/java/tv/gl0rg/kick/ui/ChannelScreen.kt`
- Rewrite: `app/src/main/java/tv/gl0rg/kick/ui/SearchScreen.kt`
- Rewrite: `app/src/main/java/tv/gl0rg/kick/ui/SettingsScreen.kt`
- Rewrite: `app/src/main/java/tv/gl0rg/kick/ui/LoginScreen.kt`
- Create: `app/src/test/java/tv/gl0rg/kick/ui/ChannelScreenTest.kt`
- Create: `app/src/test/java/tv/gl0rg/kick/ui/SearchScreenTest.kt`
- Create: `app/src/test/java/tv/gl0rg/kick/ui/SettingsScreenTest.kt`

**Interfaces:**
- Consumes: `DestinationScaffold`, modern card primitives, theme tokens, current screen callbacks, and current login/update models.
- Keeps existing public callback contracts, except `ChannelScreen` receives `isFavorite: Boolean` so Favorite can toggle accurately.
- `ChannelScreen` restores its remembered item after player Back through the app navigator in Task 8.

- [ ] **Step 1: Write destination tests for visible content and bounded layouts**

```kotlin
@Test fun liveChannelShowsHeroWatchFavoriteAndBroadcasts() {
    val stream = KickStream("alice", "Night stream", "Chat", null, 4200, false, null)
    compose.setContent {
        ChannelScreen(
            channel = KickChannel("alice", "alice", null, null, stream),
            videos = listOf(KickVideo(1, "Yesterday", null, 100, 60_000, "https://cdn/vod.m3u8")),
            isFavorite = true,
            onBack = {}, onWatch = {}, onWatchVideo = {}, onFavorite = {},
            statusMessage = null
        )
    }
    compose.onNodeWithText("alice").assertIsDisplayed()
    compose.onNodeWithText("Watch Live").assertIsDisplayed()
    compose.onNodeWithText("Favorited").assertIsDisplayed()
    compose.onNodeWithText("Past Broadcasts").assertIsDisplayed()
}

@Test fun searchResultAlwaysShowsChannelNameAndClearHistory() {
    compose.setContent {
        SearchScreen(
            onBack = {}, onSearch = {}, onClearHistory = {}, onOpenChannel = {},
            results = listOf(KickChannel("alice", "alice", null, null, null)),
            history = listOf("ali"),
            statusMessage = null
        )
    }
    compose.onNodeWithText("alice").assertIsDisplayed()
    compose.onNodeWithContentDescription("Clear search history").assertIsDisplayed()
}

@Test fun settingsExposesSessionThemeUpdateAndPlaybackActions() {
    compose.setContent {
        SettingsScreen(
            onBack = {}, themeOption = ThemeOption.Kick, onThemeChange = {}, onSignOut = {},
            isLoggedIn = true, onRefreshLogin = {}, updateStatus = null,
            updateAvailable = false, onCheckUpdate = {}, onInstallUpdate = {}
        )
    }
    listOf("Kick Session", "Appearance", "Playback", "Updates", "About")
        .forEach { compose.onNodeWithText(it).assertExists() }
}
```

- [ ] **Step 2: Run destination tests and verify failure**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.ui.ChannelScreenTest" --tests "tv.gl0rg.kick.ui.SearchScreenTest" --tests "tv.gl0rg.kick.ui.SettingsScreenTest" --no-daemon`

Expected: FAIL because new labels/layout contracts are absent.

- [ ] **Step 3: Rebuild all secondary destinations without persistent rails**

Use `DestinationScaffold` with a compact Back icon and title. Channel uses banner as full-width hero background, avatar/identity over readable scrim, Watch/Favorite actions, and a `LazyRow` of every returned broadcast with stable `video.id` keys. Search uses a readable result grid/row with avatar, name, slug, live badge, wildcard results, and an icon-only clear-history control. Settings uses equal-size icon tiles and focused sub-sections for session, appearance, playback, updates, and about. Login keeps QR and local URL, explicitly says the phone/computer must share Wi-Fi, links to real Kick login from the helper, and gives numbered browser-devtools Cookie-header instructions without discussing backend architecture.

```kotlin
TvActionButton(
    label = if (isFavorite) "Favorited" else "Favorite",
    icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
    selected = isFavorite,
    onClick = onFavorite
)
```

- [ ] **Step 4: Run destination and full tests**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.ui.ChannelScreenTest" --tests "tv.gl0rg.kick.ui.SearchScreenTest" --tests "tv.gl0rg.kick.ui.SettingsScreenTest" --no-daemon`

Expected: PASS.

Run: `./gradlew.bat testDebugUnitTest --no-daemon`

Expected: PASS.

- [ ] **Step 5: Commit destination redesigns**

```powershell
git add app/src/main/java/tv/gl0rg/kick/ui/ChannelScreen.kt app/src/main/java/tv/gl0rg/kick/ui/SearchScreen.kt app/src/main/java/tv/gl0rg/kick/ui/SettingsScreen.kt app/src/main/java/tv/gl0rg/kick/ui/LoginScreen.kt app/src/test/java/tv/gl0rg/kick/ui
git commit -m "Modernize channel search login and settings"
```

---

### Task 8: App Navigation Stack, Independent Loading, and Global Media Cleanup

**Files:**
- Create: `app/src/main/java/tv/gl0rg/kick/navigation/AppNavigator.kt`
- Rewrite: `app/src/main/java/tv/gl0rg/kick/Gl0rgTvApp.kt`
- Modify: `app/src/main/java/tv/gl0rg/kick/MainActivity.kt`
- Create: `app/src/test/java/tv/gl0rg/kick/navigation/AppNavigatorTest.kt`
- Create: `app/src/test/java/tv/gl0rg/kick/Gl0rgTvAppTest.kt`

**Interfaces:**
- Produces: `class AppNavigator(start: AppRoute = AppRoute.Home)` with observable `current`, `navigate(route)`, `back(): Boolean`, and `reset(route)`.
- Consumes: one remembered `Media3PreviewEngine`, `KickPreviewSourceResolver`, `PreviewCoordinator`, and `HomeFocusState`.
- Changes: all route transitions call `previewCoordinator.clear()` before navigation.
- Changes: app lifecycle `ON_STOP` calls `previewCoordinator.clear()`; disposal calls `previewCoordinator.close()` and `localLoginServer.stop()`.
- Produces internal `PreviewLifecycleEffect(coordinator: PreviewCoordinator)` so lifecycle cleanup is testable without constructing the complete app graph.

- [ ] **Step 1: Write route-stack and app-lifecycle tests**

```kotlin
@Test fun playerBackReturnsToExactChannelRoute() {
    val navigator = AppNavigator()
    val channel = AppRoute.Channel(
        KickChannel("alice", "Alice", null, null, null),
        emptyList()
    )
    navigator.navigate(channel)
    navigator.navigate(AppRoute.Player(PlaybackRoute.Native("https://cdn/live.m3u8")))
    assertTrue(navigator.back())
    assertEquals(channel, navigator.current)
}

@Test fun backFromSearchReturnsHomeAndHomeCannotPop() {
    val navigator = AppNavigator()
    navigator.navigate(AppRoute.Search)
    assertTrue(navigator.back())
    assertEquals(AppRoute.Home, navigator.current)
    assertFalse(navigator.back())
}
```

In `Gl0rgTvAppTest`, construct `PreviewCoordinator` with a recording `PreviewEngine`, render `PreviewLifecycleEffect(coordinator)`, dispatch the Robolectric activity lifecycle to `ON_STOP`, and assert `stop()` was called and `coordinator.state.value == PreviewState.Idle`.

- [ ] **Step 2: Run navigation/app tests and verify failure**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.navigation.AppNavigatorTest" --tests "tv.gl0rg.kick.Gl0rgTvAppTest" --no-daemon`

Expected: FAIL because `AppNavigator` and injectable app media ownership do not exist.

- [ ] **Step 3: Integrate navigator, section states, lazy resolution, and lifecycle cleanup**

```kotlin
class AppNavigator(start: AppRoute = AppRoute.Home) {
    private val history = ArrayDeque<AppRoute>()
    var current by mutableStateOf(start)
        private set

    fun navigate(route: AppRoute) { history.addLast(current); current = route }
    fun back(): Boolean {
        if (history.isEmpty()) return false
        current = history.removeLast()
        return true
    }
    fun reset(route: AppRoute) { history.clear(); current = route }
}
```

Remove `enrichStreams`; feed calls retain metadata and HLS resolution moves to `KickPreviewSourceResolver` or stream selection. Store favorites/live/category as independent `HomeSectionState` values so one request failure cannot erase other rows. Category results remain sorted descending. Favorite toggling checks `favoriteSlugs()` and removes or adds accordingly. The 120-second refresh updates live status for followed channels and never inserts top-stream results into followed data.

Create preview dependencies once in `Gl0rgTvApp`, pass them to Home, and call `clear()` before every route transition. `PlayerScreen(onExit = { navigator.back() })` owns full playback. Use `DisposableEffect(LocalLifecycleOwner.current)` to stop preview and login server on `ON_STOP`; close/release on disposal. Back delegates to active screen overlays first, then `navigator.back()`.

- [ ] **Step 4: Run app tests, full tests, and debug assembly**

Run: `./gradlew.bat testDebugUnitTest --tests "tv.gl0rg.kick.navigation.AppNavigatorTest" --tests "tv.gl0rg.kick.Gl0rgTvAppTest" --no-daemon`

Expected: PASS.

Run: `./gradlew.bat testDebugUnitTest assembleDebug --no-daemon`

Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit app integration**

```powershell
git add app/src/main/java/tv/gl0rg/kick/Gl0rgTvApp.kt app/src/main/java/tv/gl0rg/kick/MainActivity.kt app/src/main/java/tv/gl0rg/kick/navigation app/src/test/java/tv/gl0rg/kick/navigation app/src/test/java/tv/gl0rg/kick/Gl0rgTvAppTest.kt
git commit -m "Integrate TV navigation and media lifecycle"
```

---

### Task 9: Remove Legacy UI, Verify Remote Flows, and Prepare Version 0.1.23

**Files:**
- Delete: `app/src/main/java/tv/gl0rg/kick/ui/TvUi.kt`
- Modify: `app/src/main/java/tv/gl0rg/kick/ui/Theme.kt`
- Modify: `app/build.gradle.kts`
- Create: `docs/testing/2026-08-19-tv-redesign-checklist.md`

**Interfaces:**
- Consumes all completed feature modules.
- Produces no new runtime API; removes duplicate legacy components and freezes the release verification matrix.

- [ ] **Step 1: Prove no source still depends on legacy UI symbols**

Run: `rg -n "TvShell|S0undLikeCanvas|BigPreviewCard|FeaturedStreamCard|HeroFeature|CategoryChip|PreviewCard" app/src/main/java`

Expected: no matches. Any match must be migrated to `TvNavigationShell`, `DestinationScaffold`, or the focused component files before deleting `TvUi.kt`.

- [ ] **Step 2: Delete legacy UI and bump the release version**

Delete `TvUi.kt`. Keep `Theme.kt` as the single color-token source, removing aliases formerly needed by `TvUi.kt`. In `app/build.gradle.kts`, set:

```kotlin
versionCode = 24
versionName = "0.1.23"
```

Write the test checklist with these exact D-pad sequences and expected outcomes:

```markdown
- Home first card → Left: rail overlays full-width feed; no gutter remains after Right.
- Home row N item M → Left → Right: focus returns to row N item M.
- Hold Right across Followed Live, Category Live, Top Streamers: only settled card previews.
- Hold focus 350 ms: preview starts with audio; move once: audio/video stop immediately.
- Preview → OK: full live player opens, not channel page.
- Player OK → Quality → Back → Back: quality closes, controls close, video remains.
- Live Catch Up: seek reaches live edge and resumes.
- VOD quality and seek: panel dismisses and transport remains navigable.
- Home button during preview/player: all media stops; full player does not auto-resume.
- Channel → VOD → Back: same channel card regains focus.
- Settings: login, theme, update, about, and sign-out fit 1280x720 and 1920x1080.
```

- [ ] **Step 3: Run static checks, tests, lint, and release assembly**

Run: `./gradlew.bat testDebugUnitTest lintDebug assembleRelease --no-daemon`

Expected: BUILD SUCCESSFUL; signed release is produced when local `keystore.properties` is present.

Run: `git diff --check`

Expected: no whitespace errors.

- [ ] **Step 4: Verify APK identity and signature**

Run: `& "$env:ANDROID_HOME\build-tools\35.0.0\aapt2.exe" dump badging app\build\outputs\apk\release\app-release.apk | Select-String "package:|leanback|application-label"`

Expected: package `tv.gl0rg.kick`, version `0.1.23`, Leanback launcher metadata, and label `Gl0rgTV`.

Run: `& "$env:ANDROID_HOME\build-tools\35.0.0\apksigner.bat" verify --verbose --print-certs app\build\outputs\apk\release\app-release.apk`

Expected: verification succeeds and certificate matches prior Gl0rgTV releases.

- [ ] **Step 5: Commit release preparation**

```powershell
git add app/src/main/java/tv/gl0rg/kick/ui/TvUi.kt app/src/main/java/tv/gl0rg/kick/ui/Theme.kt app/build.gradle.kts docs/testing/2026-08-19-tv-redesign-checklist.md
git commit -m "Prepare Gl0rgTV 0.1.23 redesign release"
```

After this commit, use `superpowers:requesting-code-review`, fix verified findings with TDD, rerun Task 9 verification, then use `superpowers:finishing-a-development-branch`. Do not tag or publish `v0.1.23` until the user approves the tested APK and branch integration.
