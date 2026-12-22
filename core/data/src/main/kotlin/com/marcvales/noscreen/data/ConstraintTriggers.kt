package com.marcvales.noscreen.data

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

private data class Constraint(
    val table: String,
    val name: String,
    val violation: String,
)

private val constraints =
    listOf(
        Constraint(
            table = "pause_rules",
            name = "wait_is_positive",
            violation = "typeof(NEW.wait_seconds) != 'integer' OR NEW.wait_seconds < 1",
        ),
        Constraint(
            table = "pause_rules",
            name = "opens_automatically_is_boolean",
            violation = "NEW.opens_automatically NOT IN (0, 1)",
        ),
        Constraint(
            table = "pause_rules",
            name = "unlock_is_positive",
            violation =
                "NEW.unlock_minutes IS NOT NULL AND " +
                    "(typeof(NEW.unlock_minutes) != 'integer' OR NEW.unlock_minutes < 1)",
        ),
        Constraint(
            table = "paused_apps",
            name = "package_is_named",
            violation = "trim(NEW.package_name) = ''",
        ),
    )

internal object ConstraintTriggers : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        for ((table, name, violation) in constraints) {
            for (operation in listOf("INSERT", "UPDATE")) {
                db.execSQL(
                    "CREATE TRIGGER ${name}_on_${operation.lowercase()} BEFORE $operation ON $table " +
                        "WHEN $violation BEGIN SELECT RAISE(ABORT, '$name'); END",
                )
            }
        }
    }
}
