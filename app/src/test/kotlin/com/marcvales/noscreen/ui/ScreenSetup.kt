package com.marcvales.noscreen.ui

enum class ScreenSetup(
    val qualifiers: String,
    val fontScale: Float = 1f,
) {
    SMALL_PHONE("w320dp-h568dp-notnight-xhdpi"),
    LARGE_PHONE("w412dp-h915dp-notnight-420dpi"),
    TABLET("w800dp-h1280dp-notnight-xhdpi"),
    LARGE_FONT("w412dp-h915dp-notnight-420dpi", fontScale = 2f),
    DARK_MODE("w412dp-h915dp-night-420dpi"),
    LANDSCAPE("w915dp-h412dp-land-notnight-420dpi"),
}
