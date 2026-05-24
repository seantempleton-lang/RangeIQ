package com.rangeiq.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.rangeiq.app.domain.model.VehicleProfile

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val batteryCapacityKwh: Double,
    val minUsableBatteryPercent: Double,
    val maxUsableBatteryPercent: Double,
    val startingBatteryPercent: Double,
    val targetArrivalBatteryPercent: Double,
    val baselineConsumptionKwhPer100Km: Double,
    val everydayUsageKwhPer100Km: Double,
    val towingUsageKwhPer100Km: Double,
    val towingModeEnabled: Boolean,
    val towingMultiplier: Double,
    val defaultArrivalReservePercent: Double,
    val preferredFastChargeMinPercent: Double,
    val preferredFastChargeMaxPercent: Double,
    val defaultChargerArrivalPercent: Double,
)

fun VehicleEntity.toDomain(): VehicleProfile = VehicleProfile(
    id = id,
    name = name,
    batteryCapacityKwh = batteryCapacityKwh,
    minUsableBatteryPercent = minUsableBatteryPercent,
    maxUsableBatteryPercent = maxUsableBatteryPercent,
    startingBatteryPercent = startingBatteryPercent,
    targetArrivalBatteryPercent = targetArrivalBatteryPercent,
    baselineConsumptionKwhPer100Km = baselineConsumptionKwhPer100Km,
    everydayUsageKwhPer100Km = everydayUsageKwhPer100Km,
    towingUsageKwhPer100Km = towingUsageKwhPer100Km,
    towingModeEnabled = towingModeEnabled,
    towingMultiplier = towingMultiplier,
    defaultArrivalReservePercent = defaultArrivalReservePercent,
    preferredFastChargeMinPercent = preferredFastChargeMinPercent,
    preferredFastChargeMaxPercent = preferredFastChargeMaxPercent,
    defaultChargerArrivalPercent = defaultChargerArrivalPercent,
)

fun VehicleProfile.toEntity(): VehicleEntity = VehicleEntity(
    id = id,
    name = name,
    batteryCapacityKwh = batteryCapacityKwh,
    minUsableBatteryPercent = minUsableBatteryPercent,
    maxUsableBatteryPercent = maxUsableBatteryPercent,
    startingBatteryPercent = startingBatteryPercent,
    targetArrivalBatteryPercent = targetArrivalBatteryPercent,
    baselineConsumptionKwhPer100Km = baselineConsumptionKwhPer100Km,
    everydayUsageKwhPer100Km = everydayUsageKwhPer100Km,
    towingUsageKwhPer100Km = towingUsageKwhPer100Km,
    towingModeEnabled = towingModeEnabled,
    towingMultiplier = towingMultiplier,
    defaultArrivalReservePercent = defaultArrivalReservePercent,
    preferredFastChargeMinPercent = preferredFastChargeMinPercent,
    preferredFastChargeMaxPercent = preferredFastChargeMaxPercent,
    defaultChargerArrivalPercent = defaultChargerArrivalPercent,
)
