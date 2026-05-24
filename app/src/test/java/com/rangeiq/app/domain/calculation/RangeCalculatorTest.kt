package com.rangeiq.app.domain.calculation

import com.rangeiq.app.domain.model.TripInput
import com.rangeiq.app.domain.model.ChargeTargetStatus
import com.rangeiq.app.domain.model.TripSafety
import com.rangeiq.app.domain.model.VehicleProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RangeCalculatorTest {
    private val calculator = RangeCalculator()
    private val vehicle = VehicleProfile(
        batteryCapacityKwh = 77.4,
        minUsableBatteryPercent = 10.0,
        maxUsableBatteryPercent = 95.0,
        startingBatteryPercent = 80.0,
        targetArrivalBatteryPercent = 15.0,
        baselineConsumptionKwhPer100Km = 18.5,
        everydayUsageKwhPer100Km = 18.5,
        towingUsageKwhPer100Km = 55.0,
        towingMultiplier = 1.65,
    )

    @Test
    fun `baseline trip uses deterministic model`() {
        val result = calculator.calculate(
            vehicle = vehicle,
            trip = TripInput(
                distanceKm = 100.0,
                elevationGainM = 0.0,
                averageSpeedKmh = 90.0,
                outsideTemperatureC = 20.0,
                headwindKmh = 0.0,
                towingEnabled = false,
            ),
        )

        assertEquals(18.5, result.totalEnergyKwh, 0.001)
        assertEquals(18.5, result.estimatedConsumptionKwhPer100Km, 0.001)
        assertEquals(56.1, result.estimatedArrivalBatteryPercent, 0.1)
        assertEquals(355.6, result.estimatedRangeKm, 0.1)
        assertEquals(TripSafety.Safe, result.safety)
    }

    @Test
    fun `towing speed cold and wind penalties increase energy`() {
        val plain = calculator.calculate(
            vehicle = vehicle,
            trip = TripInput(distanceKm = 150.0, averageSpeedKmh = 90.0),
        )
        val demanding = calculator.calculate(
            vehicle = vehicle,
            trip = TripInput(
                distanceKm = 150.0,
                elevationGainM = 500.0,
                averageSpeedKmh = 110.0,
                outsideTemperatureC = 0.0,
                headwindKmh = 30.0,
                towingEnabled = true,
            ),
        )

        assertTrue(demanding.totalEnergyKwh > plain.totalEnergyKwh)
        assertTrue(demanding.estimatedConsumptionKwhPer100Km > plain.estimatedConsumptionKwhPer100Km)
        assertTrue(demanding.explanation.contains("towing profile"))
    }

    @Test
    fun `speed factor is clamped at high speeds`() {
        val result = calculator.calculate(
            vehicle = vehicle,
            trip = TripInput(
                distanceKm = 100.0,
                averageSpeedKmh = 200.0,
                elevationGainM = 0.0,
                outsideTemperatureC = 20.0,
                headwindKmh = 0.0,
            ),
        )

        assertEquals(18.5 * 1.35, result.totalEnergyKwh, 0.001)
    }

    @Test
    fun `invalid trip inputs are reported`() {
        val validation = calculator.validateTrip(
            TripInput(distanceKm = 0.0, elevationGainM = -1.0, averageSpeedKmh = 0.0, headwindKmh = -3.0),
        )

        assertEquals(4, validation.errors.size)
    }

    @Test
    fun `charge target less than eighty is optimal`() {
        val result = calculator.calculate(chargeVehicle(), chargeTrip(distanceKm = 300.0))

        assertEquals(70.0, result.chargeTarget.requiredChargeToPercent, 0.001)
        assertEquals(ChargeTargetStatus.OptimalChargingStop, result.chargeTarget.status)
    }

    @Test
    fun `charge target from eighty to ninety is extended but reasonable`() {
        val result = calculator.calculate(chargeVehicle(), chargeTrip(distanceKm = 380.0))

        assertEquals(86.0, result.chargeTarget.requiredChargeToPercent, 0.001)
        assertEquals(ChargeTargetStatus.ExtendedChargingRecommended, result.chargeTarget.status)
    }

    @Test
    fun `charge target from ninety to one hundred is a long charging stop`() {
        val result = calculator.calculate(chargeVehicle(), chargeTrip(distanceKm = 430.0))

        assertEquals(96.0, result.chargeTarget.requiredChargeToPercent, 0.001)
        assertEquals(ChargeTargetStatus.LongChargingStop, result.chargeTarget.status)
    }

    @Test
    fun `charge target over one hundred requires another stop`() {
        val result = calculator.calculate(chargeVehicle(), chargeTrip(distanceKm = 500.0))

        assertEquals(110.0, result.chargeTarget.requiredChargeToPercent, 0.001)
        assertEquals(100.0, result.chargeTarget.displayedChargeToPercent, 0.001)
        assertEquals(ChargeTargetStatus.AdditionalStopRequired, result.chargeTarget.status)
    }

    @Test
    fun `already enough battery reports no charge needed`() {
        val result = calculator.calculate(
            vehicle = chargeVehicle(),
            trip = chargeTrip(distanceKm = 200.0, currentBatteryAtChargerPercent = 60.0),
        )

        assertEquals(50.0, result.chargeTarget.requiredChargeToPercent, 0.001)
        assertEquals(0.0, result.chargeTarget.chargeNeededPercent, 0.001)
        assertEquals(0.0, result.chargeTarget.chargeNeededKwh, 0.001)
        assertEquals(ChargeTargetStatus.AlreadyEnoughCharge, result.chargeTarget.status)
    }

    @Test
    fun `custom reserve value changes required charge target`() {
        val result = calculator.calculate(
            vehicle = chargeVehicle(),
            trip = chargeTrip(distanceKm = 300.0, arrivalReservePercent = 15.0),
        )

        assertEquals(75.0, result.chargeTarget.requiredChargeToPercent, 0.001)
        assertEquals(15.0, result.chargeTarget.arrivalReservePercent, 0.001)
    }

    @Test
    fun `custom fast charge window changes optimal threshold`() {
        val result = calculator.calculate(
            vehicle = chargeVehicle(preferredFastChargeMinPercent = 15.0, preferredFastChargeMaxPercent = 75.0),
            trip = chargeTrip(distanceKm = 330.0),
        )

        assertEquals(76.0, result.chargeTarget.requiredChargeToPercent, 0.001)
        assertEquals(15.0, result.chargeTarget.preferredFastChargeMinPercent, 0.001)
        assertEquals(75.0, result.chargeTarget.preferredFastChargeMaxPercent, 0.001)
        assertEquals(ChargeTargetStatus.ExtendedChargingRecommended, result.chargeTarget.status)
    }

    private fun chargeVehicle(
        preferredFastChargeMinPercent: Double = 20.0,
        preferredFastChargeMaxPercent: Double = 80.0,
    ): VehicleProfile = VehicleProfile(
        batteryCapacityKwh = 100.0,
        minUsableBatteryPercent = 0.0,
        maxUsableBatteryPercent = 100.0,
        startingBatteryPercent = 100.0,
        targetArrivalBatteryPercent = 10.0,
        baselineConsumptionKwhPer100Km = 20.0,
        everydayUsageKwhPer100Km = 20.0,
        towingUsageKwhPer100Km = 55.0,
        preferredFastChargeMinPercent = preferredFastChargeMinPercent,
        preferredFastChargeMaxPercent = preferredFastChargeMaxPercent,
    )

    private fun chargeTrip(
        distanceKm: Double,
        currentBatteryAtChargerPercent: Double = 20.0,
        arrivalReservePercent: Double = 10.0,
    ): TripInput = TripInput(
        distanceKm = distanceKm,
        elevationGainM = 0.0,
        averageSpeedKmh = 90.0,
        outsideTemperatureC = 20.0,
        headwindKmh = 0.0,
        towingEnabled = false,
        currentBatteryAtChargerPercent = currentBatteryAtChargerPercent,
        arrivalReservePercent = arrivalReservePercent,
    )
}
