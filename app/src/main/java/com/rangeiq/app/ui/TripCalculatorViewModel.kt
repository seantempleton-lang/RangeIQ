package com.rangeiq.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rangeiq.app.data.local.toEntity
import com.rangeiq.app.data.remote.RemoteRouteResult
import com.rangeiq.app.domain.calculation.RangeCalculator
import com.rangeiq.app.domain.model.RangeCalculationResult
import com.rangeiq.app.domain.model.TripInput
import com.rangeiq.app.domain.model.VehicleProfile
import com.rangeiq.app.repository.RouteRepository
import com.rangeiq.app.repository.TripRepository
import com.rangeiq.app.repository.VehicleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TripCalculatorUiState(
    val vehicles: List<VehicleProfile> = emptyList(),
    val selectedVehicleId: Long = 0,
    val vehicle: VehicleProfile = VehicleProfile(),
    val currentBatteryPercent: String = VehicleProfile().defaultChargerArrivalPercent.clean(),
    val currentLocation: String = "",
    val destination: String = "",
    val towingEnabled: Boolean = false,
    val arrivalReservePercent: String = TripInput().arrivalReservePercent.clean(),
    val routePreview: RoutePreview? = null,
    val isRouteLoading: Boolean = false,
    val result: RangeCalculationResult? = null,
    val errors: List<String> = emptyList(),
)

data class RoutePreview(
    val distanceKm: Double,
    val elevationDifferenceM: Double?,
    val elevationGainM: Double,
    val elevationLossM: Double,
    val durationSeconds: Long?,
    val originLabel: String,
    val destinationLabel: String,
    val elevationSource: String?,
    val estimatedUsageKwhPer100Km: Double,
)

class TripCalculatorViewModel(
    private val vehicleRepository: VehicleRepository,
    private val tripRepository: TripRepository,
    private val routeRepository: RouteRepository,
    private val rangeCalculator: RangeCalculator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(TripCalculatorUiState())
    val uiState: StateFlow<TripCalculatorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            vehicleRepository.ensureSampleVehicle()
            vehicleRepository.vehicles.collectLatest { vehicles ->
                val current = _uiState.value
                val selected = vehicles.firstOrNull { it.id == current.selectedVehicleId } ?: vehicles.firstOrNull()
                if (selected != null) {
                    _uiState.update {
                    it.copy(
                        vehicles = vehicles,
                        selectedVehicleId = selected.id,
                        vehicle = selected,
                        currentBatteryPercent = selected.defaultChargerArrivalPercent.clean(),
                        arrivalReservePercent = selected.defaultArrivalReservePercent.clean(),
                        towingEnabled = selected.towingModeEnabled,
                    ).withUpdatedUsageRate()
                }
            }
        }
        }
    }

    fun selectVehicle(id: Long) = update {
        val selected = vehicles.firstOrNull { it.id == id } ?: vehicle
        copy(
            selectedVehicleId = selected.id,
            vehicle = selected,
            currentBatteryPercent = selected.defaultChargerArrivalPercent.clean(),
            arrivalReservePercent = selected.defaultArrivalReservePercent.clean(),
            towingEnabled = selected.towingModeEnabled,
        )
    }

    fun updateCurrentBattery(value: String) = update { copy(currentBatteryPercent = value) }
    fun updateCurrentLocation(value: String) = update { copy(currentLocation = value) }
    fun updateDestination(value: String) = update { copy(destination = value) }
    fun updateTowing(value: Boolean) = update { copy(towingEnabled = value).withUpdatedUsageRate() }
    fun updateArrivalReserve(value: String) = update { copy(arrivalReservePercent = value) }

    fun useDeviceLocation(latitude: Double, longitude: Double, altitudeM: Double?) {
        val locationText = if (altitudeM != null) {
            "${latitude.sixDecimals()},${longitude.sixDecimals()},${altitudeM.oneDecimal()}"
        } else {
            "${latitude.sixDecimals()},${longitude.sixDecimals()}"
        }
        update { copy(currentLocation = locationText) }
    }

    fun showLocationError(message: String) {
        _uiState.update { it.copy(errors = listOf(message), result = null) }
    }

    fun calculate() {
        val current = _uiState.value
        val parseErrors = current.parseErrors()
        if (parseErrors.isNotEmpty()) {
            _uiState.update { it.copy(errors = parseErrors, result = null, routePreview = null) }
            return
        }

        _uiState.update { it.copy(isRouteLoading = true, errors = emptyList(), result = null) }
        viewModelScope.launch {
            runCatching {
                routeRepository.planRoute(current.currentLocation, current.destination)
            }.onSuccess { route ->
                val latest = _uiState.value
                val preview = route.toRoutePreview(latest)
                val trip = latest.toTripInput(preview)
                val errors = rangeCalculator.validateTrip(trip).errors + rangeCalculator.validateVehicle(latest.vehicle).errors
                if (errors.isNotEmpty()) {
                    _uiState.update { it.copy(errors = errors, result = null, routePreview = preview, isRouteLoading = false) }
                    return@launch
                }

                val result = rangeCalculator.calculate(latest.vehicle, trip)
                _uiState.update {
                    it.copy(
                        routePreview = preview,
                        result = result,
                        errors = emptyList(),
                        isRouteLoading = false,
                    )
                }
                tripRepository.saveTrip(trip.toEntity(latest.vehicle.id, result))
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        errors = listOf(error.message ?: "Route search failed."),
                        result = null,
                        routePreview = null,
                        isRouteLoading = false,
                    )
                }
            }
        }
    }

    private fun update(block: TripCalculatorUiState.() -> TripCalculatorUiState) {
        _uiState.update { it.block().copy(errors = emptyList(), result = null, routePreview = null) }
    }
}

