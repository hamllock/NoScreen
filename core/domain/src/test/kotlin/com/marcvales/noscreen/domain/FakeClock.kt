package com.marcvales.noscreen.domain

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class FakeClock(
    var now: Instant = Instant.parse("2026-12-22T15:00:00Z"),
) : Clock() {
    fun advance(duration: Duration) {
        now += duration
    }

    override fun instant() = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}
