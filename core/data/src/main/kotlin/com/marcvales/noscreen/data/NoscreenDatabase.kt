package com.marcvales.noscreen.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PauseRuleRow::class, PausedAppRow::class, TimedUnlockRow::class],
    version = 1,
)
internal abstract class NoscreenDatabase : RoomDatabase() {
    abstract fun pauseRules(): PauseRuleDao

    abstract fun timedUnlocks(): TimedUnlockDao

    companion object {
        const val FILE_NAME = "noscreen.db"

        fun open(
            context: Context,
            name: String = FILE_NAME,
        ): NoscreenDatabase =
            Room
                .databaseBuilder(context, NoscreenDatabase::class.java, name)
                .addCallback(ConstraintTriggers)
                .build()
    }
}
