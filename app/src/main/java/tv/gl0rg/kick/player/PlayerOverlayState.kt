package tv.gl0rg.kick.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key

enum class PlayerQuality(
    val label: String,
    val maxWidth: Int,
    val maxHeight: Int
) {
    AUTO("Auto", Int.MAX_VALUE, Int.MAX_VALUE),
    HIGH("1080p", 1920, 1080),
    MEDIUM("720p", 1280, 720),
    LOW("480p", 854, 480)
}

enum class PlayerBackResult {
    CLOSE_QUALITY,
    CLOSE_CONTROLS,
    EXIT_PLAYER
}

class PlayerOverlayState {
    var interactionGeneration by mutableLongStateOf(0L)
        private set

    var controlsVisible by mutableStateOf(false)
        private set

    var qualityVisible by mutableStateOf(false)
        private set

    var quality by mutableStateOf(PlayerQuality.AUTO)
        private set

    fun showControls() {
        controlsVisible = true
        interactionGeneration++
    }

    fun showQuality() {
        controlsVisible = true
        qualityVisible = true
    }

    fun selectQuality(value: PlayerQuality) {
        quality = value
        qualityVisible = false
        interactionGeneration++
    }

    fun hideControlsAfterTimeout(): Boolean {
        if (qualityVisible) return false
        controlsVisible = false
        return true
    }

    fun onBack(): PlayerBackResult = when {
        qualityVisible -> {
            qualityVisible = false
            PlayerBackResult.CLOSE_QUALITY
        }
        controlsVisible -> {
            controlsVisible = false
            PlayerBackResult.CLOSE_CONTROLS
        }
        else -> PlayerBackResult.EXIT_PLAYER
    }
}

object PlayerInputPolicy {
    fun consumeToRevealControls(controlsVisible: Boolean, key: Key): Boolean =
        key == Key.Menu || (!controlsVisible && key in revealKeys)

    private val revealKeys = setOf(
        Key.DirectionCenter,
        Key.Enter,
        Key.DirectionUp,
        Key.DirectionDown
    )
}
