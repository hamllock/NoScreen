package com.marcvales.noscreen.watch

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationManager
import android.content.Context
import android.view.accessibility.AccessibilityManager

data class WatchStatus(
    val isWatching: Boolean = true,
    val canNotify: Boolean = true,
)

fun Context.readWatchStatus(): WatchStatus =
    WatchStatus(
        isWatching =
            getSystemService(AccessibilityManager::class.java)
                .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .any { it.resolveInfo.serviceInfo.name == AppWatchService::class.java.name },
        canNotify = getSystemService(NotificationManager::class.java).areNotificationsEnabled(),
    )
