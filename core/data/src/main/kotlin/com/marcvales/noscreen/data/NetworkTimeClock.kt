package com.marcvales.noscreen.data

import android.os.Build
import android.os.SystemClock
import java.time.Clock
import java.time.DateTimeException
import java.time.Instant
import java.time.ZoneId

class NetworkTimeClock internal constructor(
    private val networkTime: () -> Instant?,
    private val phoneClock: Clock,
) : Clock() {
    constructor() : this(::androidNetworkTime, systemDefaultZone())

    override fun instant(): Instant = networkTime() ?: phoneClock.instant()

    override fun getZone(): ZoneId = phoneClock.zone

    override fun withZone(zone: ZoneId): Clock = NetworkTimeClock(networkTime, phoneClock.withZone(zone))
}

private fun androidNetworkTime(): Instant? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        try {
            SystemClock.currentNetworkTimeClock().instant()
        } catch (_: DateTimeException) {
            null
        }
    } else {
        null
    }
