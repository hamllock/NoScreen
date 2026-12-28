package com.marcvales.noscreen.data

import androidx.room.Dao
import androidx.room.Query

@Dao
internal interface TimedUnlockDao {
    @Query("SELECT * FROM timed_unlocks")
    suspend fun all(): List<TimedUnlockRow>

    @Query(
        "INSERT OR REPLACE INTO timed_unlocks (package_name, ends_at) " +
            "SELECT package_name, :endsAt FROM paused_apps WHERE package_name = :packageName",
    )
    suspend fun save(
        packageName: String,
        endsAt: Long,
    )
}
