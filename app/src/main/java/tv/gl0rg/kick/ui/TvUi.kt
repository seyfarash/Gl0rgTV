package tv.gl0rg.kick.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import tv.gl0rg.kick.kick.KickChannel
import tv.gl0rg.kick.kick.KickStream

// Theme-backed color tokens. These resolve from the active [Gl0rgColors] supplied
// by [Gl0rgTheme], so every reference re-skins automatically when the theme changes.
internal val KickGreen: Color @Composable @ReadOnlyComposable get() = LocalGl0rgColors.current.accent
internal val Gl0rgBackground: Color @Composable @ReadOnlyComposable get() = LocalGl0rgColors.current.background
internal val Gl0rgPanel: Color @Composable @ReadOnlyComposable get() = LocalGl0rgColors.current.surface
internal val Gl0rgPanelSoft: Color @Composable @ReadOnlyComposable get() = LocalGl0rgColors.current.surfaceAlt
internal val Gl0rgText: Color @Composable @ReadOnlyComposable get() = LocalGl0rgColors.current.text
internal val Gl0rgMuted: Color @Composable @ReadOnlyComposable get() = LocalGl0rgColors.current.muted
internal val Gl0rgSurfaceFocus: Color @Composable @ReadOnlyComposable get() = LocalGl0rgColors.current.surfaceFocus
internal val Gl0rgAccentText: Color @Composable @ReadOnlyComposable get() = LocalGl0rgColors.current.accentText
internal val Gl0rgSecondary: Color @Composable @ReadOnlyComposable get() = LocalGl0rgColors.current.secondary
internal val Gl0rgLive: Color @Composable @ReadOnlyComposable get() = LocalGl0rgColors.current.live
internal val Gl0rgOutline: Color @Composable @ReadOnlyComposable get() = LocalGl0rgColors.current.outline

// Glass surfaces used across the modern look.
private val Glass = Color(0x14FFFFFF)
private val GlassBright = Color(0x22FFFFFF)
private val Hairline = Color(0x1FFFFFFF)

// Kick's image CDN sits behind Cloudflare, which can reject non-browser
// user agents — every image request must present browser-like headers.
private const val IMAGE_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

@Composable
internal fun kickImage(url: String?, crossfadeMs: Int = 250): ImageRequest =
    ImageRequest.Builder(LocalContext.current)
        .data(url)
        .crossfade(crossfadeMs)
        .setHeader("User-Agent", IMAGE_UA)
        .setHeader("Referer", "https://kick.com/")
        .build()

/** Compact viewer count, e.g. 950, 12.3K, 1.2M. */
fun formatViewers(count: Int): String = when {
    count >= 1_000_000 -> "%.1fM".format(count / 1_000_000.0)
    count >= 1_000 -> "%.1fK".format(count / 1_000.0)
    else -> count.toString()
}

data class TvNavAction(
    val label: String,
    val selected: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Screen-wide ambient backdrop: cards publish their artwork here on focus and
 * [TvShell] paints it blurred behind the whole UI, crossfading as focus moves.
 */
class BackdropState {
    var url by mutableStateOf<String?>(null)
}

val LocalBackdrop = staticCompositionLocalOf<BackdropState?> { null }

@Composable
fun TvShell(
    navActions: List<TvNavAction>,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val contentFocus = remember { FocusRequester() }
    val backdrop = remember { BackdropState() }
    val background = Gl0rgBackground

    CompositionLocalProvider(LocalBackdrop provides backdrop) {
        Box(modifier = modifier.fillMaxSize().background(background)) {
            // Ambient artwork: blurred, dimmed, crossfaded. Falls back to a soft
            // radial glow so the app never feels flat even with no artwork.
            Crossfade(targetState = backdrop.url, label = "ambientBackdrop") { url ->
                if (url != null) {
                    AsyncImage(
                        model = kickImage(url, crossfadeMs = 500),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(70.dp)
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                background.copy(alpha = 0.62f),
                                background.copy(alpha = 0.87f),
                                background
                            )
                        )
                    )
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(background.copy(alpha = 0.9f), Color.Transparent, Color.Transparent)
                        )
                    )
            )

            Row(Modifier.fillMaxSize()) {
                NavRail(navActions = navActions, onSearch = onSearch)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 44.dp, top = 40.dp, end = 48.dp)
                        .focusRequester(contentFocus)
                        .focusGroup()
                ) {
                    content()
                }
            }
        }
    }
    // Send initial focus into the content, not the rail, so returning from a
    // stream or first launch lands on the page instead of the side menu.
    LaunchedEffect(Unit) {
        runCatching { contentFocus.requestFocus() }
    }
}

