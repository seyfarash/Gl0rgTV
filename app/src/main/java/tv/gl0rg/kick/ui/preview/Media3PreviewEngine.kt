package tv.gl0rg.kick.ui.preview

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource

@OptIn(UnstableApi::class)
class Media3PreviewEngine(context: Context) : PreviewEngine {
    private var errorListener: () -> Unit = {}
    private val mediaSourceFactory = HlsMediaSource.Factory(
        DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Android TV; Gl0rgTV)")
            .setDefaultRequestProperties(
                mapOf(
                    "Origin" to "https://kick.com",
                    "Referer" to "https://kick.com/"
                )
            )
    )

    val player: ExoPlayer = ExoPlayer.Builder(context).build().apply {
        volume = 1f
        addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                errorListener()
            }
        })
    }

    override fun setErrorListener(listener: () -> Unit) {
        errorListener = listener
    }

    override fun play(url: String) {
        player.setMediaSource(
            mediaSourceFactory.createMediaSource(MediaItem.fromUri(url))
        )
        player.prepare()
        player.playWhenReady = true
    }

    override fun stop() {
        player.stop()
        player.clearMediaItems()
    }

    override fun release() {
        player.release()
    }
}
