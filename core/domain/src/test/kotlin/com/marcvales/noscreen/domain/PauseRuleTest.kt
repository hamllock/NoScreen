package com.marcvales.noscreen.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class PauseRuleTest {
    @Test
    fun startsWithFifteenSecondsAndOpensOnlyOnTap() {
        val rule = PauseRule()
        assertEquals(15, rule.waitSeconds)
        assertEquals(false, rule.opensAutomatically)
        assertEquals(UnlockLength.UntilLeaving, rule.unlockLength)
    }

    @Test
    fun acceptsAnyAmountFromOne() {
        assertEquals(1, parseAmount("1"))
        assertEquals(86_400, parseAmount(" 86400 "))
        assertEquals(Long.MAX_VALUE, parseAmount(Long.MAX_VALUE.toString()))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "0", "-1", "1.5", "ten", "9223372036854775808"])
    fun rejectsEverythingElse(text: String) {
        assertNull(parseAmount(text))
    }
}
