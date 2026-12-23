package com.marcvales.noscreen.watch

import android.accessibilityservice.AccessibilityService
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.toArgb
import com.marcvales.noscreen.R
import com.marcvales.noscreen.pause.appLabel

class PauseCover(
    private val service: AccessibilityService,
) {
    private val windows = service.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val expire = Runnable { hide() }
    private var view: TextView? = null

    fun show(packageName: String) {
        val title = service.getString(R.string.pause_title, service.packageManager.appLabel(packageName))
        view?.let { it.text = title } ?: add(title)
        handler.removeCallbacks(expire)
        handler.postDelayed(expire, LONGEST_MILLISECONDS)
    }

    fun hide() {
        handler.removeCallbacks(expire)
        view?.let(windows::removeViewImmediate)
        view = null
    }

    private fun add(title: String) {
        val colors = currentColors()
        val cover =
            TextView(service).apply {
                text = title
                textSize = TITLE_SIZE
                gravity = Gravity.CENTER
                setTextColor(colors.onBackground.toArgb())
                setBackgroundColor(colors.background.toArgb())
            }
        val layout =
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.OPAQUE,
            )
        windows.addView(cover, layout)
        view = cover
    }

    private fun currentColors(): ColorScheme {
        val nightMode = service.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return if (nightMode == Configuration.UI_MODE_NIGHT_YES) darkColorScheme() else lightColorScheme()
    }

    private companion object {
        const val LONGEST_MILLISECONDS = 2_000L
        const val TITLE_SIZE = 24f
    }
}
