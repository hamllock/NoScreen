package com.marcvales.noscreen.data

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager
import com.marcvales.noscreen.domain.DeviceApps
import com.marcvales.noscreen.domain.InstalledApp
import com.marcvales.noscreen.domain.ProtectedApps
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidDeviceApps(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : DeviceApps {
    private val packages = context.packageManager

    override suspend fun launchable(): List<InstalledApp> =
        withContext(dispatcher) {
            handlersOf(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER))
                .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(packages).toString()) }
        }

    override suspend fun protectedApps(): ProtectedApps =
        withContext(dispatcher) {
            ProtectedApps(
                passing = systemWindows + dialers() + alarmApps() + keyboards() + permissionDialogs(),
                leaving = launchers() + settings() + context.packageName,
            )
        }

    private fun dialers(): Set<String> {
        val telecom = context.getSystemService(TelecomManager::class.java)
        val emergency = packagesFor(Intent(ACTION_EMERGENCY_DIAL))
        val systemDialer =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) telecom?.systemDialerPackage else null
        return emergency + setOfNotNull(telecom?.defaultDialerPackage, systemDialer)
    }

    private fun alarmApps(): Set<String> {
        val nextAlarm = context.getSystemService(AlarmManager::class.java)?.nextAlarmClock
        return packagesFor(Intent(AlarmClock.ACTION_SHOW_ALARMS)) +
            setOfNotNull(nextAlarm?.showIntent?.creatorPackage)
    }

    private fun keyboards(): Set<String> =
        context
            .getSystemService(InputMethodManager::class.java)
            ?.enabledInputMethodList
            .orEmpty()
            .map { it.packageName }
            .toSet()

    private fun permissionDialogs() = packagesFor(Intent(ACTION_REQUEST_PERMISSIONS))

    private fun launchers() = packagesFor(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))

    private fun settings() = packagesFor(Intent(Settings.ACTION_SETTINGS))

    private fun packagesFor(intent: Intent) = handlersOf(intent).map { it.activityInfo.packageName }.toSet()

    private fun handlersOf(intent: Intent): List<ResolveInfo> =
        packages.queryIntentActivities(intent, PackageManager.MATCH_ALL)

    private companion object {
        const val ACTION_EMERGENCY_DIAL = "com.android.phone.EmergencyDialer.DIAL"
        const val ACTION_REQUEST_PERMISSIONS = "android.content.pm.action.REQUEST_PERMISSIONS"
        val systemWindows =
            setOf("android", "com.android.systemui", "com.android.phone", "com.android.server.telecom")
    }
}
