package com.rangeiq.app.repository

import com.rangeiq.app.data.local.VehicleDao
import com.rangeiq.app.data.local.toDomain
import com.rangeiq.app.data.local.toEntity
import com.rangeiq.app.domain.model.VehicleProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class VehicleRepository(
    private val vehicleDao: VehicleDao,
) {
    val vehicles: Flow<List<VehicleProfile>> = vehicleDao
        .observeVehicles()
        .map { entities -> entities.map { it.toDomain() } }

    val activeVehicle: Flow<VehicleProfile> = vehicleDao
        .observeActiveVehicle()
        .map { it?.toDomain() ?: VehicleProfile() }

    suspend fun ensureSampleVehicle() {
        if (vehicleDao.count() == 0) {
            vehicleDao.upsert(VehicleProfile().toEntity())
        }
    }

    suspend fun saveVehicle(vehicle: VehicleProfile) {
        vehicleDao.upsert(vehicle.toEntity())
    }
}
