package com.marcvales.noscreen.data

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageInfo
import android.media.AudioAttributes
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class AndroidPhoneStateTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val audio = context.getSystemService(AudioManager::class.java)
    private val phone = AndroidPhoneState(context)

    @Before
    fun installApps() {
        install("app.chat", Manifest.permission.USE_FULL_SCREEN_INTENT)
        install("app.video", Manifest.permission.RECORD_AUDIO)
    }

    @Test
    fun knowsWhenThePhoneIsLocked() {
        assertFalse(phone.isLocked)
        shadowOf(context.getSystemService(KeyguardManager::class.java)).setKeyguardLocked(true)
        assertTrue(phone.isLocked)
    }

    @Test
    fun seesNoCallWhenNothingRings() {
        play(AudioAttributes.USAGE_MEDIA)
        assertFalse(phone.mayShowCall("app.chat"))
    }

    @Test
    fun onlyAppsThatCanShowCallsMayShowOne() {
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        assertTrue(phone.mayShowCall("app.chat"))
        assertFalse(phone.mayShowCall("app.video"))
        assertFalse(phone.mayShowCall("app.removed"))
    }

    @Test
    fun aRingtoneCountsAsACallBeforeItIsAnswered() {
        play(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
        assertTrue(phone.mayShowCall("app.chat"))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun reportsWhenACallStartsAndEnds() =
        runTest(UnconfinedTestDispatcher()) {
            val seen = mutableListOf<Boolean>()
            backgroundScope.launch { phone.calls.toList(seen) }
            play(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            play()
            assertEquals(listOf(false, true, false), seen)
        }

    private fun play(vararg usages: Int) {
        shadowOf(audio).setActivePlaybackConfigurationsFor(
            usages.map { AudioAttributes.Builder().setUsage(it).build() },
            true,
        )
        ShadowLooper.idleMainLooper()
    }

    private fun install(
        name: String,
        permission: String,
    ) = shadowOf(context.packageManager).installPackage(
        PackageInfo().apply {
            packageName = name
            requestedPermissions = arrayOf(permission)
        },
    )
}
