package com.marcvales.noscreen.pause

import android.content.pm.PackageManager

fun PackageManager.appLabel(packageName: String): String =
    try {
        getApplicationLabel(getApplicationInfo(packageName, 0)).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }
