package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AlarmEntity::class, WorldClockEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ChronoXDatabase : RoomDatabase() {
    abstract fun chronoXDao(): ChronoXDao

    companion object {
        @Volatile
        private var INSTANCE: ChronoXDatabase? = null

        fun getInstance(context: Context): ChronoXDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChronoXDatabase::class.java,
                    "chronox_database"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
