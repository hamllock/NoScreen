package com.marcvales.noscreen.pause

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.marcvales.noscreen.container
import com.marcvales.noscreen.domain.DEFAULT_WAIT_SECONDS
import com.marcvales.noscreen.domain.Decision
import com.marcvales.noscreen.domain.PauseRule
import com.marcvales.noscreen.domain.PauseState
import com.marcvales.noscreen.domain.PauseTimer
import com.marcvales.noscreen.domain.UnlockLength
import com.marcvales.noscreen.ui.NoscreenTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class PauseActivity : ComponentActivity() {
    private lateinit var pause: Decision.Pause
    private lateinit var timer: PauseTimer
    private var appName by mutableStateOf("")
    private var state by mutableStateOf<PauseState?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(this) { goHome() }
        begin(readPause(intent))
        setContent {
            NoscreenTheme {
                state?.let { PauseScreen(appName = appName, state = it, onOpen = ::open, onClose = ::goHome) }
            }
        }
        lifecycleScope.launch {
            container.phone.calls.collect {
                if (container.engine.isExcused(pause.packageName)) finishAndRemoveTask()
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    refresh()
                    delay(REFRESH_INTERVAL)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val next = readPause(intent)
        if (next == pause) return
        setIntent(intent)
        begin(next)
        if (hasWindowFocus()) timer.onWatched()
    }

    override fun onResume() {
        super.onResume()
        if (!hasWindowFocus()) return
        timer.onWatched()
        container.onPauseShown()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            timer.onWatched()
            container.onPauseShown()
        } else {
            timer.onLookedAway()
        }
        refresh()
    }

    override fun onStop() {
        super.onStop()
        timer.onLookedAway()
        if (getSystemService(PowerManager::class.java).isInteractive) finishAndRemoveTask()
    }

    private fun begin(next: Decision.Pause) {
        pause = next
        timer = PauseTimer(next.rule) { SystemClock.elapsedRealtime().milliseconds }
        appName = packageManager.appLabel(next.packageName)
        state = timer.state
    }

    private fun refresh() {
        state = timer.state
        if (state == PauseState.OpensByItself) open()
    }

    private fun open() {
        if (isFinishing || timer.state is PauseState.Waiting) return
        container.unlock(pause.packageName, pause.rule.unlockLength)
        finishAndRemoveTask()
    }

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    companion object {
        private const val PACKAGE_NAME = "packageName"
        private const val WAIT_SECONDS = "waitSeconds"
        private const val OPENS_AUTOMATICALLY = "opensAutomatically"
        private const val UNLOCK_MINUTES = "unlockMinutes"
        private val REFRESH_INTERVAL = 100.milliseconds

        fun intentFor(
            context: Context,
            pause: Decision.Pause,
        ): Intent =
            Intent(context, PauseActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .putExtra(PACKAGE_NAME, pause.packageName)
                .putExtra(WAIT_SECONDS, pause.rule.waitSeconds)
                .putExtra(OPENS_AUTOMATICALLY, pause.rule.opensAutomatically)
                .apply {
                    val length = pause.rule.unlockLength
                    if (length is UnlockLength.Minutes) putExtra(UNLOCK_MINUTES, length.count)
                }

        private fun readPause(intent: Intent): Decision.Pause {
            val packageName = intent.getStringExtra(PACKAGE_NAME).orEmpty()
            val minutes = intent.getLongExtra(UNLOCK_MINUTES, 0)
            return Decision.Pause(
                packageName = packageName,
                rule =
                    PauseRule(
                        packageNames = setOf(packageName),
                        waitSeconds = intent.getLongExtra(WAIT_SECONDS, DEFAULT_WAIT_SECONDS),
                        opensAutomatically = intent.getBooleanExtra(OPENS_AUTOMATICALLY, false),
                        unlockLength = if (minutes > 0) UnlockLength.Minutes(minutes) else UnlockLength.UntilLeaving,
                    ),
            )
        }
    }
}
