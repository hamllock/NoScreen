package com.marcvales.noscreen.domain

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.measureTime

class PauseEnginePerfTest {
    @Test
    fun decidesWithinFiveMillisecondsWithHundredRules() {
        val rules = List(100) { rule -> PauseRule(packageNames = List(20) { "app.$rule.$it" }.toSet()) }
        val engine = PauseEngine(FakeClock(), FakePhone()).apply { useRules(rules) }
        val median = List(101) { measureTime { engine.onAppInFront("app.99.19") } }.sorted()[50]
        assertTrue(median < 5.milliseconds, "median was $median")
    }
}
