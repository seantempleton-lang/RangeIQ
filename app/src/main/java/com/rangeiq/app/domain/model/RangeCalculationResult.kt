package com.rangeiq.app.domain.model

data class RangeCalculationResult(
    val totalEnergyKwh: Double,
    val estimatedConsumptionKwhPer100Km: Double,
    val estimatedArrivalBatteryPercent: Double,
    val estimatedRangeKm: Double,
    val suggestedMaxSafeDistanceKm: Double,
    val chargeTarget: ChargeTargetResult,
    val safety: TripSafety,
    val explanation: String,
)

enum class TripSafety {
    Safe,
    Marginal,
    NotRecommended,
}
