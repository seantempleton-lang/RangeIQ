package com.rangeiq.app.domain.model

data class VehicleProfile(
    val id: Long = 0,
    val name: String = "Hyundai Ioniq 5 77.4 kWh",
    val batteryCapacityKwh: Double = 77.4,
    val minUsableBatteryPercent: Double = 10.0,
    val maxUsableBatteryPercent: Double = 95.0,
    val startingBatteryPercent: Double = 80.0,
    val targetArrivalBatteryPercent: Double = 15.0,
    val baselineConsumptionKwhPer100Km: Double = 19.0,
    val everydayUsageKwhPer100Km: Double = 19.0,
    val towingUsageKwhPer100Km: Double = 55.0,
    val towingModeEnabled: Boolean = false,
    val towingMultiplier: Double = 1.65,
    val defaultArrivalReservePercent: Double = 10.0,
    val preferredFastChargeMinPercent: Double = 20.0,
    val preferredFastChargeMaxPercent: Double = 80.0,
    val defaultChargerArrivalPercent: Double = 20.0,
)
