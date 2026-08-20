package tv.gl0rg.kick.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerOverlayStateTest {
    @Test
    fun backClosesQualityThenControlsThenExitsPlayer() {
        val state = PlayerOverlayState()
        state.showControls()
        state.showQuality()

        assertEquals(PlayerBackResult.CLOSE_QUALITY, state.onBack())
        assertFalse(state.qualityVisible)
        assertTrue(state.controlsVisible)
        assertEquals(PlayerBackResult.CLOSE_CONTROLS, state.onBack())
        assertFalse(state.controlsVisible)
        assertEquals(PlayerBackResult.EXIT_PLAYER, state.onBack())
    }

    @Test
    fun selectedQualityExposesExpectedMaximumVideoSize() {
        val state = PlayerOverlayState()
        state.showQuality()

        state.selectQuality(PlayerQuality.MEDIUM)

        assertEquals(PlayerQuality.MEDIUM, state.quality)
        assertEquals(1280, state.quality.maxWidth)
        assertEquals(720, state.quality.maxHeight)
        assertFalse(state.qualityVisible)
    }

    @Test
    fun qualityPanelPreventsControlAutoHide() {
        val state = PlayerOverlayState()
        state.showQuality()

        assertFalse(state.hideControlsAfterTimeout())
        assertTrue(state.controlsVisible)

        state.onBack()
        assertTrue(state.hideControlsAfterTimeout())
        assertFalse(state.controlsVisible)
    }

    @Test
    fun repeatedInteractionResetsAutoHideGeneration() {
        val state = PlayerOverlayState()

        state.showControls()
        val first = state.interactionGeneration
        state.showControls()

        assertTrue(state.interactionGeneration > first)
    }

    @Test
    fun visibleControlsLetDpadEventsReachFocusedButtons() {
        assertTrue(PlayerInputPolicy.consumeToRevealControls(false, androidx.compose.ui.input.key.Key.DirectionCenter))
        assertFalse(PlayerInputPolicy.consumeToRevealControls(true, androidx.compose.ui.input.key.Key.DirectionCenter))
        assertFalse(PlayerInputPolicy.consumeToRevealControls(true, androidx.compose.ui.input.key.Key.DirectionUp))
    }
}
