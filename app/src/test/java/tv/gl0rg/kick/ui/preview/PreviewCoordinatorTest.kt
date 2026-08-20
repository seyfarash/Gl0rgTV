package tv.gl0rg.kick.ui.preview

import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PreviewCoordinatorTest {
    @Test
    fun previewStartsOnlyAfterStableFocusFor350Milliseconds() = runTest {
        val engine = RecordingPreviewEngine()
        val coordinator = PreviewCoordinator(this, DirectResolver(), engine)

        coordinator.focus(PreviewRequest("alice", "https://cdn/alice.m3u8"))
        advanceTimeBy(349)
        runCurrent()
        assertTrue(engine.played.isEmpty())

        advanceTimeBy(1)
        runCurrent()

        assertEquals(listOf("https://cdn/alice.m3u8"), engine.played)
        assertEquals(PreviewState.Playing("alice"), coordinator.state.value)
    }

    @Test
    fun staleBlurCannotStopNewFocusedPreview() = runTest {
        val engine = RecordingPreviewEngine()
        val coordinator = PreviewCoordinator(this, DirectResolver(), engine)
        coordinator.focus(PreviewRequest("alice", "https://cdn/alice.m3u8"))
        advanceTimeBy(350)
        runCurrent()

        coordinator.focus(PreviewRequest("bob", "https://cdn/bob.m3u8"))
        coordinator.blur("alice")
        advanceTimeBy(350)
        runCurrent()

        assertEquals("https://cdn/bob.m3u8", engine.played.last())
        assertEquals(PreviewState.Playing("bob"), coordinator.state.value)
        assertEquals(2, engine.stopCount)
    }

    @Test
    fun clearCancelsPendingPreviewAndCloseReleasesEngine() = runTest {
        val engine = RecordingPreviewEngine()
        val coordinator = PreviewCoordinator(this, DirectResolver(), engine)
        coordinator.focus(PreviewRequest("alice", "https://cdn/alice.m3u8"))

        coordinator.clear()
        advanceTimeBy(350)
        runCurrent()

        assertTrue(engine.played.isEmpty())
        assertEquals(PreviewState.Idle, coordinator.state.value)
        coordinator.close()
        assertEquals(1, engine.releaseCount)
    }

    @Test
    fun asynchronousEngineFailureRestoresThumbnailState() = runTest {
        val engine = RecordingPreviewEngine()
        val coordinator = PreviewCoordinator(this, DirectResolver(), engine)
        coordinator.focus(PreviewRequest("alice", "https://cdn/alice.m3u8"))
        advanceTimeBy(350)
        runCurrent()

        engine.fail()

        assertEquals(PreviewState.Failed("alice"), coordinator.state.value)
        assertEquals(2, engine.stopCount)
    }

    private class DirectResolver : PreviewSourceResolver {
        override suspend fun resolve(request: PreviewRequest): String? = request.hlsUrl
    }

    private class RecordingPreviewEngine : PreviewEngine {
        val played = mutableListOf<String>()
        var stopCount = 0
        var releaseCount = 0
        private var onError: () -> Unit = {}

        override fun setErrorListener(listener: () -> Unit) {
            onError = listener
        }

        fun fail() = onError()

        override fun play(url: String) {
            played += url
        }

        override fun stop() {
            stopCount++
        }

        override fun release() {
            releaseCount++
        }
    }
}
