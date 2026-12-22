package com.marcvales.noscreen.watch

import android.content.ComponentName
import android.content.pm.PackageManager

class ActivityLookup(
    private val packages: PackageManager,
) {
    private val known = mutableSetOf<ComponentName>()

    fun exists(
        packageName: String,
        className: String,
    ): Boolean {
        val component = ComponentName(packageName, className)
        return component in known || (isInstalled(component) && known.add(component))
    }

    private fun isInstalled(component: ComponentName) =
        try {
            packages.getActivityInfo(component, PackageManager.MATCH_DISABLED_COMPONENTS)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
}
