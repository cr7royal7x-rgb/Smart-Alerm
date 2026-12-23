package com.example.data.local

import kotlinx.coroutines.flow.Flow

class AlarmRepository(private val dao: ChronoXDao) {
    val alarms: Flow<List<AlarmEntity>> = dao.observeAlarms()

    suspend fun getAllAlarmsSync(): List<AlarmEntity> = dao.getAllAlarmsSync()

    suspend fun getAlarmById(id: Int): AlarmEntity? = dao.getAlarmById(id)

    suspend fun saveAlarm(alarm: AlarmEntity): Int {
        return if (alarm.id == 0) {
            dao.insertAlarm(alarm).toInt()
        } else {
            dao.updateAlarm(alarm)
            alarm.id
        }
    }

    suspend fun setAlarmEnabled(id: Int, enabled: Boolean) {
        dao.setAlarmEnabled(id, enabled)
    }

    suspend fun updateSnoozeUntil(id: Int, snoozeUntil: Long?) {
        dao.updateSnoozeUntil(id, snoozeUntil)
    }

    suspend fun deleteAlarm(id: Int) {
        dao.deleteAlarmById(id)
    }
}
