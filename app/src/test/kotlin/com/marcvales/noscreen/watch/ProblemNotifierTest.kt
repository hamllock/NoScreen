package com.marcvales.noscreen.watch

import android.app.Application
import android.app.NotificationManager
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.marcvales.noscreen.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ProblemNotifierTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val problems = ProblemNotifier(app)

    @Test
    fun opensTheFixOnlyWhenTapped() {
        problems.show(Problem.WATCH_OFF)
        assertNull(shadowOf(app).nextStartedActivity)
        val shown = notifications.allNotifications.single()
        assertEquals("noscreen cannot pause apps", shadowOf(shown).contentTitle)
        shown.contentIntent.send()
        assertEquals(Settings.ACTION_ACCESSIBILITY_SETTINGS, shadowOf(app).nextStartedActivity.action)
    }

    @Test
    fun failedDecisionLeadsToNoscreen() {
        problems.show(Problem.DECISION_FAILED)
        notifications.allNotifications
            .single()
            .contentIntent
            .send()
        assertEquals(MainActivity::class.java.name, shadowOf(app).nextStartedActivity.component?.className)
    }

    @Test
    fun turningTheServiceOffSaysSoWithoutOpeningAnything() {
        Robolectric
            .buildService(AppWatchService::class.java)
            .create()
            .get()
            .onUnbind(null)
        assertEquals(1, notifications.size())
        assertNull(shadowOf(app).nextStartedActivity)
    }

    @Test
    fun clearsASolvedProblem() {
        problems.show(Problem.WATCH_OFF)
        problems.clear(Problem.WATCH_OFF)
        assertEquals(0, notifications.size())
    }
}
