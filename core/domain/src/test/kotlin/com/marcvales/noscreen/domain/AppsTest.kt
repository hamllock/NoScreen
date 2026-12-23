package com.marcvales.noscreen.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class AppsTest {
    private val video = InstalledApp("app.video", "YouTube")
    private val cafe = InstalledApp("app.cafe", "Café Émile")
    private val dialer = InstalledApp("system.dialer", "Phone")
    private val launcher = InstalledApp("system.launcher", "Home")

    @Test
    fun listsEveryAppExceptProtectedOnesByName() {
        val protectedApps = ProtectedApps(passing = setOf("system.dialer"), leaving = setOf("system.launcher"))
        assertEquals(listOf(cafe, video), listOf(video, dialer, launcher, cafe).pickable(protectedApps))
    }

    @Test
    fun sortsByNameIgnoringAccentsThenByPackage() {
        val eclair = InstalledApp("app.z", "Éclair")
        val firstZoo = InstalledApp("app.b", "zoo")
        val secondZoo = InstalledApp("app.c", "Zoo")
        assertEquals(
            listOf(eclair, firstZoo, secondZoo),
            listOf(secondZoo, firstZoo, eclair).pickable(ProtectedApps()),
        )
    }

    @Test
    fun listsAnAppWithSeveralIconsOnce() {
        assertEquals(listOf(video), listOf(video, video.copy(label = "YouTube Kids")).pickable(ProtectedApps()))
    }

    @ParameterizedTest
    @ValueSource(strings = ["cafe", "CAFÉ", "emile", " fé É "])
    fun searchIgnoresCaseAccentsAndOuterSpaces(query: String) {
        assertEquals(listOf(cafe), listOf(video, cafe).matching(query))
    }

    @Test
    fun searchMatchesAnyPartOfTheName() {
        assertEquals(listOf(video), listOf(video, cafe).matching("tube"))
    }

    @Test
    fun emptySearchShowsEverything() {
        assertEquals(listOf(video, cafe), listOf(video, cafe).matching("  "))
    }

    @Test
    fun searchWithoutMatchesIsEmpty() {
        assertEquals(emptyList<InstalledApp>(), listOf(video, cafe).matching("maps"))
    }
}
