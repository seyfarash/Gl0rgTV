package tv.gl0rg.kick

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import kotlinx.coroutines.test.TestScope
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import tv.gl0rg.kick.ui.preview.PreviewCoordinator
import tv.gl0rg.kick.ui.preview.PreviewEngine
import tv.gl0rg.kick.ui.preview.PreviewRequest
import tv.gl0rg.kick.ui.preview.PreviewSourceResolver
import tv.gl0rg.kick.ui.preview.PreviewState

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Gl0rgTvAppTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun lifecycleStopClearsPreviewPlayback() {
        val engine = RecordingEngine()
        val coordinator = PreviewCoordinator(
            TestScope(),
            object : PreviewSourceResolver {
                override suspend fun resolve(request: PreviewRequest) = request.hlsUrl
            },
            engine
        )
        val owner = RegistryOwner()
        owner.registry.currentState = Lifecycle.State.STARTED
        compose.setContent {
            PreviewLifecycleEffect(coordinator = coordinator, lifecycleOwner = owner)
        }
        coordinator.focus(PreviewRequest("alice", "https://cdn/live.m3u8"))

        compose.runOnIdle { owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP) }

        assertEquals(PreviewState.Idle, coordinator.state.value)
        assertEquals(2, engine.stopCount)
    }

    private class RegistryOwner : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle = registry
    }

    private class RecordingEngine : PreviewEngine {
        var stopCount = 0
        override fun play(url: String) = Unit
        override fun stop() { stopCount++ }
        override fun release() = Unit
    }
}
