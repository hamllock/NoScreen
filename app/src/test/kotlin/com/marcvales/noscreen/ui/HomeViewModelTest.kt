package com.marcvales.noscreen.ui

import com.marcvales.noscreen.domain.DeviceApps
import com.marcvales.noscreen.domain.InstalledApp
import com.marcvales.noscreen.domain.PauseRule
import com.marcvales.noscreen.domain.PauseRuleStore
import com.marcvales.noscreen.domain.ProtectedApps
import com.marcvales.noscreen.domain.UnlockLength
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val store = FakeRules()
    private val video = InstalledApp("app.video", "Video")
    private val photos = InstalledApp("app.photos", "Photos")
    private val dialer = InstalledApp("app.dialer", "Phone")
    private val home by lazy { HomeViewModel(store, FakeApps(listOf(video, photos, dialer), "app.dialer")) }

    @Before
    fun useTestDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetDispatcher() = Dispatchers.resetMain()

    @Test
    fun showsPickableAppsWithTheirSelection() =
        watching {
            home.setSelected("app.video", true)
            assertEquals(listOf(AppChoice(photos, false), AppChoice(video, true)), shown().apps)
            home.setSelected("app.video", false)
            assertEquals(listOf(AppChoice(photos, false), AppChoice(video, false)), shown().apps)
        }

    @Test
    fun keepsAnUninstalledAppSelected() =
        watching {
            home.setSelected("app.removed", true)
            home.setSelected("app.video", true)
            assertEquals(listOf(photos, video), shown().apps?.map { it.app })
            assertEquals(setOf("app.removed", "app.video"), store.rule.value.packageNames)
        }

    @Test
    fun searchNarrowsTheList() =
        watching {
            home.search("vid")
            assertEquals(listOf(video), shown().apps?.map { it.app })
        }

    @Test
    fun savesAValidWaitAndKeepsItWhileTheTextIsInvalid() =
        watching {
            assertEquals("15", shown().waitText)
            home.setWait("40")
            assertEquals(40, store.rule.value.waitSeconds)
            home.setWait("")
            assertEquals("", shown().waitText)
            assertFalse(shown().isWaitValid)
            assertEquals(40, store.rule.value.waitSeconds)
        }

    @Test
    fun savesTheUnlockLength() =
        watching {
            home.setUnlockTimed(true)
            assertEquals(UnlockLength.Minutes(10), store.rule.value.unlockLength)
            home.setUnlockMinutes("25")
            home.setUnlockMinutes("0")
            assertFalse(shown().areMinutesValid)
            assertEquals(UnlockLength.Minutes(25), store.rule.value.unlockLength)
            home.setUnlockTimed(false)
            assertEquals(UnlockLength.UntilLeaving, store.rule.value.unlockLength)
        }

    @Test
    fun choosingTimedAgainKeepsTheSavedMinutes() {
        store.rule.value = PauseRule(unlockLength = UnlockLength.Minutes(25))
        watching {
            home.setUnlockTimed(true)
            assertEquals(UnlockLength.Minutes(25), store.rule.value.unlockLength)
        }
    }

    @Test
    fun savesOpeningAutomatically() =
        watching {
            home.setOpensAutomatically(true)
            assertTrue(shown().opensAutomatically)
        }

    private fun watching(check: TestScope.() -> Unit) =
        runTest(UnconfinedTestDispatcher()) {
            backgroundScope.launch { home.state.collect {} }
            home.reloadApps()
            check()
        }

    private fun shown() = checkNotNull(home.state.value)

    private class FakeApps(
        private val installed: List<InstalledApp>,
        private val protectedApp: String,
    ) : DeviceApps {
        override suspend fun launchable() = installed

        override suspend fun protectedApps() = ProtectedApps(passing = setOf(protectedApp))
    }

    private class FakeRules : PauseRuleStore {
        override val rule = MutableStateFlow(PauseRule())

        override suspend fun select(packageName: String) =
            rule.update { it.copy(packageNames = it.packageNames + packageName) }

        override suspend fun deselect(packageName: String) =
            rule.update { it.copy(packageNames = it.packageNames - packageName) }

        override suspend fun setWaitSeconds(seconds: Long) = rule.update { it.copy(waitSeconds = seconds) }

        override suspend fun setOpensAutomatically(enabled: Boolean) =
            rule.update { it.copy(opensAutomatically = enabled) }

        override suspend fun setUnlockLength(length: UnlockLength) = rule.update { it.copy(unlockLength = length) }
    }
}
