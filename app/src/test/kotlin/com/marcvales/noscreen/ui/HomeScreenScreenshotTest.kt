package com.marcvales.noscreen.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.marcvales.noscreen.domain.InstalledApp
import com.marcvales.noscreen.watch.WatchStatus
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class HomeScreenScreenshotTest(
    private val setup: ScreenSetup,
) {
    @get:Rule
    val compose = createComposeRule()

    private val state =
        HomeState(
            waitText = "15",
            opensAutomatically = false,
            isUnlockTimed = true,
            minutesText = "10",
            query = "",
            apps =
                listOf("Calendar" to false, "Photos" to true, "Videos" to true)
                    .map { (label, isSelected) -> AppChoice(InstalledApp(label, label), isSelected) },
        )

    @Test
    fun readyMatchesBaseline() = capture("home", state, WatchStatus())

    @Test
    fun setupNeededMatchesBaseline() =
        capture("home_setup", state.copy(waitText = "0"), WatchStatus(isWatching = false, canNotify = false))

    private fun capture(
        name: String,
        state: HomeState,
        status: WatchStatus,
    ) {
        RuntimeEnvironment.setQualifiers(setup.qualifiers)
        RuntimeEnvironment.setFontScale(setup.fontScale)
        compose.setContent { NoscreenTheme { HomeScreen(state, status, HomeActions(), loadIcon = { null }) } }
        compose.onRoot().captureRoboImage("src/test/screenshots/${name}_${setup.name.lowercase()}.png")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun setups() = ScreenSetup.entries - ScreenSetup.LANDSCAPE
    }
}
