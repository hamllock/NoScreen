package com.marcvales.noscreen.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.measureTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class PauseRulePerfTest {
    @Test
    fun loadsTheRuleWithinTwentyMilliseconds() =
        runTest {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val database = Room.inMemoryDatabaseBuilder(context, NoscreenDatabase::class.java).build()
            val store = RoomPauseRuleStore(database.pauseRules())
            repeat(500) { store.select("app.number$it") }
            val median = List(21) { measureTime { store.rule.first() } }.sorted()[10]
            database.close()
            assertTrue("median was $median", median < 20.milliseconds)
        }
}
