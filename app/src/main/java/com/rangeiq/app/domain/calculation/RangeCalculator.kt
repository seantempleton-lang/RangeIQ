package com.rangeiq.app.domain.calculation

import com.rangeiq.app.domain.model.RangeCalculationResult
import com.rangeiq.app.domain.model.ChargeTargetResult
import com.rangeiq.app.domain.model.ChargeTargetStatus
import com.rangeiq.app.domain.model.TripInput
import com.rangeiq.app.domain.model.TripSafety
import com.rangeiq.app.domain.model.ValidationResult
import com.rangeiq.app.domain.model.VehicleProfile
import kotlin.math.max

class RangeCalculator {
    fun validateVehicle(vehicle: VehicleProfile): ValidationResult {
        val errors = buildList {
            if (vehicle.name.isBlank()) add("Vehicle name is required.")
            if (vehicle.batteryCapacityKwh <= 0.0) add("Battery capacity must be greater than 0 kWh.")
            if (vehicle.minUsableBatteryPercent !in 0.0..100.0) add("Minimum usable battery must be 0-100%.")
            if (vehicle.maxUsableBatteryPercent !in 0.0..100.0) add("Maximum usable battery must be 0-100%.")
            if (vehicle.minUsableBatteryPercent >= vehicle.maxUsableBatteryPercent) {
                add("Maximum usable battery must be higher than the minimum.")
            }
            if (vehicle.startingBatteryPercent !in 0.0..100.0) add("Starting battery must be 0-100%.")
            if (vehicle.targetArrivalBatteryPercent !in 0.0..100.0) add("Target arrival battery must be 0-100%.")
            if (vehicle.baselineConsumptionKwhPer100Km <= 0.0) add("Baseline consumption must be greater than 0 kWh/100 km.")
            if (vehicle.everydayUsageKwhPer100Km <= 0.0) add("Everyday usage must be greater than 0 kWh/100 km.")
            if (vehicle.towingUsageKwhPer100Km <= 0.0) add("Towing usage must be greater than 0 kWh/100 km.")
            if (vehicle.towingMultiplier < 1.0) add("Towing multiplier must be at least 1.0.")
            if (vehicle.defaultArrivalReservePercent !in 0.0..100.0) add("Default arrival reserve must be 0-100%.")
            if (vehicle.preferredFastChargeMinPercent !in 0.0..100.0) add("Preferred fast-charge minimum must be 0-100%.")
            if (vehicle.preferredFastChargeMaxPercent !in 0.0..100.0) add("Preferred fast-charge maximum must be 0-100%.")
            if (vehicle.preferredFastChargeMinPercent >= vehicle.preferredFastChargeMaxPercent) {
                add("Preferred fast-charge maximum must be higher than the minimum.")
            }
            if (vehicle.defaultChargerArrivalPercent !in 0.0..100.0) add("Default charger arrival battery must be 0-100%.")
        }
        return ValidationResult(errors)
    }

    fun validateTrip(trip: TripInput): ValidationResult {
        val errors = buildList {
            if (trip.distanceKm <= 0.0) add("Trip distance must be greater than 0 km.")
            if (trip.elevationGainM < 0.0) add("Elevation gain cannot be negative.")
            if (trip.averageSpeedKmh <= 0.0) add("Average speed must be greater than 0 km/h.")
            if (trip.headwindKmh < 0.0) add("Headwind cannot be negative.")
            if (trip.currentBatteryAtChargerPercent !in 0.0..100.0) add("Current battery at charger must be 0-100%.")
            if (trip.arrivalReservePercent !in 0.0..100.0) add("Arrival reserve must be 0-100%.")
        }
        return ValidationResult(errors)
    }