private fun TripCalculatorUiState.toTripInput(preview: RoutePreview): TripInput = TripInput(
    distanceKm = preview.distanceKm,
    elevationGainM = preview.elevationGainM,
    averageSpeedKmh = 90.0,
    outsideTemperatureC = 20.0,
    headwindKmh = 0.0,
    towingEnabled = towingEnabled,
    currentBatteryAtChargerPercent = currentBatteryPercent.toDoubleOrNull() ?: -1.0,
    arrivalReservePercent = arrivalReservePercent.toDoubleOrNull() ?: -1.0,
)

private fun TripCalculatorUiState.parseErrors(): List<String> = buildList {
    if (currentBatteryPercent.toDoubleOrNull() == null) add("Current battery must be a number.")
    if (arrivalReservePercent.toDoubleOrNull() == null) add("Arrival reserve must be a number.")
    if (currentLocation.isBlank()) add("Current location is required.")
    if (destination.isBlank()) add("Destination is required.")
}

private fun RemoteRouteResult.toRoutePreview(state: TripCalculatorUiState): RoutePreview = RoutePreview(
    distanceKm = distanceKm,
    elevationDifferenceM = elevation?.elevationDifferenceM,
    elevationGainM = elevation?.elevationGainM ?: 0.0,
    elevationLossM = elevation?.elevationLossM ?: 0.0,
    durationSeconds = durationSeconds,
    originLabel = origin.formattedAddress,
    destinationLabel = destination.formattedAddress,
    elevationSource = elevation?.source,
    estimatedUsageKwhPer100Km = state.usageRate(),
)

private fun TripCalculatorUiState.withUpdatedUsageRate(): TripCalculatorUiState = copy(
    routePreview = routePreview?.copy(estimatedUsageKwhPer100Km = usageRate()),
)

private fun TripCalculatorUiState.usageRate(): Double = if (towingEnabled) {
    vehicle.towingUsageKwhPer100Km
} else {
    vehicle.everydayUsageKwhPer100Km
}

private fun Double.clean(): String = if (this % 1.0 == 0.0) toInt().toString() else toString()
private fun Double.oneDecimal(): String = String.format("%.1f", this)
private fun Double.sixDecimals(): String = String.format("%.6f", this)
