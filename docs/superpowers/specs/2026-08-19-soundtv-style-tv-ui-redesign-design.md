# Gl0rgTV S0undTV-Style TV UI Redesign

Date: 2026-08-19

Reference: the 58-second S0undTV interaction video supplied by the user on 2026-08-19.

## Summary

Rebuild Gl0rgTV's Android TV presentation and focus architecture around the interaction model shown in the reference video. The app will retain its current Kick data, login helper, favorites, search, themes, updater, live playback, and VOD playback while replacing the persistent navigation rail, monolithic UI component file, fragile focus flow, and per-card preview ownership.

The result is a full-width, vertically scrolling TV feed with horizontal content rows, expanding live previews, a hidden left navigation overlay, compact settings actions, immersive channel pages, and temporary player overlays.

## Target Source

- Base branch: `origin/claude/soundtv-ui-login-flow-azdywz`
- Base commit: `817bb35` (`v0.1.22`)
- Implementation branch: `codex/soundtv-redesign`
- Platform: Android TV, sideload distribution
- UI stack: Kotlin, Jetpack Compose, Media3 ExoPlayer

## Existing Problems

- A permanent 98 dp navigation rail consumes first-viewport space and does not match the reference interaction model.
- Focus behavior is distributed through generic modifiers and parent containers, making left/right transitions unpredictable.
- `TvUi.kt` combines navigation, cards, theme aliases, feed rows, previews, and other controls in one large file.
- Each focused preview card can create its own ExoPlayer, increasing startup cost and making lifecycle cleanup harder to reason about.
- Top/category preview playback depends on eager stream enrichment, causing slow feed loads and unnecessary channel requests.
- Player controls are visually disconnected from the reference app and do not have a clear overlay stack.
- Channel and settings screens read as utility forms rather than native TV destinations.

## Goals

- Match the reference video's information density, focus feedback, row behavior, and screen composition without copying Twitch branding or assets.
- Make D-pad movement deterministic across vertical rows, horizontal items, the hidden rail, overlays, and route changes.
- Start focused live previews after a 350 ms debounce with audio enabled.
- Guarantee all preview audio/video stops on focus loss, route change, Back, Home, app background, activity stop, or app exit.
- Use one shared preview player so only one preview can load or play at a time.
- Preserve all current user-facing features and stored data.
- Keep playback responsive and prevent Android TV screensaver activation during full playback.

## Non-Goals

- Chat.
- Kick OAuth replacement.
- New backend services.
- Play Store distribution.
- Pixel-for-pixel copying of S0undTV branding, colors, icons, or Twitch-specific features.

## Navigation Architecture

### Root shell

The root shell contains two layers:

1. Full-screen route content.
2. A hidden navigation rail overlay anchored to the left edge.

The rail is absent from layout measurement while closed, so it creates no gutter. Pressing Left from the leftmost focusable item in any home row opens the rail. The rail overlays the still-visible feed. Pressing Right closes the rail and restores focus to the exact item that opened it. Back closes the rail before performing route navigation.

The shell owns rail visibility and focus restoration. Content cards do not independently open or close the rail through duplicated key handlers.

### Focus destinations

Each feed row has a stable row key and remembers its last focused item key. The home screen remembers the last focused row. Returning from player or channel restores both values after content is available.

D-pad behavior:

- Left/Right moves within the active horizontal row.
- Left on the first item opens the hidden rail.
- Up/Down selects the closest item in the neighboring row and scrolls it fully into view.
- Right from the rail restores the previously focused content item.
- Back closes overlays in stack order before leaving a screen.

Focus movement uses explicit focus requesters and stable item keys. It does not rely on an invisible focus trap or a focusable parent container.

## Home Feed

The home screen is one `LazyColumn`. Each content section is a `LazyRow`. No section opens a separate search-like screen merely to display category results.

Section order:

1. Followed live.
2. Followed channels.
3. Categories.
4. Streams in the selected category.
5. Top streamers.
6. Settings and app actions.

The search action is a compact icon at the top-left of the feed. It remains part of the home focus graph but does not become a permanent sidebar.

### Live cards

Unfocused live cards are compact 16:9 tiles with thumbnail, channel name, category/title, and viewer count. After 350 ms of stable focus, the focused card expands into a larger landscape preview with:

- Live video and audio.
- Kick-green information strip.
- Channel avatar and display name.
- Stream title/category.
- Viewer count and LIVE badge.

Moving focus immediately stops the previous preview and returns that card to its compact state. Selecting a live card opens full-screen playback directly. Selecting an offline followed-channel avatar opens the channel page.

### Followed channels

Followed channels use compact avatar-based tiles. Live channels receive a visible LIVE badge. Their live state refreshes independently from the rest of the feed and does not inject unrelated top streams.

### Categories

Categories use poster tiles rather than generic buttons. Selecting a category updates the category-stream row in place, preserves the home route, and sorts streams by viewer count descending.

### Settings row

Settings appears as a compact horizontal icon-tile row at the bottom, matching the reference video's interaction density. It includes login/session, appearance, playback preferences, update, about, and sign-out actions. Actions that need more detail open focused sub-screens.

## Shared Preview Player

A `PreviewCoordinator` owns one Media3 ExoPlayer and exposes preview state to cards. Cards submit a preview request containing stream identity and source URL when focus stabilizes for 350 ms.

Rules:

- A new request cancels the previous debounce and playback.
- Only the focused card may display the shared player surface.
- Playback volume is enabled for the active preview.
- Preview source resolution occurs lazily for the focused stream when the feed result lacks an HLS URL.
- Successfully resolved playback URLs are cached by stream slug for a short session lifetime.
- Resolution or playback failure leaves the thumbnail visible and does not move focus or block navigation.

