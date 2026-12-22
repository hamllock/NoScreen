package com.marcvales.noscreen.domain

import java.text.Normalizer
import java.util.Locale

data class InstalledApp(
    val packageName: String,
    val label: String,
)

data class ProtectedApps(
    val passing: Set<String> = emptySet(),
    val leaving: Set<String> = emptySet(),
) {
    val neverPaused = passing + leaving
}

private val combiningMarks = Regex("\\p{Mn}+")

fun List<InstalledApp>.pickable(protectedApps: ProtectedApps): List<InstalledApp> =
    filterNot { it.packageName in protectedApps.neverPaused }
        .distinctBy { it.packageName }
        .sortedWith(compareBy({ it.label.simplified() }, { it.packageName }))

fun List<InstalledApp>.matching(query: String): List<InstalledApp> {
    val wanted = query.trim().simplified()
    return filter { wanted in it.label.simplified() }
}

private fun String.simplified() =
    Normalizer
        .normalize(this, Normalizer.Form.NFD)
        .replace(combiningMarks, "")
        .lowercase(Locale.ROOT)
