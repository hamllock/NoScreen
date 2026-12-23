package com.marcvales.noscreen.domain

import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface PauseRuleStore {
    val rule: Flow<PauseRule>

    suspend fun select(packageName: String)

    suspend fun deselect(packageName: String)

    suspend fun setWaitSeconds(seconds: Long)

    suspend fun setOpensAutomatically(enabled: Boolean)

    suspend fun setUnlockLength(length: UnlockLength)
}

interface TimedUnlockStore {
    suspend fun load(): Map<String, Instant>

    suspend fun save(
        packageName: String,
        endsAt: Instant,
    )
}

interface PhoneState {
    val isLocked: Boolean

    val calls: Flow<Boolean>

    fun mayShowCall(packageName: String): Boolean
}

interface DeviceApps {
    suspend fun launchable(): List<InstalledApp>

    suspend fun protectedApps(): ProtectedApps
}
