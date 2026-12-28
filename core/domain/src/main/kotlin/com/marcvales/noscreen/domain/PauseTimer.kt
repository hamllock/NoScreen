package com.marcvales.noscreen.domain

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

sealed interface PauseState {
    data class Waiting(
        val remaining: Duration,
    ) : PauseState

    data object ReadyToOpen : PauseState

    data object OpensByItself : PauseState
}

class PauseTimer(
    rule: PauseRule,
    private val elapsedTime: () -> Duration,
) {
    private val wait = rule.waitSeconds.seconds
    private val finished = if (rule.opensAutomatically) PauseState.OpensByItself else PauseState.ReadyToOpen
    private var watchedSince: Duration? = null

    val state: PauseState
        get() {
            val watched = watchedSince?.let { elapsedTime() - it } ?: Duration.ZERO
            return if (watched < wait) PauseState.Waiting(wait - watched) else finished
        }

    fun onWatched() {
        watchedSince = watchedSince ?: elapsedTime()
    }

    fun onLookedAway() {
        watchedSince = null
    }
}
