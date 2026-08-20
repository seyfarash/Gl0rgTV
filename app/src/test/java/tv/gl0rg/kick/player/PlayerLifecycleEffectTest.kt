package tv.gl0rg.kick.player

import android.app.Activity
import android.view.WindowManager
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlayerLifecycleEffectTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun stopClearsScreenOnAndExitsPlayerRoute() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val owner = RegistryOwner().apply { registry.currentState = Lifecycle.State.STARTED }
        var exits = 0
        compose.setContent {
            PlayerLifecycleEffect(activity, owner) { exits++ }
        }

        assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)
        compose.runOnIdle { owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP) }

        assertEquals(1, exits)
        assertFalse(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)
    }

    private class RegistryOwner : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle = registry
    }
}
