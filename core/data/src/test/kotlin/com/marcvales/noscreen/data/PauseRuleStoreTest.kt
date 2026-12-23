package com.marcvales.noscreen.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.marcvales.noscreen.domain.PauseRule
import com.marcvales.noscreen.domain.UnlockLength
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class PauseRuleStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private var database = NoscreenDatabase.open(context, NAME)
    private val rules get() = RoomPauseRuleStore(database.pauseRules())
    private val unlocks get() = RoomTimedUnlockStore(database.timedUnlocks())

    @After
    fun close() {
        database.close()
        context.deleteDatabase(NAME)
    }

    @Test
    fun startsWithTheDefaultRule() = runTest { assertEquals(PauseRule(), rules.rule.first()) }

    @Test
    fun keepsSelectionAndSettingsAfterReopening() =
        runTest {
            rules.select("app.one")
            rules.select("app.two")
            rules.setWaitSeconds(40)
            rules.setOpensAutomatically(true)
            rules.setUnlockLength(UnlockLength.Minutes(10))
            reopen()
            assertEquals(
                PauseRule(setOf("app.one", "app.two"), 40, true, UnlockLength.Minutes(10)),
                rules.rule.first(),
            )
        }

    @Test
    fun goesBackToUnlockingUntilLeaving() =
        runTest {
            rules.setUnlockLength(UnlockLength.Minutes(10))
            rules.setUnlockLength(UnlockLength.UntilLeaving)
            assertEquals(UnlockLength.UntilLeaving, rules.rule.first().unlockLength)
        }

    @Test
    fun selectingTwiceKeepsOneEntry() =
        runTest {
            rules.select("app.one")
            rules.select("app.one")
            assertEquals(1L, count("paused_apps"))
        }

    @Test
    fun deselectingRemovesOnlyThatApp() =
        runTest {
            rules.select("app.one")
            rules.select("app.two")
            rules.deselect("app.one")
            assertEquals(setOf("app.two"), rules.rule.first().packageNames)
        }

    @Test
    fun rejectsTheSameAppTwice() =
        runTest {
            rules.select("app.one")
            assertRejected("INSERT INTO paused_apps (package_name, rule_id) SELECT 'app.one', id FROM pause_rules")
        }

    @Test
    fun rejectsAnAppWithoutARule() {
        assertRejected("INSERT INTO paused_apps (package_name, rule_id) VALUES ('app.one', 99)")
    }

    @Test
    fun rejectsAnAppWithoutAName() =
        runTest {
            rules.setWaitSeconds(1)
            assertRejected("INSERT INTO paused_apps (package_name, rule_id) SELECT ' ', id FROM pause_rules")
        }

    @Test
    fun deletingARuleRemovesItsAppsAndUnlocks() =
        runTest {
            rules.select("app.one")
            unlocks.save("app.one", Instant.EPOCH)
            execute("DELETE FROM pause_rules")
            assertEquals(0L, count("paused_apps"))
            assertEquals(0L, count("timed_unlocks"))
        }

    @Test
    fun acceptsWaitsFromOneSecondWithoutAMaximum() =
        runTest {
            rules.setWaitSeconds(1)
            assertEquals(1, rules.rule.first().waitSeconds)
            rules.setWaitSeconds(Long.MAX_VALUE)
            assertEquals(Long.MAX_VALUE, rules.rule.first().waitSeconds)
        }

    @Test
    fun rejectsImpossibleValuesOnInsert() {
        listOf("0, 0, NULL", "-1, 0, NULL", "1.5, 0, NULL", "'x', 0, NULL", "NULL, 0, NULL", "15, 2, NULL", "15, 0, 0")
            .plus(listOf("15, 0, -1", "15, 0, 1.5"))
            .forEach {
                assertRejected(
                    "INSERT INTO pause_rules (wait_seconds, opens_automatically, unlock_minutes) VALUES ($it)",
                )
            }
    }

    @Test
    fun rejectsImpossibleValuesOnUpdate() =
        runTest {
            rules.select("app.one")
            listOf("wait_seconds = 0", "wait_seconds = 1.5", "opens_automatically = 2", "unlock_minutes = 0")
                .forEach { assertRejected("UPDATE pause_rules SET $it") }
            assertRejected("UPDATE paused_apps SET package_name = ''")
        }

    @Test
    fun timedUnlockKeepsItsEndTimeAfterReopening() =
        runTest {
            val end = Instant.parse("2026-12-22T15:10:00Z")
            rules.select("app.one")
            unlocks.save("app.one", Instant.EPOCH)
            unlocks.save("app.one", end)
            reopen()
            assertEquals(mapOf("app.one" to end), unlocks.load())
        }

    @Test
    fun changingTheRuleKeepsTimedUnlocks() =
        runTest {
            rules.select("app.one")
            unlocks.save("app.one", Instant.EPOCH)
            rules.setWaitSeconds(20)
            rules.select("app.one")
            assertEquals(mapOf("app.one" to Instant.EPOCH), unlocks.load())
        }

    @Test
    fun ignoresATimedUnlockForAnAppThatIsNoLongerSelected() =
        runTest {
            unlocks.save("app.one", Instant.EPOCH)
            assertEquals(emptyMap<String, Instant>(), unlocks.load())
        }

    private fun reopen() {
        database.close()
        database = NoscreenDatabase.open(context, NAME)
    }

    private fun execute(sql: String) = database.openHelper.writableDatabase.execSQL(sql)

    private fun count(table: String) =
        database.openHelper.writableDatabase
            .compileStatement("SELECT COUNT(*) FROM $table")
            .simpleQueryForLong()

    private fun assertRejected(sql: String) {
        assertThrows(sql, SQLiteConstraintException::class.java) { execute(sql) }
    }

    private companion object {
        const val NAME = "test.db"
    }
}
