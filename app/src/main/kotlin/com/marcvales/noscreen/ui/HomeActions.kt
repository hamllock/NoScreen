package com.marcvales.noscreen.ui

data class HomeActions(
    val openWatchSettings: () -> Unit = {},
    val allowNotifications: () -> Unit = {},
    val setWait: (String) -> Unit = {},
    val setOpensAutomatically: (Boolean) -> Unit = {},
    val setUnlockTimed: (Boolean) -> Unit = {},
    val setUnlockMinutes: (String) -> Unit = {},
    val search: (String) -> Unit = {},
    val setSelected: (String, Boolean) -> Unit = { _, _ -> },
)
