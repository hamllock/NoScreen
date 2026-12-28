package com.marcvales.noscreen.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.provider.AlarmClock
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.marcvales.noscreen.domain.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class AndroidDeviceAppsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val apps = AndroidDeviceApps(context, Dispatchers.Unconfined)

    @Test
    fun listsLaunchableAppsWithTheirNames() =
        runTest {
            install("app.video", Intent.ACTION_MAIN, Intent.CATEGORY_LAUNCHER, "Video")
            install("app.hidden", Intent.ACTION_MAIN, Intent.CATEGORY_DEFAULT, "Hidden")
            assertEquals(listOf(InstalledApp("app.video", "Video")), apps.launchable())
        }

    @Test
    fun protectsAppsThatOnlyInterrupt() =
        runTest {
            shadowOf(context.getSystemService(TelecomManager::class.java)).setSystemDialerPackage("app.dialer")
            install("app.clock", AlarmClock.ACTION_SHOW_ALARMS)
            install("app.emergency", "com.android.phone.EmergencyDialer.DIAL")
            install("app.permissions", "android.content.pm.action.REQUEST_PERMISSIONS")
            val expected = setOf("app.dialer", "app.clock", "app.emergency", "app.permissions", "com.android.systemui")
            val passing = apps.protectedApps().passing
            assertTrue("$passing", passing.containsAll(expected))
        }

    @Test
    fun protectsLaunchersSettingsAndItself() =
        runTest {
            install("app.launcher", Intent.ACTION_MAIN, Intent.CATEGORY_HOME)
            install("app.settings", Settings.ACTION_SETTINGS)
            val leaving = apps.protectedApps().leaving
            assertTrue("$leaving", leaving.containsAll(setOf("app.launcher", "app.settings", context.packageName)))
        }

    private fun install(
        packageName: String,
        action: String,
        category: String = Intent.CATEGORY_DEFAULT,
        label: String = packageName,
    ) {
        val component = ComponentName(packageName, "$packageName.Main")
        val packages = shadowOf(context.packageManager)
        packages.addOrUpdateActivity(
            ActivityInfo().apply {
                this.packageName = packageName
                name = component.className
                nonLocalizedLabel = label
            },
        )
        packages.addIntentFilterForActivity(
            component,
            IntentFilter(action).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addCategory(category)
            },
        )
    }
}
