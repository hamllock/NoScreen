package com.marcvales.noscreen.data

import android.Manifest
import android.app.KeyguardManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.marcvales.noscreen.domain.PhoneState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

class AndroidPhoneState(
    private val context: Context,
) : PhoneState {
    private val keyguard = context.getSystemService(KeyguardManager::class.java)
    private val audio = context.getSystemService(AudioManager::class.java)

    override val isLocked get() = keyguard.isKeyguardLocked

    override val calls: Flow<Boolean> =
        callbackFlow {
            val sounds =
                object : AudioManager.AudioPlaybackCallback() {
                    override fun onPlaybackConfigChanged(configs: List<AudioPlaybackConfiguration>) {
                        trySend(isInCall())
                    }
                }
            audio.registerAudioPlaybackCallback(sounds, Handler(Looper.getMainLooper()))
            val stopWatchingMode = watchMode { trySend(isInCall()) }
            trySend(isInCall())
            awaitClose {
                audio.unregisterAudioPlaybackCallback(sounds)
                stopWatchingMode()
            }
        }.distinctUntilChanged()

    override fun mayShowCall(packageName: String) = isInCall() && canShowCalls(packageName)

    private fun isInCall() =
        audio.mode in callModes || audio.activePlaybackConfigurations.any { it.audioAttributes.usage in callSounds }

    private fun canShowCalls(packageName: String) =
        try {
            context.packageManager
                .getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                .orEmpty()
                .any { it in callPermissions }
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

    private fun watchMode(onChange: () -> Unit): () -> Unit {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return {}
        val listener = AudioManager.OnModeChangedListener { onChange() }
        audio.addOnModeChangedListener(context.mainExecutor, listener)
        return { audio.removeOnModeChangedListener(listener) }
    }

    private companion object {
        val callModes =
            setOf(AudioManager.MODE_RINGTONE, AudioManager.MODE_IN_CALL, AudioManager.MODE_IN_COMMUNICATION)
        val callSounds =
            setOf(AudioAttributes.USAGE_NOTIFICATION_RINGTONE, AudioAttributes.USAGE_VOICE_COMMUNICATION)
        val callPermissions =
            setOf(
                Manifest.permission.MANAGE_OWN_CALLS,
                Manifest.permission.USE_FULL_SCREEN_INTENT,
                "android.permission.FOREGROUND_SERVICE_PHONE_CALL",
            )
    }
}
