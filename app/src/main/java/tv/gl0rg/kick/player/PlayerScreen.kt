package tv.gl0rg.kick.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.view.WindowManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import tv.gl0rg.kick.ui.Gl0rg

@Composable
fun PlayerScreen(
    route: PlaybackRoute,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    PlayerLifecycleEffect(context.findActivity(), LocalLifecycleOwner.current, onExit)

    Box(modifier.fillMaxSize().background(Color.Black)) {
        when (route) {
            is PlaybackRoute.Native -> NativePlayer(route.hlsUrl, route.isLive, onExit)
            is PlaybackRoute.WebViewFallback -> WebViewPlayer(route.url, onExit)
        }
    }
}

@Composable
internal fun PlayerLifecycleEffect(
    activity: Activity?,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onStop: () -> Unit
) {
    DisposableEffect(activity, lifecycleOwner, onStop) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                Lifecycle.Event.ON_STOP -> {
                    window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    onStop()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

@Composable
@OptIn(UnstableApi::class)
private fun NativePlayer(
    hlsUrl: String,
    isLive: Boolean,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val overlay = remember(hlsUrl) { PlayerOverlayState() }
    val trackSelector = remember(hlsUrl) { DefaultTrackSelector(context) }
    var playbackError by remember(hlsUrl) { mutableStateOf<String?>(null) }
    var isPlaying by remember(hlsUrl) { mutableStateOf(true) }
    var positionMillis by remember(hlsUrl) { mutableLongStateOf(0L) }
    var durationMillis by remember(hlsUrl) { mutableLongStateOf(0L) }
    val playerResult = remember(hlsUrl) {
        runCatching {
            val sourceFactory = HlsMediaSource.Factory(
                DefaultHttpDataSource.Factory()
                    .setUserAgent("Mozilla/5.0 (Android TV; Gl0rgTV)")
                    .setDefaultRequestProperties(
                        mapOf(
                            "Origin" to "https://kick.com",
                            "Referer" to "https://kick.com/"
                        )
                    )
            )
            ExoPlayer.Builder(context)
                .setTrackSelector(trackSelector)
                .build()
                .apply {
                    addListener(object : Player.Listener {
                        override fun onPlayerError(error: PlaybackException) {
                            playbackError = error.message ?: error.errorCodeName
                        }

                        override fun onIsPlayingChanged(playing: Boolean) {
                            isPlaying = playing
                        }
                    })
                    setMediaSource(sourceFactory.createMediaSource(MediaItem.fromUri(hlsUrl)))
                    prepare()
                    playWhenReady = true
                }
        }
    }
    val player = playerResult.getOrNull()
    if (player == null) {
        PlayerError(playerResult.exceptionOrNull()?.message ?: "Could not start player")
        return
    }
    playbackError?.let {
        PlayerError(it)
        return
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

    LaunchedEffect(player, isLive) {
        while (true) {
            positionMillis = player.currentPosition.coerceAtLeast(0L)
            durationMillis = player.duration.coerceAtLeast(0L)
            delay(500)
        }
    }

    LaunchedEffect(overlay.controlsVisible, overlay.qualityVisible, overlay.interactionGeneration) {
        if (overlay.controlsVisible && !overlay.qualityVisible) {
            delay(5_000)
            overlay.hideControlsAfterTimeout()
        }
    }

    BackHandler {
        when (overlay.onBack()) {
            PlayerBackResult.CLOSE_QUALITY,
            PlayerBackResult.CLOSE_CONTROLS -> Unit
            PlayerBackResult.EXIT_PLAYER -> {
                player.stop()
                onExit()
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (PlayerInputPolicy.consumeToRevealControls(overlay.controlsVisible, event.key)) {
                    overlay.showControls()
                    return@onPreviewKeyEvent true
                }
                when (event.key) {
                    Key.MediaPlayPause, Key.Spacebar -> {
                        if (player.isPlaying) player.pause() else player.play()
                        overlay.showControls()
                        true
                    }
                    Key.MediaFastForward -> {
                        if (isLive) player.seekToDefaultPosition()
                        else player.seekTo((player.currentPosition + 10_000).coerceAtMost(player.duration))
                        player.play()
                        true
                    }
                    Key.MediaRewind -> {
                        if (!isLive) {
                            player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0))
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { PlayerView(it).apply { useController = false } },
            update = { it.player = player },
            onRelease = { it.player = null }
        )
        if (overlay.controlsVisible) {
            BottomTransportControls(
                isLive = isLive,
                isPlaying = isPlaying,
                positionMillis = positionMillis,
                durationMillis = durationMillis,
                quality = overlay.quality,
                onPlayPause = {
                    if (player.isPlaying) player.pause() else player.play()
                    overlay.showControls()
                },
                onCatchUp = {
                    player.seekToDefaultPosition()
                    player.play()
                    overlay.showControls()
                },
                onSeekBack = {
                    player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0))
                    overlay.showControls()
                },
                onSeekForward = {
                    player.seekTo((player.currentPosition + 10_000).coerceAtMost(player.duration))
                    overlay.showControls()
                },
                onOpenQuality = { overlay.showQuality() },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        if (overlay.qualityVisible) {
            QualityPanel(
                selected = overlay.quality,
                onSelect = { quality ->
                    overlay.selectQuality(quality)
                    trackSelector.parameters = trackSelector.buildUponParameters()
                        .setMaxVideoSize(quality.maxWidth, quality.maxHeight)
                        .build()
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun PlayerError(message: String) {
    val colors = Gl0rg.colors
    Column(Modifier.fillMaxSize().padding(40.dp)) {
        Text("Playback failed", color = colors.accent, fontSize = 28.sp)
        Text(message, color = colors.text, fontSize = 16.sp, modifier = Modifier.padding(top = 14.dp))
        Text("Press Back to return.", color = colors.muted, fontSize = 14.sp, modifier = Modifier.padding(top = 16.dp))
    }
}

@Composable
private fun WebViewPlayer(url: String, onExit: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var webView by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                webView?.stopLoading()
                webView?.onPause()
                webView?.pauseTimers()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler {
        webView?.stopLoading()
        webView?.onPause()
        webView?.pauseTimers()
        onExit()
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                webView = this
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: android.webkit.WebResourceRequest
                    ): Boolean = !request.url.isKickHttpsHost()
                }
                loadUrl(url)
            }
        },
        update = { if (it.url != url) it.loadUrl(url) },
        onRelease = {
            it.stopLoading()
            it.onPause()
            it.pauseTimers()
            it.webViewClient = WebViewClient()
            it.destroy()
            webView = null
        }
    )
}

private fun Uri.isKickHttpsHost(): Boolean {
    val host = host?.lowercase() ?: return false
    return scheme == "https" && (host == "kick.com" || host.endsWith(".kick.com"))
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
