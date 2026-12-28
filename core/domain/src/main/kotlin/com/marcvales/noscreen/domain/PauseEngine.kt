package com.marcvales.noscreen.domain

import java.time.Clock
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

sealed interface Decision {
    data class Allow(
        val recheckAt: Instant? = null,
    ) : Decision

    data class Pause(
        val packageName: String,
        val rule: PauseRule,
    ) : Decision
}

class PauseEngine(
    private val clock: Clock,
    private val phone: PhoneState,
    private val onFailure: (Throwable) -> Unit = {},
) {
    private var rules = emptyList<PauseRule>()
    private var protectedApps = ProtectedApps()
    private val timedUnlocks = mutableMapOf<String, Instant>()
    private var frontApp: String? = null
    private var isFrontAppCovered = false
    private var openUntilLeft: String? = null

    fun useRules(newRules: List<PauseRule>) {
        rules = newRules
        timedUnlocks.keys.retainAll { ruleFor(it) != null }
    }

    fun useProtectedApps(apps: ProtectedApps) {
        protectedApps = apps
    }

    fun restoreTimedUnlocks(unlocks: Map<String, Instant>) {
        unlocks.forEach { (packageName, endsAt) -> timedUnlocks.putIfAbsent(packageName, endsAt) }
    }

    fun onAppInFront(packageName: String): Decision {
        isFrontAppCovered = packageName in protectedApps.passing
        if (!isFrontAppCovered) {
            if (packageName != openUntilLeft) openUntilLeft = null
            frontApp = packageName
        }
        return recheck()
    }

    fun onScreenOff() {
        openUntilLeft = null
    }

    fun unlock(
        packageName: String,
        length: UnlockLength,
    ): Instant? =
        when (length) {
            UnlockLength.UntilLeaving -> {
                openUntilLeft = packageName
                null
            }

            is UnlockLength.Minutes -> {
                endOf(length).also { timedUnlocks[packageName] = it }
            }
        }

    fun isExcused(packageName: String): Boolean = phone.isLocked || phone.mayShowCall(packageName)

    fun recheck(): Decision =
        runCatching(::decide).getOrElse { failure ->
            onFailure(failure)
            Decision.Allow()
        }

    private fun decide(): Decision {
        val packageName = frontApp.takeUnless { isFrontAppCovered || it in protectedApps.neverPaused }
        val rule = packageName?.let(::ruleFor)
        val unlockEnd = timedUnlocks[packageName]
        return when {
            packageName == null || rule == null || packageName == openUntilLeft -> Decision.Allow()
            unlockEnd != null && clock.instant() < unlockEnd -> Decision.Allow(recheckAt = unlockEnd)
            isExcused(packageName) -> Decision.Allow()
            else -> Decision.Pause(packageName, rule)
        }
    }

    private fun ruleFor(packageName: String) = rules.firstOrNull { packageName in it.packageNames }

    private fun endOf(length: UnlockLength.Minutes): Instant =
        Instant.ofEpochMilli((clock.millis().milliseconds + length.count.minutes).inWholeMilliseconds)
}
