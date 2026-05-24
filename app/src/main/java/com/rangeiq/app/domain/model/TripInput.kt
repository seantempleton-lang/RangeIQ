package com.rangeiq.app.domain.model

data class TripInput(
    val distanceKm: Double = 180.0,
    val elevationGainM: Double = 250.0,
    val averageSpeedKmh: Double = 95.0,
    val outsideTemperatureC: Double = 18.0,
    val headwindKmh: Double = 5.0,
    val towingEnabled: Boolean = false,
    val currentBatteryAtChargerPercent: Double = 20.0,
    val arrivalReservePercent: Double = 10.0,
)