@Composable
private fun NavRail(
    navActions: List<TvNavAction>,
    onSearch: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val width by animateDpAsState(
        targetValue = if (expanded) 248.dp else 92.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "railWidth"
    )
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(width)
            .padding(start = 16.dp, top = 24.dp, bottom = 24.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Glass)
            .border(1.dp, Hairline, RoundedCornerShape(26.dp))
            .onFocusChanged { expanded = it.hasFocus }
            .focusGroup()
            .padding(horizontal = 12.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.padding(start = 6.dp)) {
            Gl0rgWordmark(compact = !expanded)
        }
        Spacer(Modifier.height(24.dp))
        if (onSearch != null) {
            RailItem("Search", Icons.Filled.Search, selected = false, expanded = expanded, onClick = onSearch)
        }
        navActions.forEach { action ->
            RailItem(action.label, iconForLabel(action.label), action.selected, expanded, action.onClick)
        }
        Spacer(Modifier.weight(1f))
        if (expanded) {
            Text(
                text = "Unofficial Kick viewer",
                color = Gl0rgMuted,
                fontSize = 12.sp,
                maxLines = 2,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

private fun iconForLabel(label: String): ImageVector = when {
    label.equals("Home", ignoreCase = true) -> Icons.Filled.Home
    label.startsWith("Followed", ignoreCase = true) ||
        label.startsWith("Favorite", ignoreCase = true) -> Icons.Filled.Favorite
    label.startsWith("Top", ignoreCase = true) -> Icons.Filled.Star
    label.startsWith("Categ", ignoreCase = true) -> Icons.Filled.List
    label.equals("Settings", ignoreCase = true) -> Icons.Filled.Settings
    label.equals("Back", ignoreCase = true) -> Icons.Filled.ArrowBack
    label.equals("Search", ignoreCase = true) -> Icons.Filled.Search
    label.equals("Login", ignoreCase = true) -> Icons.Filled.AccountCircle
    label.equals("Channel", ignoreCase = true) -> Icons.Filled.Person
    else -> Icons.Filled.PlayArrow
}

@Composable
private fun RailItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val active = focused || selected
    val background by animateColorAsState(
        when {
            focused -> KickGreen
            selected -> GlassBright
            else -> Color.Transparent
        },
        label = "railItemBackground"
    )
    val foreground by animateColorAsState(
        when {
            focused -> Gl0rgAccentText
            selected -> Gl0rgText
            else -> Gl0rgMuted
        },
        label = "railItemForeground"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = foreground,
            modifier = Modifier.size(26.dp)
        )
        if (expanded) {
            Spacer(Modifier.width(16.dp))
            Text(
                text = label,
                color = foreground,
                fontSize = 17.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun Gl0rgWordmark(modifier: Modifier = Modifier, compact: Boolean = false) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(KickGreen),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "G0",
                color = Gl0rgAccentText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black
            )
        }
        if (!compact) {
            Spacer(Modifier.width(12.dp))
            Row {
                Text("Gl0rg", color = Gl0rgText, fontSize = 22.sp, fontWeight = FontWeight.Black)
                Text("TV", color = KickGreen, fontSize = 22.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun TvButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true
) {
    var focused by remember { mutableStateOf(false) }
    val active = focused || selected
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.06f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tvButtonScale"
    )
    val background by animateColorAsState(
        when {
            !enabled -> Glass
            focused -> KickGreen
            selected -> GlassBright
            else -> Glass
        },
        label = "tvButtonBackground"
    )
    val accent = KickGreen
    Box(
        modifier = modifier
            .scale(scale)
            .height(52.dp)
            .then(
                if (focused) Modifier.shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = accent,
                    spotColor = accent
                ) else Modifier
            )
            .clip(RoundedCornerShape(26.dp))
            .background(background)
            .border(1.dp, if (active) Color.Transparent else Hairline, RoundedCornerShape(26.dp))
            .onFocusChanged { focused = it.isFocused }
            .focusable(enabled)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 26.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = when {
                !enabled -> Gl0rgMuted
                focused -> Gl0rgAccentText
                else -> Gl0rgText
            },
            fontSize = 16.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CategoryChip(
    label: String,
    onClick: () -> Unit,
    selected: Boolean = false,
    modifier: Modifier = Modifier
) {
    TvButton(label = label, onClick = onClick, selected = selected, modifier = modifier)
}

@Composable
fun ScreenTitle(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = title,
            color = Gl0rgText,
            fontSize = 38.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.5).sp
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = Gl0rgMuted,
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        color = Gl0rgText,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
        modifier = modifier
    )
}

@Composable
fun InfoTile(
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Glass)
            .border(1.dp, Hairline, RoundedCornerShape(18.dp))
            .padding(20.dp)
    ) {
        Text(
            text = title,
            color = Gl0rgText,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = body,
            color = Gl0rgMuted,
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 8.dp),
            maxLines = 6,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StatusText(text: String?, modifier: Modifier = Modifier) {
    if (text != null) {
        Text(
            text = text,
            color = KickGreen,
            fontSize = 15.sp,
            modifier = modifier
        )
    }
}

@Composable
fun LiveBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Gl0rgLive)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
        Spacer(Modifier.width(6.dp))
        Text("LIVE", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
fun CountPill(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0x99000000))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
private fun CardArt(
    imageUrl: String?,
    previewHlsUrl: String?,
    focused: Boolean,
    name: String,
    modifier: Modifier = Modifier
) {
    Box(modifier) {
        // Thumbnail (or branded placeholder) is the always-present base layer...
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = kickImage(imageUrl),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Gl0rgPanel, Gl0rgSurfaceFocus))),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name.take(1).uppercase(),
                    color = KickGreen,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        // ...with live video composited on top when focused.
        if (focused && !previewHlsUrl.isNullOrBlank()) {
            FocusedLivePreview(hlsUrl = previewHlsUrl, modifier = Modifier.fillMaxSize())
        }
        // Bottom scrim for legibility.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(56.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB3000000))))
        )
    }
}

