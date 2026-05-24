package com.rangeiq.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {
    @Query("SELECT * FROM trips ORDER BY createdAtMillis DESC LIMIT 20")
    fun observeRecentTrips(): Flow<List<TripEntity>>

    @Insert
    suspend fun insert(trip: TripEntity): Long
}
