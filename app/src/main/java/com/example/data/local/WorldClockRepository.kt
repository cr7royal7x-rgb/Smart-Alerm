package com.example.data.local

import kotlinx.coroutines.flow.Flow

class WorldClockRepository(private val dao: ChronoXDao) {
    val worldClocks: Flow<List<WorldClockEntity>> = dao.observeWorldClocks()

    suspend fun addWorldClock(cityName: String, countryName: String, zoneId: String): Boolean {
        if (dao.worldClockExists(zoneId, cityName)) return false
        val count = dao.getWorldClockCount()
        dao.insertWorldClock(
            WorldClockEntity(
                cityName = cityName,
                countryName = countryName,
                zoneId = zoneId,
                sortOrder = count
            )
        )
        return true
    }

    suspend fun removeWorldClock(id: Int) {
        dao.deleteWorldClockById(id)
    }
}
