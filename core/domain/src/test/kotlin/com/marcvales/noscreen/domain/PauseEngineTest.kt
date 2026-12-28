package com.marcvales.noscreen.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class PauseEngineTest {
    private val clock = FakeClock()
    private val phone = FakePhone()
    private val rule = PauseRule(packageNames = setOf(SELECTED, OTHER_SELECTED))
    private val tenMinutes = UnlockLength.Minutes(10)
    private val engine =
        PauseEngine(clock, phone).apply {
            useRules(listOf(rule))
            useProtectedApps(
                ProtectedApps(passing = setOf(KEYBOARD, DIALER, SYSTEM_UI), leaving = setOf(LAUNCHER, SETTINGS)),
            )
        }
    private val allowed = Decision.Allow()
    private val paused = Decision.Pause(SELECTED, rule)

    @Test
    fun pausesSelectedApp() {
        assertEquals(paused, engine.onAppInFront(SELECTED))
    }

    @Test
    fun allowsAppThatIsNotSelected() {
        assertEquals(allowed, engine.onAppInFront(UNSELECTED))
    }

    @Test
    fun allowsEverythingBeforeAnyAppIsSeen() {
        assertEquals(allowed, engine.recheck())
    }

    @Test
    fun usesTheRuleThatHoldsTheApp() {
        val second = PauseRule(packageNames = setOf(UNSELECTED), waitSeconds = 60)
        engine.useRules(listOf(rule, second))
        assertEquals(Decision.Pause(UNSELECTED, second), engine.onAppInFront(UNSELECTED))
    }

    @ParameterizedTest
    @ValueSource(strings = [KEYBOARD, DIALER, SYSTEM_UI, LAUNCHER, SETTINGS])
    fun neverPausesProtectedAppsEvenWhenSelected(packageName: String) {
        engine.useRules(listOf(PauseRule(packageNames = setOf(packageName))))
        assertEquals(allowed, engine.onAppInFront(packageName))
    }

    @Test
    fun repeatedEventsForTheAppInFrontKeepItsUnlock() {
        engine.onAppInFront(SELECTED)
        engine.unlock(SELECTED, UnlockLength.UntilLeaving)
        assertEquals(allowed, engine.onAppInFront(SELECTED))
        assertEquals(allowed, engine.onAppInFront(SELECTED))
    }

    @ParameterizedTest
    @ValueSource(strings = [LAUNCHER, SETTINGS, UNSELECTED, OTHER_SELECTED])
    fun leavingForAnotherAppEndsTheUnlock(packageName: String) {
        engine.onAppInFront(SELECTED)
        engine.unlock(SELECTED, UnlockLength.UntilLeaving)
        engine.onAppInFront(packageName)
        assertEquals(paused, engine.onAppInFront(SELECTED))
    }

    @ParameterizedTest
    @ValueSource(strings = [KEYBOARD, DIALER, SYSTEM_UI])
    fun interruptionsKeepTheUnlock(packageName: String) {
        engine.onAppInFront(SELECTED)
        engine.unlock(SELECTED, UnlockLength.UntilLeaving)
        engine.onAppInFront(packageName)
        assertEquals(allowed, engine.onAppInFront(SELECTED))
    }

    @Test
    fun screenOffEndsTheUnlock() {
        engine.onAppInFront(SELECTED)
        engine.unlock(SELECTED, UnlockLength.UntilLeaving)
        engine.onScreenOff()
        assertEquals(paused, engine.recheck())
    }

    @Test
    fun unlockCoversOnlyTheAppItWasEarnedFor() {
        engine.unlock(SELECTED, tenMinutes)
        assertEquals(Decision.Pause(OTHER_SELECTED, rule), engine.onAppInFront(OTHER_SELECTED))
    }

    @Test
    fun timedUnlockSurvivesLeavingAndScreenOff() {
        val end = engine.unlock(SELECTED, tenMinutes)
        engine.onAppInFront(SELECTED)
        engine.onAppInFront(LAUNCHER)
        engine.onScreenOff()
        assertEquals(Decision.Allow(recheckAt = end), engine.onAppInFront(SELECTED))
    }

    @Test
    fun timedUnlockEndsExactlyAtItsLimit() {
        engine.onAppInFront(SELECTED)
        val end = engine.unlock(SELECTED, tenMinutes)
        assertEquals(clock.now + Duration.ofMinutes(10), end)
        clock.advance(Duration.ofMinutes(10).minusMillis(1))
        assertEquals(Decision.Allow(recheckAt = end), engine.recheck())
        clock.advance(Duration.ofMillis(1))
        assertEquals(paused, engine.recheck())
        clock.advance(Duration.ofMillis(1))
        assertEquals(paused, engine.recheck())
    }

    @Test
    fun timedUnlockEndingUnderAnInterruptionWaitsForTheAppToReturn() {
        engine.onAppInFront(SELECTED)
        engine.unlock(SELECTED, tenMinutes)
        engine.onAppInFront(DIALER)
        clock.advance(Duration.ofMinutes(11))
        assertEquals(allowed, engine.recheck())
        assertEquals(paused, engine.onAppInFront(SELECTED))
    }

    @Test
    fun unlockUntilLeavingHasNoEndTime() {
        assertNull(engine.unlock(SELECTED, UnlockLength.UntilLeaving))
    }

    @Test
    fun acceptsTheLongestTimedUnlock() {
        engine.unlock(SELECTED, UnlockLength.Minutes(Long.MAX_VALUE))
        assertEquals(
            Decision.Allow(recheckAt = Instant.ofEpochMilli(Long.MAX_VALUE)),
            engine.onAppInFront(SELECTED),
        )
    }

    @Test
    fun restoredTimedUnlockKeepsItsEndTime() {
        val end = clock.now + Duration.ofMinutes(3)
        engine.restoreTimedUnlocks(mapOf(SELECTED to end))
        assertEquals(Decision.Allow(recheckAt = end), engine.onAppInFront(SELECTED))
    }

    @Test
    fun restoringDoesNotReplaceANewerUnlock() {
        val end = engine.unlock(SELECTED, tenMinutes)
        engine.restoreTimedUnlocks(mapOf(SELECTED to clock.now))
        assertEquals(Decision.Allow(recheckAt = end), engine.onAppInFront(SELECTED))
    }

    @Test
    fun deselectingAnAppDropsItsTimedUnlock() {
        engine.unlock(SELECTED, tenMinutes)
        engine.useRules(listOf(PauseRule(packageNames = setOf(OTHER_SELECTED))))
        engine.useRules(listOf(rule))
        assertEquals(paused, engine.onAppInFront(SELECTED))
    }

    @Test
    fun changingTheRuleKeepsATimedUnlock() {
        val end = engine.unlock(SELECTED, tenMinutes)
        engine.useRules(listOf(rule.copy(waitSeconds = 99)))
        assertEquals(Decision.Allow(recheckAt = end), engine.onAppInFront(SELECTED))
    }

    @Test
    fun pausesAnAppOpenedOverTheLockScreenOnlyOnceUnlocked() {
        phone.isLocked = true
        assertEquals(allowed, engine.onAppInFront(SELECTED))
        phone.isLocked = false
        assertEquals(paused, engine.recheck())
    }

    @Test
    fun pausesACallingAppOnlyOnceTheCallIsOver() {
        phone.callApp = SELECTED
        assertEquals(allowed, engine.onAppInFront(SELECTED))
        phone.callApp = null
        assertEquals(paused, engine.recheck())
    }

    @Test
    fun pausesOtherAppsDuringACall() {
        phone.callApp = SELECTED
        assertEquals(Decision.Pause(OTHER_SELECTED, rule), engine.onAppInFront(OTHER_SELECTED))
    }

    @Test
    fun allowsTheAppAndReportsWhenDecidingFails() {
        val failures = mutableListOf<Throwable>()
        val failing = PauseEngine(BrokenClock, phone, failures::add)
        failing.useRules(listOf(rule))
        failing.restoreTimedUnlocks(mapOf(SELECTED to clock.now))
        assertEquals(allowed, failing.onAppInFront(SELECTED))
        assertEquals(listOf("broken"), failures.map { it.message })
    }

    private object BrokenClock : Clock() {
        override fun instant(): Instant = error("broken")

        override fun getZone(): ZoneId = error("broken")

        override fun withZone(zone: ZoneId): Clock = this
    }

    private companion object {
        const val SELECTED = "app.selected"
        const val OTHER_SELECTED = "app.selected.other"
        const val UNSELECTED = "app.unselected"
        const val KEYBOARD = "system.keyboard"
        const val DIALER = "system.dialer"
        const val SYSTEM_UI = "system.ui"
        const val LAUNCHER = "system.launcher"
        const val SETTINGS = "system.settings"
    }
}
