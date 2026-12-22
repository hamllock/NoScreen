package com.marcvales.noscreen.ui

import android.content.pm.PackageManager
import android.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val ICON_PIXELS = 128

suspend fun PackageManager.loadAppIcon(packageName: String): ImageBitmap? =
    withContext(Dispatchers.IO) {
        try {
            val icon = getApplicationIcon(packageName)
            ImageBitmap(ICON_PIXELS, ICON_PIXELS).also {
                icon.setBounds(0, 0, ICON_PIXELS, ICON_PIXELS)
                icon.draw(Canvas(it.asAndroidBitmap()))
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }
