package com.rangeiq.app.repository

import com.rangeiq.app.data.local.TripDao
import com.rangeiq.app.data.local.TripEntity
import kotlinx.coroutines.flow.Flow

class TripRepository(
    private val tripDao: TripDao,
) {
    val recentTrips: Flow<List<TripEntity>> = tripDao.observeRecentTrips()

    suspend fun saveTrip(trip: TripEntity) {
        tripDao.insert(trip)
    }
}
