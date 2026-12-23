package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChronoXDao {
    // Alarms
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAlarms(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    suspend fun getAllAlarmsSync(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getAlarmById(id: Int): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: AlarmEntity): Long

    @Update
    suspend fun updateAlarm(alarm: AlarmEntity)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteAlarmById(id: Int)

    @Query("UPDATE alarms SET isEnabled = :enabled, snoozeUntilMillis = NULL WHERE id = :id")
    suspend fun setAlarmEnabled(id: Int, enabled: Boolean)

    @Query("UPDATE alarms SET snoozeUntilMillis = :snoozeUntil WHERE id = :id")
    suspend fun updateSnoozeUntil(id: Int, snoozeUntil: Long?)

    // World Clocks
    @Query("SELECT * FROM world_clocks ORDER BY sortOrder ASC, id ASC")
    fun observeWorldClocks(): Flow<List<WorldClockEntity>>

    @Query("SELECT COUNT(*) FROM world_clocks")
    suspend fun getWorldClockCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorldClock(clock: WorldClockEntity): Long

    @Query("DELETE FROM world_clocks WHERE id = :id")
    suspend fun deleteWorldClockById(id: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM world_clocks WHERE zoneId = :zoneId AND cityName = :cityName)")
    suspend fun worldClockExists(zoneId: String, cityName: String): Boolean
}