    fun calculate(vehicle: VehicleProfile, trip: TripInput): RangeCalculationResult {
        val vehicleValidation = validateVehicle(vehicle)
        val tripValidation = validateTrip(trip)
        require(vehicleValidation.isValid && tripValidation.isValid) {
            (vehicleValidation.errors + tripValidation.errors).joinToString(" ")
        }

        val consumptionKwhPer100Km = if (trip.towingEnabled) {
            vehicle.towingUsageKwhPer100Km
        } else {
            vehicle.everydayUsageKwhPer100Km
        }
        val baseEnergy = trip.distanceKm * consumptionKwhPer100Km / 100.0
        val towingFactor = 1.0
        val speedFactor = speedFactor(trip.averageSpeedKmh)
        val temperatureFactor = temperatureFactor(trip.outsideTemperatureC)
        val windFactor = (1.0 + max(trip.headwindKmh, 0.0) * 0.003).coerceAtMost(1.25)
        val elevationEnergyKwh = elevationEnergyKwh(trip.elevationGainM, trip.towingEnabled)

        val totalEnergyKwh = (
            baseEnergy *
                towingFactor *
                speedFactor *
                temperatureFactor *
                windFactor
            ) + elevationEnergyKwh

        val adjustedConsumptionPerKm = totalEnergyKwh / trip.distanceKm
        val usableEnergyKwh = vehicle.batteryCapacityKwh *
            ((vehicle.maxUsableBatteryPercent - vehicle.minUsableBatteryPercent) / 100.0)
        val estimatedRangeKm = usableEnergyKwh / adjustedConsumptionPerKm
        val arrivalBatteryPercent =
            vehicle.startingBatteryPercent - totalEnergyKwh / vehicle.batteryCapacityKwh * 100.0
        val safeTripEnergyKwh = vehicle.batteryCapacityKwh *
            ((vehicle.startingBatteryPercent - vehicle.targetArrivalBatteryPercent) / 100.0)
        val suggestedMaxSafeDistanceKm =
            max(0.0, (safeTripEnergyKwh - elevationEnergyKwh) / adjustedConsumptionPerKm)
        val safety = when {
            arrivalBatteryPercent >= vehicle.targetArrivalBatteryPercent + 5.0 -> TripSafety.Safe
            arrivalBatteryPercent >= vehicle.targetArrivalBatteryPercent -> TripSafety.Marginal
            else -> TripSafety.NotRecommended
        }

        return RangeCalculationResult(
            totalEnergyKwh = totalEnergyKwh,
            estimatedConsumptionKwhPer100Km = adjustedConsumptionPerKm * 100.0,
            estimatedArrivalBatteryPercent = arrivalBatteryPercent,
            estimatedRangeKm = estimatedRangeKm,
            suggestedMaxSafeDistanceKm = suggestedMaxSafeDistanceKm,
            chargeTarget = calculateChargeTarget(
                vehicle = vehicle,
                trip = trip,
                estimatedTripEnergyKwh = totalEnergyKwh,
            ),
            safety = safety,
            explanation = buildExplanation(
                consumptionKwhPer100Km = consumptionKwhPer100Km,
                speedFactor = speedFactor,
                temperatureFactor = temperatureFactor,
                windFactor = windFactor,
                elevationEnergyKwh = elevationEnergyKwh,
                towingEnabled = trip.towingEnabled,
            ),
        )
    }

    private fun speedFactor(speedKmh: Double): Double {
        val factor = if (speedKmh >= 90.0) {
            1.0 + (speedKmh - 90.0) * 0.005
        } else {
            1.0 - (90.0 - speedKmh) * 0.002
        }
        return factor.coerceIn(0.85, 1.35)
    }

    private fun temperatureFactor(temperatureC: Double): Double = when {
        temperatureC < 5.0 -> 1.08
        temperatureC < 15.0 -> 1.04
        temperatureC <= 25.0 -> 1.0
        temperatureC > 30.0 -> 1.03
        else -> 1.0
    }

    private fun elevationEnergyKwh(elevationGainM: Double, towingEnabled: Boolean): Double {
        val massKg = if (towingEnabled) 3_200.0 else 2_200.0
        val gravity = 9.81
        val drivetrainEfficiency = 0.78
        return massKg * gravity * elevationGainM / drivetrainEfficiency / 3_600_000.0
    }

