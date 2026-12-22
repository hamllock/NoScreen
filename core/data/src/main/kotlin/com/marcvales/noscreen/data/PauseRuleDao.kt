package com.marcvales.noscreen.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
internal abstract class PauseRuleDao {
    @Transaction
    @Query("SELECT * FROM pause_rules ORDER BY id LIMIT 1")
    abstract fun observe(): Flow<PauseRuleWithApps?>

    @Query("SELECT * FROM pause_rules ORDER BY id LIMIT 1")
    abstract suspend fun first(): PauseRuleRow?

    @Insert
    abstract suspend fun insert(rule: PauseRuleRow): Long

    @Query("UPDATE pause_rules SET wait_seconds = :seconds WHERE id = :id")
    abstract suspend fun setWaitSeconds(
        id: Long,
        seconds: Long,
    )

    @Query("UPDATE pause_rules SET opens_automatically = :enabled WHERE id = :id")
    abstract suspend fun setOpensAutomatically(
        id: Long,
        enabled: Boolean,
    )

    @Query("UPDATE pause_rules SET unlock_minutes = :minutes WHERE id = :id")
    abstract suspend fun setUnlockMinutes(
        id: Long,
        minutes: Long?,
    )

    @Query(
        "INSERT INTO paused_apps (package_name, rule_id) VALUES (:packageName, :ruleId) " +
            "ON CONFLICT (package_name) DO NOTHING",
    )
    abstract suspend fun select(
        packageName: String,
        ruleId: Long,
    )

    @Query("DELETE FROM paused_apps WHERE package_name = :packageName")
    abstract suspend fun deselect(packageName: String)

    @Transaction
    open suspend fun change(
        initial: PauseRuleRow,
        update: suspend PauseRuleDao.(ruleId: Long) -> Unit,
    ) {
        update(first()?.id ?: insert(initial))
    }
}
