package com.marcvales.noscreen.pause

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.marcvales.noscreen.domain.PauseState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class PauseScreenTest {
    @get:Rule
    val compose = createComposeRule()
    private val taps = mutableListOf<String>()

    @Test
    fun offersOnlyCloseWhileWaiting() {
        show(PauseState.Waiting(12.seconds))
        compose.onNodeWithText("0:12").assertIsDisplayed()
        compose.onNodeWithText("Open Videos").assertDoesNotExist()
        compose.onNodeWithText("Close").performClick()
        assertEquals(listOf("close"), taps)
    }

    @Test
    fun opensOnlyWhenTapped() {
        show(PauseState.ReadyToOpen)
        assertEquals(emptyList<String>(), taps)
        compose.onNodeWithText("Open Videos").performClick()
        assertEquals(listOf("open"), taps)
    }

    @Test
    fun countdownRoundsUpSoZeroNeverShowsWhileWaiting() {
        assertEquals("0:15", countdown(15.seconds))
        assertEquals("0:15", countdown(14.seconds + 1.milliseconds))
        assertEquals("0:01", countdown(1.milliseconds))
        assertEquals("1:00", countdown(1.minutes))
        assertEquals("2:03:04", countdown(2.hours + 3.minutes + 4.seconds))
    }

    private fun show(state: PauseState) =
        compose.setContent { PauseScreen("Videos", state, onOpen = { taps += "open" }, onClose = { taps += "close" }) }
}
