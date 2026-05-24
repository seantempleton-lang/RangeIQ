package com.rangeiq.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [VehicleEntity::class, TripEntity::class],
    version = 4,
    exportSchema = false,
)
abstract class RangeIqDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun tripDao(): TripDao

    companion object {
        fun create(context: Context): RangeIqDatabase = Room.databaseBuilder(
            context.applicationContext,
            RangeIqDatabase::class.java,
            "rangeiq.db",
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }
}
