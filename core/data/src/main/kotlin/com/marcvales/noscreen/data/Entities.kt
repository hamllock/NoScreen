package com.marcvales.noscreen.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "pause_rules")
internal data class PauseRuleRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "wait_seconds") val waitSeconds: Long,
    @ColumnInfo(name = "opens_automatically") val opensAutomatically: Boolean,
    @ColumnInfo(name = "unlock_minutes") val unlockMinutes: Long?,
)

@Entity(
    tableName = "paused_apps",
    foreignKeys = [
        ForeignKey(
            entity = PauseRuleRow::class,
            parentColumns = ["id"],
            childColumns = ["rule_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("rule_id")],
)
internal data class PausedAppRow(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "rule_id") val ruleId: Long,
)

@Entity(
    tableName = "timed_unlocks",
    foreignKeys = [
        ForeignKey(
            entity = PausedAppRow::class,
            parentColumns = ["package_name"],
            childColumns = ["package_name"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class TimedUnlockRow(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "ends_at") val endsAt: Long,
)

internal data class PauseRuleWithApps(
    @Embedded val rule: PauseRuleRow,
    @Relation(parentColumn = "id", entityColumn = "rule_id") val apps: List<PausedAppRow>,
)
