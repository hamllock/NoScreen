package com.marcvales.noscreen

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Application
import android.app.UiAutomation
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.inspector.WindowInspector
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import com.marcvales.noscreen.domain.UnlockLength
import com.marcvales.noscreen.watch.readWatchStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class PauseFlowTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext.applicationContext as Application
    private val rules = app.container.pauseRules
    private lateinit var device: UiDevice

    @Before
    fun startWatching() {
        Configurator.getInstance().uiAutomationFlags = UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES
        device = UiDevice.getInstance(instrumentation)
        device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
        device.executeShellCommand("settings delete secure enabled_accessibility_services")
        waitUntil { !app.readWatchStatus().isWatching }
        device.executeShellCommand("settings put secure enabled_accessibility_services $SERVICE")
        waitUntil { app.readWatchStatus().isWatching }
        device.executeShellCommand("pm grant $TARGET android.permission.POST_NOTIFICATIONS")
        device.executeShellCommand("am force-stop $TARGET")
        device.pressHome()
        useRule(waitSeconds = 2, length = UnlockLength.UntilLeaving)
    }

    @After
    fun stopWatching() {
        runBlocking { rules.deselect(TARGET) }
        device.pressHome()
        device.executeShellCommand("settings delete secure enabled_accessibility_services")
    }

    @Test
    fun opensOnlyAfterTheWaitAndPausesAgainAfterLeaving() {
        openTarget()
        assertTrue(isPauseShown())
        assertFalse(device.hasObject(OPEN))
        device.wait(Until.findObject(OPEN), TIMEOUT).click()
        assertTrue(isTargetShown())
        device.pressHome()
        openTarget()
        assertTrue(isPauseShown())
    }

    @Test
    fun backGoesToTheLauncher() {
        openTarget()
        assertTrue(isPauseShown())
        SystemClock.sleep(COLD_START)
        assertTrue(isPauseShown())
        device.pressBack()
        assertTrue(device.wait(Until.hasObject(By.pkg(device.launcherPackageName).depth(0)), TIMEOUT))
        assertTrue(device.wait(Until.gone(By.pkg(TARGET).depth(0)), TIMEOUT))
    }

    @Test
    fun timedUnlockSurvivesLeaving() {
        useRule(waitSeconds = 1, length = UnlockLength.Minutes(1))
        openTarget()
        device.wait(Until.findObject(OPEN), TIMEOUT).click()
        assertTrue(isTargetShown())
        device.pressHome()
        openTarget()
        assertTrue(isTargetShown())
        SystemClock.sleep(SETTLE)
        assertFalse(device.hasObject(CLOSE))
    }

    @Test
    fun screenOffEndsTheUnlock() {
        openTarget()
        device.wait(Until.findObject(OPEN), TIMEOUT).click()
        assertTrue(isTargetShown())
        device.sleep()
        SystemClock.sleep(SETTLE)
        device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
        assertTrue(isPauseShown())
    }

    @Test
    fun notificationShadeResetsTheTimerButKeepsAnUnlock() {
        useRule(waitSeconds = 12, length = UnlockLength.UntilLeaving)
        openTarget()
        assertTrue(isPauseShown())
        SystemClock.sleep(PART_OF_THE_WAIT)
        device.openNotification()
        SystemClock.sleep(SETTLE)
        device.pressBack()
        assertTrue(device.wait(Until.hasObject(By.text(Pattern.compile("0:1[12]"))), TIMEOUT))
        device.wait(Until.findObject(OPEN), 2 * TIMEOUT).click()
        assertTrue(isTargetShown())
        device.openNotification()
        SystemClock.sleep(SETTLE)
        device.pressBack()
        assertTrue(isTargetShown())
        SystemClock.sleep(SETTLE)
        assertFalse(device.hasObject(CLOSE))
    }

    @Test
    fun pauseAppearsWithinThreeHundredMilliseconds() {
        val opened = LinkedBlockingQueue<Long>()
        val automation = instrumentation.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
        automation.serviceInfo =
            automation.serviceInfo.apply {
                flags = flags and AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS.inv()
            }
        automation.setOnAccessibilityEventListener { event ->
            val isOpening = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            if (isOpening && event.packageName == TARGET) opened.offer(event.eventTime)
        }
        val delays =
            List(RUNS) {
                goHome()
                SystemClock.sleep(BETWEEN_RUNS)
                opened.clear()
                app.startActivity(checkNotNull(app.packageManager.getLaunchIntentForPackage(TARGET)))
                val shownAt = pauseDrawnAt()
                shownAt - checkNotNull(opened.poll(TIMEOUT, TimeUnit.MILLISECONDS)) { "app was not seen" }
            }
        automation.setOnAccessibilityEventListener(null)
        val median = delays.sorted()[RUNS / 2]
        assertTrue("median was $median ms of $delays", median <= 300)
    }

    private fun goHome() =
        app.startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )

    private fun pauseDrawnAt(): Long {
        val drawn = LinkedBlockingQueue<Long>()
        waitUntil {
            val cover = WindowInspector.getGlobalWindowViews().firstOrNull { it is TextView }
            cover?.viewTreeObserver?.registerFrameCommitCallback { drawn.offer(SystemClock.uptimeMillis()) }
            cover?.postInvalidate()
            cover != null
        }
        return checkNotNull(drawn.poll(TIMEOUT, TimeUnit.MILLISECONDS)) { "pause was not drawn" }
    }

    private fun useRule(
        waitSeconds: Long,
        length: UnlockLength,
    ) = runBlocking {
        rules.deselect(TARGET)
        rules.rule.first { TARGET !in it.packageNames }
        SystemClock.sleep(SETTLE)
        rules.setWaitSeconds(waitSeconds)
        rules.setOpensAutomatically(false)
        rules.setUnlockLength(length)
        rules.select(TARGET)
        SystemClock.sleep(SETTLE)
    }

    private fun openTarget() {
        device.executeShellCommand("monkey -p $TARGET -c android.intent.category.LAUNCHER 1")
    }

    private fun isPauseShown() = device.wait(Until.hasObject(CLOSE), TIMEOUT)

    private fun isTargetShown() = device.wait(Until.hasObject(By.pkg(TARGET).depth(0)), TIMEOUT)

    private fun waitUntil(condition: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT
        while (!condition()) {
            check(SystemClock.uptimeMillis() < deadline) { "timed out" }
            SystemClock.sleep(5)
        }
    }

    private companion object {
        const val TARGET = "com.google.android.youtube"
        const val SERVICE = "com.marcvales.noscreen/com.marcvales.noscreen.watch.AppWatchService"
        const val TIMEOUT = 8_000L
        const val SETTLE = 700L
        const val COLD_START = 3_000L
        const val PART_OF_THE_WAIT = 4_000L
        const val BETWEEN_RUNS = 2_000L
        const val RUNS = 11
        val OPEN = By.text("Open YouTube")
        val CLOSE = By.pkg("com.marcvales.noscreen").text("Close")
    }
}
