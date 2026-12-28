package com.marcvales.noscreen.watch

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.pm.ActivityInfo
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.marcvales.noscreen.NoscreenApplication
import com.marcvales.noscreen.domain.PauseRule
import com.marcvales.noscreen.domain.ProtectedApps
import com.marcvales.noscreen.domain.UnlockLength
import com.marcvales.noscreen.pause.PauseActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowWindowManagerImpl
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class AppWatchServiceTest {
    private val app = ApplicationProvider.getApplicationContext<NoscreenApplication>()
    private val engine = app.container.engine
    private val service = Robolectric.buildService(AppWatchService::class.java).create().get()

    @Before
    fun selectVideo() {
        listOf(VIDEO, MAPS, DIALER).forEach(::install)
        engine.useRules(listOf(PauseRule(packageNames = setOf(VIDEO))))
        engine.useProtectedApps(ProtectedApps(passing = setOf(DIALER)))
    }

    @Test
    fun coversASelectedAppAtOnceAndOpensThePause() {
        open(VIDEO)
        assertEquals(1, covers())
        assertEquals(PauseActivity::class.java.name, nextActivity())
    }

    @Test
    fun leavesOtherAppsAlone() {
        open(MAPS)
        assertEquals(0, covers())
        assertNull(nextActivity())
    }

    @Test
    fun ignoresWindowsThatAreNotActivities() {
        open(VIDEO, "android.widget.FrameLayout")
        assertEquals(0, covers())
        assertNull(nextActivity())
    }

    @Test
    fun anIncomingCallRemovesTheCoverAtOnce() {
        open(VIDEO)
        open(DIALER)
        assertEquals(0, covers())
    }

    @Test
    fun theCoverNeverOutlivesTwoSeconds() {
        open(VIDEO)
        ShadowLooper.idleMainLooper(1_999, TimeUnit.MILLISECONDS)
        assertEquals(1, covers())
        ShadowLooper.idleMainLooper(1, TimeUnit.MILLISECONDS)
        assertEquals(0, covers())
    }

    @Test
    fun pausesWhenATimedUnlockEndsInFront() {
        open(VIDEO)
        nextActivity()
        engine.unlock(VIDEO, UnlockLength.Minutes(1))
        open(VIDEO)
        assertEquals(0, covers())
        assertNull(nextActivity())
        engine.restoreTimedUnlocks(emptyMap())
        engine.useRules(emptyList())
        engine.useRules(listOf(PauseRule(packageNames = setOf(VIDEO))))
        ShadowLooper.idleMainLooper(1, TimeUnit.MINUTES)
        assertEquals(PauseActivity::class.java.name, nextActivity())
    }

    @Test
    fun neverCoversTheLockScreen() {
        val keyguard = shadowOf(app.getSystemService(KeyguardManager::class.java))
        keyguard.setKeyguardLocked(true)
        repeat(3) { open(VIDEO) }
        assertEquals(0, covers())
        assertNull(nextActivity())
        keyguard.setKeyguardLocked(false)
    }

    @Test
    fun aFailureLeavesTheAppOpenAndSaysSo() {
        shadowOf(app).checkActivities(true)
        shadowOf(app.packageManager).removeActivity(ComponentName(app, PauseActivity::class.java))
        open(VIDEO)
        assertEquals(0, covers())
        assertEquals(1, shadowOf(app.getSystemService(NotificationManager::class.java)).size())
    }

    private fun open(
        packageName: String,
        className: String = "$packageName.Main",
    ) = service.onAccessibilityEvent(
        AccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
            this.packageName = packageName
            this.className = className
        },
    )

    private fun covers(): Int {
        val windows = service.getSystemService(WindowManager::class.java)
        return Shadow.extract<ShadowWindowManagerImpl>(windows).views.size
    }

    private fun nextActivity() = shadowOf(app).nextStartedActivity?.component?.className

    private fun install(packageName: String) {
        shadowOf(app.packageManager).addOrUpdateActivity(
            ActivityInfo().apply {
                this.packageName = packageName
                name = "$packageName.Main"
            },
        )
    }

    private companion object {
        const val VIDEO = "app.video"
        const val MAPS = "app.maps"
        const val DIALER = "app.dialer"
    }
}
