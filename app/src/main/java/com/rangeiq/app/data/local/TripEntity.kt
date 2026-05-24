package com.rangeiq.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.rangeiq.app.domain.model.RangeCalculationResult
import com.rangeiq.app.domain.model.TripInput
import com.rangeiq.app.domain.model.TripSafety

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vehicleId: Long,
    val createdAtMillis: Long,
    val distanceKm: Double,
    val elevationGainM: Double,
    val averageSpeedKmh: Double,
    val outsideTemperatureC: Double,
    val headwindKmh: Double,
    val towingEnabled: Boolean,
    val currentBatteryAtChargerPercent: Double,
    val arrivalReservePercent: Double,
    val totalEnergyKwh: Double,
    val estimatedConsumptionKwhPer100Km: Double,
    val estimatedArrivalBatteryPercent: Double,
    val suggestedMaxSafeDistanceKm: Double,
    val requiredChargeToPercent: Double,
    val chargeNeededPercent: Double,
    val chargeNeededKwh: Double,
    val chargeTargetStatus: String,
    val safety: String,
)

fun TripInput.toEntity(
    vehicleId: Long,
    result: RangeCalculationResult,
    createdAtMillis: Long = System.currentTimeMillis(),
): TripEntity = TripEntity(
    vehicleId = vehicleId,
    createdAtMillis = createdAtMillis,
    distanceKm = distanceKm,
    elevationGainM = elevationGainM,
    averageSpeedKmh = averageSpeedKmh,
    outsideTemperatureC = outsideTemperatureC,
    headwindKmh = headwindKmh,
    towingEnabled = towingEnabled,
    currentBatteryAtChargerPercent = currentBatteryAtChargerPercent,
    arrivalReservePercent = arrivalReservePercent,
    totalEnergyKwh = result.totalEnergyKwh,
    estimatedConsumptionKwhPer100Km = result.estimatedConsumptionKwhPer100Km,
    estimatedArrivalBatteryPercent = result.estimatedArrivalBatteryPercent,
    suggestedMaxSafeDistanceKm = result.suggestedMaxSafeDistanceKm,
    requiredChargeToPercent = result.chargeTarget.requiredChargeToPercent,
    chargeNeededPercent = result.chargeTarget.chargeNeededPercent,
    chargeNeededKwh = result.chargeTarget.chargeNeededKwh,
    chargeTargetStatus = result.chargeTarget.status.name,
    safety = result.safety.name,
)

val TripEntity.safetyStatus: TripSafety
    get() = TripSafety.valueOf(safety)
