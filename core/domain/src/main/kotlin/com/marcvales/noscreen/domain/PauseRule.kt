package com.marcvales.noscreen.domain

const val DEFAULT_WAIT_SECONDS = 15L

data class PauseRule(
    val packageNames: Set<String> = emptySet(),
    val waitSeconds: Long = DEFAULT_WAIT_SECONDS,
    val opensAutomatically: Boolean = false,
    val unlockLength: UnlockLength = UnlockLength.UntilLeaving,
)

sealed interface UnlockLength {
    data object UntilLeaving : UnlockLength

    data class Minutes(
        val count: Long,
    ) : UnlockLength
}

fun parseAmount(text: String): Long? = text.trim().toLongOrNull()?.takeIf { it >= 1 }
