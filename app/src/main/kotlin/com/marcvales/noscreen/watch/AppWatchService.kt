package com.marcvales.noscreen.watch

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import com.marcvales.noscreen.container
import com.marcvales.noscreen.domain.Decision
import com.marcvales.noscreen.pause.PauseActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class AppWatchService : AccessibilityService() {
    private val engine by lazy { container.engine }
    private val activities by lazy { ActivityLookup(packageManager) }
    private val cover by lazy { PauseCover(this) }
    private val handler = Handler(Looper.getMainLooper())
    private val recheck = Runnable { follow(engine.recheck()) }
    private var scope: CoroutineScope? = null
    private var lastDecision: Decision = Decision.Allow()

    private val screenEvents =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) = when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> engine.onScreenOff()
                else -> onScreenInUse()
            }
        }

    override fun onServiceConnected() {
        stopWatching()
        container.problems.clear(Problem.WATCH_OFF)
        container.onPauseShown = cover::hide
        registerReceiver(
            screenEvents,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            },
        )
        scope =
            CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + container.reportFailures).apply {
                launch {
                    engine.useProtectedApps(container.deviceApps.protectedApps())
                    engine.restoreTimedUnlocks(container.timedUnlocks.load())
                    container.pauseRules.rule.collect {
                        engine.useRules(listOf(it))
                        recheck.run()
                    }
                }
                launch {
                    container.phone.calls.collectLatest { isInCall ->
                        if (!isInCall) delay(CALL_HANDOVER)
                        onCallChange()
                    }
                }
            }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val packageName = event.packageName?.toString() ?: return
        val className = event.className?.toString() ?: return
        val isOpenedApp = className != PauseActivity::class.java.name && activities.exists(packageName, className)
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && isOpenedApp) {
            follow(engine.onAppInFront(packageName))
        }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        stopWatching()
        container.problems.show(Problem.WATCH_OFF)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        stopWatching()
        super.onDestroy()
    }

    private fun onScreenInUse() {
        recheck.run()
        scope?.launch { engine.useProtectedApps(container.deviceApps.protectedApps()) }
    }

    private fun onCallChange() {
        val decision = engine.recheck()
        if (decision is Decision.Allow || lastDecision is Decision.Allow) follow(decision)
    }

    private fun follow(decision: Decision) {
        lastDecision = decision
        handler.removeCallbacks(recheck)
        runCatching {
            when (decision) {
                is Decision.Pause -> pause(decision)
                is Decision.Allow -> allow(decision)
            }
        }.onFailure {
            cover.hide()
            container.problems.show(Problem.DECISION_FAILED)
        }
    }

    private fun pause(decision: Decision.Pause) {
        cover.show(decision.packageName)
        startActivity(PauseActivity.intentFor(this, decision))
    }

    private fun allow(decision: Decision.Allow) {
        cover.hide()
        decision.recheckAt?.let { endsAt ->
            val remaining = endsAt.toEpochMilli().milliseconds - container.clock.millis().milliseconds
            handler.postDelayed(recheck, remaining.coerceIn(1.milliseconds, 1.hours).inWholeMilliseconds)
        }
    }

    private fun stopWatching() {
        cover.hide()
        handler.removeCallbacks(recheck)
        scope?.let {
            it.cancel()
            unregisterReceiver(screenEvents)
        }
        scope = null
    }

    private companion object {
        val CALL_HANDOVER = 2.seconds
    }
}