@Composable
fun PreviewCard(
    title: String,
    subtitle: String,
    imageUrl: String?,
    previewHlsUrl: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    live: Boolean = false,
    viewers: String? = null
) {
    var focused by remember { mutableStateOf(false) }
    val backdrop = LocalBackdrop.current
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.07f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "previewCardScale"
    )
    val accent = KickGreen
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .width(236.dp)
            .scale(scale)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused && !imageUrl.isNullOrBlank()) backdrop?.url = imageUrl
            }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .then(
                    if (focused) Modifier.shadow(
                        elevation = 22.dp,
                        shape = shape,
                        ambientColor = accent,
                        spotColor = accent
                    ) else Modifier
                )
                .clip(shape)
                .border(
                    width = if (focused) 2.dp else 1.dp,
                    color = if (focused) accent else Hairline,
                    shape = shape
                )
        ) {
            CardArt(imageUrl, previewHlsUrl, focused, title, Modifier.fillMaxSize())
            if (live) {
                LiveBadge(modifier = Modifier.align(Alignment.TopStart).padding(10.dp))
            }
            if (!viewers.isNullOrBlank()) {
                CountPill(text = viewers, modifier = Modifier.align(Alignment.TopEnd).padding(10.dp))
            }
        }
        Column(Modifier.padding(horizontal = 4.dp, vertical = 10.dp)) {
            Text(
                text = title,
                color = Gl0rgText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = if (focused) accent else Gl0rgMuted,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Large hero-row tile: 16:9 art (live video on focus) with LIVE badge and viewer
 * count, plus avatar + name + title beneath.
 */
@Composable
fun BigPreviewCard(
    name: String,
    subtitle: String,
    viewers: String?,
    imageUrl: String?,
    avatarUrl: String?,
    previewHlsUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val backdrop = LocalBackdrop.current
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.04f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bigCardScale"
    )
    val accent = KickGreen
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .width(460.dp)
            .scale(scale)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused && !imageUrl.isNullOrBlank()) backdrop?.url = imageUrl
            }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .then(
                    if (focused) Modifier.shadow(
                        elevation = 28.dp,
                        shape = shape,
                        ambientColor = accent,
                        spotColor = accent
                    ) else Modifier
                )
                .clip(shape)
                .border(
                    width = if (focused) 2.dp else 1.dp,
                    color = if (focused) accent else Hairline,
                    shape = shape
                )
        ) {
            CardArt(imageUrl, previewHlsUrl, focused, name, Modifier.fillMaxSize())
            LiveBadge(modifier = Modifier.align(Alignment.TopStart).padding(14.dp))
            if (!viewers.isNullOrBlank()) {
                Text(
                    text = "$viewers viewers",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarCircle(url = avatarUrl, name = name, size = 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = name,
                    color = if (focused) accent else Gl0rgText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = Gl0rgMuted,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AvatarCircle(url: String?, name: String, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Gl0rgSurfaceFocus),
        contentAlignment = Alignment.Center
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = kickImage(url),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = name.take(1).uppercase(),
                color = KickGreen,
                fontSize = (size.value / 2.4f).sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

/** Circular channel tile used for the Followed Channels row. */
@Composable
fun AvatarCard(
    name: String,
    avatarUrl: String?,
    live: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val backdrop = LocalBackdrop.current
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.1f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "avatarCardScale"
    )
    val accent = KickGreen
    Column(
        modifier = modifier
            .width(136.dp)
            .scale(scale)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused && !avatarUrl.isNullOrBlank()) backdrop?.url = avatarUrl
            }
            .focusable()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                modifier = Modifier
                    .size(108.dp)
                    .then(
                        if (focused) Modifier.shadow(
                            elevation = 20.dp,
                            shape = CircleShape,
                            ambientColor = accent,
                            spotColor = accent
                        ) else Modifier
                    )
                    .clip(CircleShape)
                    .border(
                        width = if (focused) 3.dp else 1.dp,
                        color = if (focused) accent else Hairline,
                        shape = CircleShape
                    )
            ) {
                AvatarCircle(url = avatarUrl, name = name, size = 108.dp)
            }
            if (live) {
                Box(
                    Modifier
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Gl0rgBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Gl0rgLive)
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = name,
            color = if (focused) accent else Gl0rgText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ChannelRow(
    title: String,
    channels: List<KickChannel>,
    emptyText: String,
    onOpenChannel: (String) -> Unit,
    onOpenStream: (KickStream) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        SectionHeader(title = title)
        Spacer(Modifier.height(16.dp))
        if (channels.isEmpty()) {
            Text(text = emptyText, color = Gl0rgMuted, fontSize = 14.sp)
        } else {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                channels.take(12).forEach { channel ->
                    PreviewCard(
                        title = channel.safeDisplayName,
                        subtitle = channel.stream?.category ?: channel.slug,
                        imageUrl = channel.stream?.thumbnailUrl ?: channel.avatarUrl,
                        previewHlsUrl = channel.stream?.hlsUrl,
                        live = channel.stream != null,
                        viewers = channel.stream?.viewerCount?.let { formatViewers(it) },
                        onClick = {
                            val stream = channel.stream
                            if (stream != null) onOpenStream(stream) else onOpenChannel(channel.slug)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun StreamRow(
    title: String,
    streams: List<KickStream>,
    emptyText: String,
    onOpenChannel: (String) -> Unit,
    onOpenStream: (KickStream) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        SectionHeader(title = title)
        Spacer(Modifier.height(16.dp))
        if (streams.isEmpty()) {
            Text(text = emptyText, color = Gl0rgMuted, fontSize = 14.sp)
        } else {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                streams.take(12).forEach { stream ->
                    PreviewCard(
                        title = stream.slug,
                        subtitle = stream.category ?: "Live now",
                        imageUrl = stream.thumbnailUrl,
                        previewHlsUrl = stream.hlsUrl,
                        live = true,
                        viewers = stream.viewerCount?.let { formatViewers(it) },
                        onClick = {
                            if (!stream.hlsUrl.isNullOrBlank()) onOpenStream(stream) else onOpenChannel(stream.slug)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun S0undLikeCanvas(
    scrollState: androidx.compose.foundation.ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(end = 8.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(34.dp),
        content = content
    )
}

@Composable
private fun FocusedLivePreview(
    hlsUrl: String,
    modifier: Modifier = Modifier
) {
    // Debounce: only spin up an ExoPlayer once focus settles, so scrolling past
    // many cards doesn't create/destroy players in a burst (which exhausts video
    // decoders and leaves later previews black).
    var ready by remember(hlsUrl) { mutableStateOf(false) }
    LaunchedEffect(hlsUrl) {
        kotlinx.coroutines.delay(320)
        ready = true
    }
    // Transparent: the thumbnail painted underneath shows until video frames
    // arrive (and stays if the preview fails) — never a black box.
    Box(modifier) {
        if (ready) {
            LivePreviewSurface(hlsUrl = hlsUrl, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun LivePreviewSurface(
    hlsUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val player = remember(hlsUrl) {
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Android TV; Gl0rgTV)")
            .setDefaultRequestProperties(
                mapOf(
                    "Origin" to "https://kick.com",
                    "Referer" to "https://kick.com/"
                )
            )
        val mediaSource = HlsMediaSource.Factory(httpDataSourceFactory)
            .createMediaSource(MediaItem.fromUri(hlsUrl))
        ExoPlayer.Builder(context).build().apply {
            volume = 1f
            repeatMode = Player.REPEAT_MODE_OFF
            setMediaSource(mediaSource)
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    // PlayerView inflated with surface_type=texture_view: TextureView composites
    // in the view hierarchy (no SurfaceView black-box punch-through) while
    // PlayerView handles aspect ratio, with resize_mode=zoom center-cropping the
    // video to the card.
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            (android.view.LayoutInflater.from(ctx)
                .inflate(tv.gl0rg.kick.R.layout.live_preview_player, null) as androidx.media3.ui.PlayerView)
                .also { it.player = player }
        },
        update = { it.player = player },
        onRelease = { it.player = null }
    )
}
