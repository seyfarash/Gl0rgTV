package tv.gl0rg.kick.ui.preview

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Media3PreviewEngineTest {
    @Test
    fun playUsesAudibleSinglePlayerAndStopClearsMedia() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = Media3PreviewEngine(context)

        engine.play("https://cdn.example/live.m3u8")

        assertEquals(1f, engine.player.volume)
        assertEquals(
            "https://cdn.example/live.m3u8",
            engine.player.currentMediaItem?.localConfiguration?.uri.toString()
        )

        engine.stop()
        assertEquals(0, engine.player.mediaItemCount)
        engine.release()
    }
}
