package com.marcvales.noscreen.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class PauseTimerTest {
    private var elapsed = 1.hours
    private val timer = timerFor(PauseRule(waitSeconds = 15))

    @Test
    fun doesNotRunBeforeItIsWatched() {
        elapsed += 20.seconds
        assertWaiting(15.seconds)
    }

    @Test
    fun countsDownWhileWatched() {
        timer.onWatched()
        elapsed += 4.seconds
        assertWaiting(11.seconds)
    }

    @Test
    fun finishesExactlyWhenTheWaitHasPassed() {
        timer.onWatched()
        elapsed += 15.seconds - 1.milliseconds
        assertWaiting(1.milliseconds)
        elapsed += 1.milliseconds
        assertEquals(PauseState.ReadyToOpen, timer.state)
        elapsed += 1.milliseconds
        assertEquals(PauseState.ReadyToOpen, timer.state)
    }

    @Test
    fun lookingAwayResetsToTheFullWait() {
        timer.onWatched()
        elapsed += 14.seconds
        timer.onLookedAway()
        elapsed += 5.seconds
        assertWaiting(15.seconds)
        timer.onWatched()
        assertWaiting(15.seconds)
    }

    @Test
    fun lookingAwayAfterFinishingResetsToo() {
        timer.onWatched()
        elapsed += 15.seconds
        timer.onLookedAway()
        assertWaiting(15.seconds)
    }

    @Test
    fun repeatedWatchedSignalsDoNotRestartTheWait() {
        timer.onWatched()
        elapsed += 4.seconds
        timer.onWatched()
        assertWaiting(11.seconds)
    }

    @Test
    fun opensByItselfOnlyWhenTheRuleSaysSo() {
        val automatic = timerFor(PauseRule(waitSeconds = 1, opensAutomatically = true))
        automatic.onWatched()
        elapsed += 1.seconds
        assertEquals(PauseState.OpensByItself, automatic.state)
    }

    @Test
    fun acceptsTheLongestWait() {
        val longest = timerFor(PauseRule(waitSeconds = Long.MAX_VALUE))
        longest.onWatched()
        elapsed += 1.hours
        assertInstanceOf(PauseState.Waiting::class.java, longest.state)
    }

    private fun timerFor(rule: PauseRule) = PauseTimer(rule) { elapsed }

    private fun assertWaiting(remaining: Duration) = assertEquals(PauseState.Waiting(remaining), timer.state)
}
