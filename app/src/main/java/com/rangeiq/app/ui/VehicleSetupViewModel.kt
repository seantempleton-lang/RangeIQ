package com.rangeiq.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rangeiq.app.domain.calculation.RangeCalculator
import com.rangeiq.app.domain.model.VehicleProfile
import com.rangeiq.app.repository.VehicleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VehicleSetupUiState(
    val id: Long = 0,
    val name: String = "",
    val batteryCapacityKwh: String = "",
    val minUsableBatteryPercent: String = "",
    val maxUsableBatteryPercent: String = "",
    val startingBatteryPercent: String = "",
    val targetArrivalBatteryPercent: String = "",
    val baselineConsumptionKwhPer100Km: String = "",
    val everydayUsageKwhPer100Km: String = "",
    val towingUsageKwhPer100Km: String = "",
    val towingModeEnabled: Boolean = false,
    val towingMultiplier: String = "",
    val defaultArrivalReservePercent: String = "",
    val preferredFastChargeMinPercent: String = "",
    val preferredFastChargeMaxPercent: String = "",
    val defaultChargerArrivalPercent: String = "",
    val errors: List<String> = emptyList(),
    val savedMessage: String? = null,
)

class VehicleSetupViewModel(
    private val vehicleRepository: VehicleRepository,
    private val rangeCalculator: RangeCalculator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(VehicleProfile().toUiState())
    val uiState: StateFlow<VehicleSetupUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            vehicleRepository.ensureSampleVehicle()
            vehicleRepository.activeVehicle.collectLatest { vehicle ->
                _uiState.value = vehicle.toUiState()
            }
        }
    }

    fun updateName(value: String) = update { copy(name = value, savedMessage = null) }
    fun updateBatteryCapacity(value: String) = update { copy(batteryCapacityKwh = value, savedMessage = null) }
    fun updateMinUsable(value: String) = update { copy(minUsableBatteryPercent = value, savedMessage = null) }
    fun updateMaxUsable(value: String) = update { copy(maxUsableBatteryPercent = value, savedMessage = null) }
    fun updateStartingBattery(value: String) = update { copy(startingBatteryPercent = value, savedMessage = null) }
    fun updateTargetArrival(value: String) = update { copy(targetArrivalBatteryPercent = value, savedMessage = null) }
    fun updateBaselineConsumption(value: String) = update { copy(baselineConsumptionKwhPer100Km = value, savedMessage = null) }
    fun updateEverydayUsage(value: String) = update { copy(everydayUsageKwhPer100Km = value, savedMessage = null) }
    fun updateTowingUsage(value: String) = update { copy(towingUsageKwhPer100Km = value, savedMessage = null) }
    fun updateTowingEnabled(value: Boolean) = update { copy(towingModeEnabled = value, savedMessage = null) }
    fun updateTowingMultiplier(value: String) = update { copy(towingMultiplier = value, savedMessage = null) }
    fun updateDefaultArrivalReserve(value: String) = update { copy(defaultArrivalReservePercent = value, savedMessage = null) }
    fun updateFastChargeMin(value: String) = update { copy(preferredFastChargeMinPercent = value, savedMessage = null) }
    fun updateFastChargeMax(value: String) = update { copy(preferredFastChargeMaxPercent = value, savedMessage = null) }
    fun updateDefaultChargerArrival(value: String) = update { copy(defaultChargerArrivalPercent = value, savedMessage = null) }

    fun saveVehicle() {
        val vehicle = _uiState.value.toVehicleProfile()
        val parseErrors = _uiState.value.parseErrors()
        val validation = rangeCalculator.validateVehicle(vehicle)
        val errors = parseErrors + validation.errors
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(errors = errors, savedMessage = null) }
            return
        }

        viewModelScope.launch {
            vehicleRepository.saveVehicle(vehicle)
            _uiState.update { it.copy(errors = emptyList(), savedMessage = "Vehicle profile saved locally.") }
        }
    }

    private fun update(block: VehicleSetupUiState.() -> VehicleSetupUiState) {
        _uiState.update { it.block().copy(errors = emptyList()) }
    }
}

