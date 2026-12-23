package com.marcvales.noscreen

import android.content.Context
import com.marcvales.noscreen.data.AndroidDeviceApps
import com.marcvales.noscreen.data.AndroidPhoneState
import com.marcvales.noscreen.data.NetworkTimeClock
import com.marcvales.noscreen.data.openStores
import com.marcvales.noscreen.domain.DeviceApps
import com.marcvales.noscreen.domain.PauseEngine
import com.marcvales.noscreen.domain.PhoneState
import com.marcvales.noscreen.domain.UnlockLength
import com.marcvales.noscreen.watch.Problem
import com.marcvales.noscreen.watch.ProblemNotifier
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Clock

class AppContainer(
    context: Context,
) {
    private val stores = openStores(context)

    val problems = ProblemNotifier(context)
    val reportFailures = CoroutineExceptionHandler { _, _ -> problems.show(Problem.DECISION_FAILED) }
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + reportFailures)
    val clock: Clock = NetworkTimeClock()
    val pauseRules = stores.pauseRules
    val timedUnlocks = stores.timedUnlocks
    val deviceApps: DeviceApps = AndroidDeviceApps(context)
    val phone: PhoneState = AndroidPhoneState(context)
    val engine = PauseEngine(clock, phone) { problems.show(Problem.DECISION_FAILED) }

    var onPauseShown: () -> Unit = {}

    fun unlock(
        packageName: String,
        length: UnlockLength,
    ) {
        val endsAt = engine.unlock(packageName, length) ?: return
        scope.launch { timedUnlocks.save(packageName, endsAt) }
    }
}
