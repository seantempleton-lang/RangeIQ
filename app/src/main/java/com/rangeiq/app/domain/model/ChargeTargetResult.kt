package com.rangeiq.app.domain.model

data class ChargeTargetResult(
    val requiredBatteryPercentForTrip: Double,
    val requiredChargeToPercent: Double,
    val displayedChargeToPercent: Double,
    val chargeNeededPercent: Double,
    val chargeNeededKwh: Double,
    val arrivalReservePercent: Double,
    val preferredFastChargeMinPercent: Double,
    val preferredFastChargeMaxPercent: Double,
    val status: ChargeTargetStatus,
    val recommendation: String,
)

enum class ChargeTargetStatus {
    OptimalChargingStop,
    ExtendedChargingRecommended,
    LongChargingStop,
    AdditionalStopRequired,
    AlreadyEnoughCharge,
}
