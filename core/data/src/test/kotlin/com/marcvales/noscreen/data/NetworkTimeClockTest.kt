package com.marcvales.noscreen.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class NetworkTimeClockTest {
    private val network = Instant.parse("2026-12-22T15:00:00Z")
    private val phone = Instant.parse("2020-01-01T00:00:00Z")
    private val phoneClock = Clock.fixed(phone, ZoneOffset.UTC)

    @Test
    fun usesNetworkTimeWhenAvailable() {
        assertEquals(network, NetworkTimeClock({ network }, phoneClock).instant())
    }

    @Test
    fun fallsBackToThePhoneClock() {
        assertEquals(phone, NetworkTimeClock({ null }, phoneClock).instant())
    }

    @Test
    fun keepsNetworkTimeInAnotherZone() {
        val manila = ZoneId.of("Asia/Manila")
        val clock = NetworkTimeClock({ network }, phoneClock).withZone(manila)
        assertEquals(manila, clock.zone)
        assertEquals(network, clock.instant())
    }
}
