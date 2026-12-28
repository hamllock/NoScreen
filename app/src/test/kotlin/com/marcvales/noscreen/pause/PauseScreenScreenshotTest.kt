package com.marcvales.noscreen.pause

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.marcvales.noscreen.domain.PauseState
import com.marcvales.noscreen.ui.NoscreenTheme
import com.marcvales.noscreen.ui.ScreenSetup
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.time.Duration.Companion.seconds

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class PauseScreenScreenshotTest(
    private val setup: ScreenSetup,
) {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun waitingMatchesBaseline() = capture("pause_waiting", PauseState.Waiting(12.seconds))

    @Test
    fun readyMatchesBaseline() = capture("pause_ready", PauseState.ReadyToOpen)

    private fun capture(
        name: String,
        state: PauseState,
    ) {
        RuntimeEnvironment.setQualifiers(setup.qualifiers)
        RuntimeEnvironment.setFontScale(setup.fontScale)
        compose.setContent { NoscreenTheme { PauseScreen("Videos", state, onOpen = {}, onClose = {}) } }
        compose.onRoot().captureRoboImage("src/test/screenshots/${name}_${setup.name.lowercase()}.png")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun setups() = ScreenSetup.entries
    }
}