Lifecycle stop events release active media, clear pending requests, and detach the player surface. Route changes call the same stop operation before composition leaves the screen.

## Full Player

Full-screen playback uses a separate player instance from previews. Entering full playback always stops the preview coordinator first.

Overlay stack:

1. Base video.
2. Bottom transport controls.
3. Right-side quality panel.

Pressing OK shows transport controls. Controls auto-hide after inactivity. Opening quality keeps controls visible and moves focus into the right-side panel. Back closes quality first, then transport controls, then exits playback.

Live controls include play/pause, catch-up-to-live, quality, and channel action. VOD controls include play/pause, seek, elapsed time, duration, progress, and quality.

The activity window uses `FLAG_KEEP_SCREEN_ON` only while full playback is active. Backgrounding, stopping, exiting, or changing route pauses/releases playback and clears the flag.

## Channel Screen

The channel screen uses an immersive profile layout:

- Banner-backed hero.
- Large avatar and channel identity.
- Live/offline state.
- Watch and favorite actions.
- Past broadcasts in horizontal rows.

When live, Watch opens full playback. Past broadcasts open VOD playback. Returning from either restores the channel page and prior focus location.

## Visual System

- Near-black full-screen canvas with high-contrast white text.
- Kick green reserved for focused actions, live metadata, and active indicators.
- Cards use a maximum 8 dp radius.
- Focus uses a restrained scale increase, bright outline, and color change without changing layout dimensions.
- Typography remains compact and readable at TV distance; headings are row-sized, not hero-sized.
- Existing Kick, Midnight, and Mono themes remain available, but spacing, dimensions, and focus behavior stay identical across themes.
- Existing Material icons are used for familiar commands.

## Component Boundaries

- `ui/navigation/TvNavigationShell.kt`: hidden rail, overlay state, focus restoration, Back ordering.
- `ui/home/HomeScreen.kt`: feed assembly and row ordering.
- `ui/home/HomeFocusState.kt`: stable row/item focus keys and restoration.
- `ui/home/HomeRows.kt`: followed, category, stream, and settings rows.
- `ui/components/StreamCard.kt`: compact/expanded stream presentation.
- `ui/components/ChannelAvatarCard.kt`: followed-channel presentation.
- `ui/preview/PreviewCoordinator.kt`: shared player, debounce, source resolution, lifecycle cleanup.
- `ui/preview/PreviewSurface.kt`: attaches the shared player to the focused card.
- `ui/player/PlayerScreen.kt`: full playback and overlay stack.
- `ui/player/PlayerControls.kt`: transport controls and quality panel.
- `ui/channel/ChannelScreen.kt`: profile hero and broadcast rows.
- `ui/settings/SettingsScreen.kt`: settings icon row and sub-screens.
- `ui/theme/Theme.kt`: existing theme tokens and presets.

Existing Kick clients, repositories, session provider, login server, update client, Room entities, and route models remain behind their current interfaces unless a narrow adapter is required.

## Data and Error Flow

Home sections load independently. A failure in one section displays a row-local retry/empty state and does not replace the entire feed. Existing content remains visible during refresh.

Feed data contains metadata and thumbnail URLs. Playback source resolution is deferred until preview focus or selection. This prevents startup from issuing one channel request per visible stream.

Preview failures are non-modal. Full-player failures show a clear error panel with Back available. Login and update failures remain in their relevant settings flows.

## Accessibility and TV Constraints

- Every interactive item has a visible focused state.
- No focusable invisible parent containers.
- Text never relies on color alone for live/selected state.
- Controls remain inside TV safe margins.
- Card dimensions remain stable while loading and when labels change.
- Remote Menu may open the hidden rail as an alternate path, but D-pad Left remains primary.

## Verification

Unit tests cover:

- Left from a row's first item opens the rail.
- Right from the rail restores the exact row/item.
- Up/Down restores each row's remembered item.
- Back closes quality, controls, rail, and route in the correct order.
- Preview begins only after 350 ms of stable focus.
- Focus changes cancel pending or active preview.
- Only one preview owns playback.
- Route and lifecycle events stop preview audio/video.
- Live and VOD controls expose correct actions.
- Quality selection updates track constraints.
- Category selection updates the in-place stream row.

Device or emulator verification uses scripted D-pad sequences for:

- Full home traversal from first row to settings and back.
- Hidden rail open/close from multiple rows.
- Rapid horizontal scrolling without accidental preview playback.
- Stable focused preview with audio.
- Direct transition from preview to full playback.
- Background/resume and Home-button lifecycle cleanup.
- Channel page, live playback, VOD playback, and focus restoration.

Release verification includes debug tests, release assembly, APK signature verification, Android TV launcher metadata, and installation over the prior signed version.

## Acceptance Criteria

- No navigation rail or empty gutter is visible while browsing content.
- D-pad Left from any leftmost home item opens the rail every time.
- Closing the rail restores the exact previous card.
- Home scrolls vertically and rows scroll horizontally without route changes.
- Stable focus starts preview with audio in no more than 350 ms plus media startup time.
- Preview audio/video stops immediately on focus loss and always stops when the app backgrounds or exits.
- Followed-live, category, and top-streamer cards share identical preview behavior.
- Selecting a live card opens full playback directly.
- Player quality selection is reachable and temporary overlays dismiss correctly.
- Channel pages show identity, live state, and past broadcasts in a TV-native layout.
- Login, search, themes, favorites, updates, and existing stored data remain functional.