private fun VehicleProfile.toUiState(): VehicleSetupUiState = VehicleSetupUiState(
    id = id,
    name = name,
    batteryCapacityKwh = batteryCapacityKwh.clean(),
    minUsableBatteryPercent = minUsableBatteryPercent.clean(),
    maxUsableBatteryPercent = maxUsableBatteryPercent.clean(),
    startingBatteryPercent = startingBatteryPercent.clean(),
    targetArrivalBatteryPercent = targetArrivalBatteryPercent.clean(),
    baselineConsumptionKwhPer100Km = baselineConsumptionKwhPer100Km.clean(),
    everydayUsageKwhPer100Km = everydayUsageKwhPer100Km.clean(),
    towingUsageKwhPer100Km = towingUsageKwhPer100Km.clean(),
    towingModeEnabled = towingModeEnabled,
    towingMultiplier = towingMultiplier.clean(),
    defaultArrivalReservePercent = defaultArrivalReservePercent.clean(),
    preferredFastChargeMinPercent = preferredFastChargeMinPercent.clean(),
    preferredFastChargeMaxPercent = preferredFastChargeMaxPercent.clean(),
    defaultChargerArrivalPercent = defaultChargerArrivalPercent.clean(),
)

private fun VehicleSetupUiState.toVehicleProfile(): VehicleProfile = VehicleProfile(
    id = id,
    name = name.trim(),
    batteryCapacityKwh = batteryCapacityKwh.toDoubleOrNull() ?: 0.0,
    minUsableBatteryPercent = minUsableBatteryPercent.toDoubleOrNull() ?: -1.0,
    maxUsableBatteryPercent = maxUsableBatteryPercent.toDoubleOrNull() ?: -1.0,
    startingBatteryPercent = startingBatteryPercent.toDoubleOrNull() ?: -1.0,
    targetArrivalBatteryPercent = targetArrivalBatteryPercent.toDoubleOrNull() ?: -1.0,
    baselineConsumptionKwhPer100Km = baselineConsumptionKwhPer100Km.toDoubleOrNull() ?: 0.0,
    everydayUsageKwhPer100Km = everydayUsageKwhPer100Km.toDoubleOrNull() ?: 0.0,
    towingUsageKwhPer100Km = towingUsageKwhPer100Km.toDoubleOrNull() ?: 0.0,
    towingModeEnabled = towingModeEnabled,
    towingMultiplier = towingMultiplier.toDoubleOrNull() ?: 0.0,
    defaultArrivalReservePercent = defaultArrivalReservePercent.toDoubleOrNull() ?: -1.0,
    preferredFastChargeMinPercent = preferredFastChargeMinPercent.toDoubleOrNull() ?: -1.0,
    preferredFastChargeMaxPercent = preferredFastChargeMaxPercent.toDoubleOrNull() ?: -1.0,
    defaultChargerArrivalPercent = defaultChargerArrivalPercent.toDoubleOrNull() ?: -1.0,
)

private fun VehicleSetupUiState.parseErrors(): List<String> = buildList {
    if (batteryCapacityKwh.toDoubleOrNull() == null) add("Battery capacity must be a number.")
    if (minUsableBatteryPercent.toDoubleOrNull() == null) add("Minimum usable battery must be a number.")
    if (maxUsableBatteryPercent.toDoubleOrNull() == null) add("Maximum usable battery must be a number.")
    if (startingBatteryPercent.toDoubleOrNull() == null) add("Starting battery must be a number.")
    if (targetArrivalBatteryPercent.toDoubleOrNull() == null) add("Target arrival battery must be a number.")
    if (baselineConsumptionKwhPer100Km.toDoubleOrNull() == null) add("Baseline consumption must be a number.")
    if (everydayUsageKwhPer100Km.toDoubleOrNull() == null) add("Everyday usage must be a number.")
    if (towingUsageKwhPer100Km.toDoubleOrNull() == null) add("Towing usage must be a number.")
    if (towingMultiplier.toDoubleOrNull() == null) add("Towing multiplier must be a number.")
    if (defaultArrivalReservePercent.toDoubleOrNull() == null) add("Default arrival reserve must be a number.")
    if (preferredFastChargeMinPercent.toDoubleOrNull() == null) add("Preferred fast-charge minimum must be a number.")
    if (preferredFastChargeMaxPercent.toDoubleOrNull() == null) add("Preferred fast-charge maximum must be a number.")
    if (defaultChargerArrivalPercent.toDoubleOrNull() == null) add("Default charger arrival battery must be a number.")
}

private fun Double.clean(): String = if (this % 1.0 == 0.0) toInt().toString() else toString()