    private fun calculateChargeTarget(
        vehicle: VehicleProfile,
        trip: TripInput,
        estimatedTripEnergyKwh: Double,
    ): ChargeTargetResult {
        val requiredBatteryPercentForTrip = estimatedTripEnergyKwh / vehicle.batteryCapacityKwh * 100.0
        val requiredChargeToPercent = requiredBatteryPercentForTrip + trip.arrivalReservePercent
        val displayedChargeToPercent = requiredChargeToPercent.coerceIn(0.0, 100.0)
        val rawChargeNeededPercent = requiredChargeToPercent - trip.currentBatteryAtChargerPercent
        val chargeNeededPercent = max(0.0, rawChargeNeededPercent)
        val chargeNeededKwh = vehicle.batteryCapacityKwh * chargeNeededPercent / 100.0

        val status = when {
            rawChargeNeededPercent <= 0.0 -> ChargeTargetStatus.AlreadyEnoughCharge
            requiredChargeToPercent <= vehicle.preferredFastChargeMaxPercent -> ChargeTargetStatus.OptimalChargingStop
            requiredChargeToPercent <= 90.0 -> ChargeTargetStatus.ExtendedChargingRecommended
            requiredChargeToPercent <= 100.0 -> ChargeTargetStatus.LongChargingStop
            else -> ChargeTargetStatus.AdditionalStopRequired
        }

        val recommendation = when (status) {
            ChargeTargetStatus.AlreadyEnoughCharge ->
                "You already have enough charge to reach the destination with your reserve."
            ChargeTargetStatus.OptimalChargingStop ->
                "Charge to ${wholePercent(displayedChargeToPercent)}% and depart. This keeps you within the fastest charging window."
            ChargeTargetStatus.ExtendedChargingRecommended ->
                "Charge to ${wholePercent(displayedChargeToPercent)}%. This is above the ideal fast-charge window but still reasonable."
            ChargeTargetStatus.LongChargingStop ->
                "Charge to ${wholePercent(displayedChargeToPercent)}%. Charging may be significantly slower near the top of the battery."
            ChargeTargetStatus.AdditionalStopRequired ->
                "This leg is too long for the selected vehicle and conditions. Add another charging stop."
        }

        return ChargeTargetResult(
            requiredBatteryPercentForTrip = requiredBatteryPercentForTrip,
            requiredChargeToPercent = requiredChargeToPercent,
            displayedChargeToPercent = displayedChargeToPercent,
            chargeNeededPercent = chargeNeededPercent,
            chargeNeededKwh = chargeNeededKwh,
            arrivalReservePercent = trip.arrivalReservePercent,
            preferredFastChargeMinPercent = vehicle.preferredFastChargeMinPercent,
            preferredFastChargeMaxPercent = vehicle.preferredFastChargeMaxPercent,
            status = status,
            recommendation = recommendation,
        )
    }

    private fun buildExplanation(
        consumptionKwhPer100Km: Double,
        speedFactor: Double,
        temperatureFactor: Double,
        windFactor: Double,
        elevationEnergyKwh: Double,
        towingEnabled: Boolean,
    ): String {
        val factors = buildList {
            if (towingEnabled) add("towing profile used ${oneDecimal(consumptionKwhPer100Km)} kWh/100 km")
            if (!towingEnabled) add("everyday profile used ${oneDecimal(consumptionKwhPer100Km)} kWh/100 km")
            if (speedFactor > 1.02) add("higher cruising speed raised aerodynamic demand")
            if (speedFactor < 0.98) add("lower cruising speed reduced highway energy use")
            if (temperatureFactor > 1.0) add("temperature added an efficiency penalty")
            if (windFactor > 1.0) add("headwind increased effective road load")
            if (elevationEnergyKwh > 0.25) add("climbing added ${oneDecimal(elevationEnergyKwh)} kWh")
        }
        return if (factors.isEmpty()) {
            "Conditions are close to the baseline profile, so distance and vehicle efficiency drive the estimate."
        } else {
            "Main factors: ${factors.joinToString("; ")}."
        }
    }

    private fun oneDecimal(value: Double): String = String.format("%.1f", value)

    private fun wholePercent(value: Double): String = String.format("%.0f", value)
}
