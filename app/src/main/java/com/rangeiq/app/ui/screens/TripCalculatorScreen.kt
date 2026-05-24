package com.rangeiq.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rangeiq.app.domain.model.ChargeTargetResult
import com.rangeiq.app.domain.model.ChargeTargetStatus
import com.rangeiq.app.domain.model.RangeCalculationResult
import com.rangeiq.app.domain.model.TripSafety
import com.rangeiq.app.domain.model.VehicleProfile
import com.rangeiq.app.ui.RoutePreview
import com.rangeiq.app.ui.TripCalculatorViewModel

@Composable
fun TripCalculatorScreen(
    viewModel: TripCalculatorViewModel,
    onBack: () -> Unit,
    onVehicleSetup: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            readLastDeviceLocation(context, viewModel)
        } else {
            viewModel.showLocationError("Location permission was denied.")
        }
    }

    ScreenFrame {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Plan Trip",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Select vehicle, battery, location, destination, and towing mode.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                )
            }
        }
        item { ErrorPanel(state.errors) }
        item {
            DashboardCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text("Vehicle", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    VehiclePicker(
                        vehicles = state.vehicles,
                        selectedVehicleId = state.selectedVehicleId,
                        onSelect = viewModel::selectVehicle,
                    )
                    Metric(
                        label = "Battery size",
                        value = "${state.vehicle.batteryCapacityKwh.oneDecimal()} kWh",
                    )
                    NumberField(
                        label = "Current battery",
                        value = state.currentBatteryPercent,
                        onValueChange = viewModel::updateCurrentBattery,
                        suffix = "%",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextFieldRow(
                            label = "Current location",
                            value = state.currentLocation,
                            onValueChange = viewModel::updateCurrentLocation,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                                    readLastDeviceLocation(context, viewModel)
                                } else {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                }
                            },
                            modifier = Modifier.align(Alignment.CenterVertically),
                        ) {
                            Text("Get")
                        }
                    }
                    TextFieldRow(
                        label = "Destination",
                        value = state.destination,
                        onValueChange = viewModel::updateDestination,
                    )
                    Text(
                        text = "Enter an address, place name, plus code, or coordinates. Route and elevation use Google services when an API key is configured.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                    )
                    TowingRadioGroup(
                        towingEnabled = state.towingEnabled,
                        onTowingChange = viewModel::updateTowing,
                    )
                    NumberField(
                        label = "Arrival reserve",
                        value = state.arrivalReservePercent,
                        onValueChange = viewModel::updateArrivalReserve,
                        suffix = "%",
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = viewModel::calculate,
                            enabled = !state.isRouteLoading,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (state.isRouteLoading) "Searching route..." else "Search Route & Calculate")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                                Text("Back")
                            }
                            OutlinedButton(onClick = onVehicleSetup, modifier = Modifier.weight(1f)) {
                                Text("Vehicle Setup")
                            }
                        }
                    }
                }
            }
        }
        state.routePreview?.let { preview ->
            item {
                RoutePreviewCard(preview)
            }
        }
        state.result?.let { result ->
            item {
                ResultCard(result)
            }
            item {
                ChargeTargetCard(result.chargeTarget)
            }
        }
    }
}

@Composable
private fun VehiclePicker(
    vehicles: List<VehicleProfile>,
    selectedVehicleId: Long,
    onSelect: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        vehicles.forEach { vehicle ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RadioButton(
                    selected = vehicle.id == selectedVehicleId,
                    onClick = { onSelect(vehicle.id) },
                    colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary),
                )
                Column {
                    Text(vehicle.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${vehicle.batteryCapacityKwh.oneDecimal()} kWh battery",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TowingRadioGroup(
    towingEnabled: Boolean,
    onTowingChange: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Usage mode", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            RadioChoice("Everyday", selected = !towingEnabled, onClick = { onTowingChange(false) })
            RadioChoice("Towing", selected = towingEnabled, onClick = { onTowingChange(true) })
        }
    }
}

@Composable
private fun RadioChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary),
        )
        Text(label)
    }
}

@Composable
private fun RoutePreviewCard(preview: RoutePreview) {
    DashboardCard {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Route Estimate",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${preview.originLabel} to ${preview.destinationLabel}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Metric("Distance", "${preview.distanceKm.oneDecimal()} km", Modifier.weight(1f))
                Metric(
                    "Elevation difference",
                    preview.elevationDifferenceM?.signedMeters() ?: "Unknown",
                    Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Metric("Elevation gain", "${preview.elevationGainM.oneDecimal()} m", Modifier.weight(1f))
                Metric("Elevation loss", "${preview.elevationLossM.oneDecimal()} m", Modifier.weight(1f))
            }
            preview.durationSeconds?.let {
                Metric("Drive time", it.durationLabel())
            }
            Metric("Estimated usage rate", "${preview.estimatedUsageKwhPer100Km.oneDecimal()} kWh/100 km")
            preview.elevationSource?.let {
                Text(
                    text = "Elevation source: $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                )
            }
        }
    }
}

@Composable
private fun ChargeTargetCard(chargeTarget: ChargeTargetResult) {
    DashboardCard {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Charge Target",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            AssistChip(
                onClick = {},
                label = { Text(chargeTarget.status.label()) },
            )
            Text(
                text = chargeTarget.chargeNeededNowRecommendation(),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = chargeTarget.mainRecommendation(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = chargeTarget.secondaryRecommendation(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Metric("Charge needed now", "${chargeTarget.chargeNeededPercent.oneDecimal()}%", Modifier.weight(1f))
                Metric("Charge to", "${chargeTarget.displayedChargeToPercent.oneDecimal()}%", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Metric("Energy to add", "${chargeTarget.chargeNeededKwh.oneDecimal()} kWh", Modifier.weight(1f))
                Metric("Arrival reserve", "${chargeTarget.arrivalReservePercent.oneDecimal()}%", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ResultCard(result: RangeCalculationResult) {
    DashboardCard {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AssistChip(
                onClick = {},
                label = { Text(result.safety.label()) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Metric("Energy required", "${result.totalEnergyKwh.oneDecimal()} kWh", Modifier.weight(1f))
                Metric("Consumption", "${result.estimatedConsumptionKwhPer100Km.oneDecimal()} kWh/100 km", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Metric("Arrival battery", "${result.estimatedArrivalBatteryPercent.oneDecimal()}%", Modifier.weight(1f))
                Metric("Suggested safe max", "${result.suggestedMaxSafeDistanceKm.oneDecimal()} km", Modifier.weight(1f))
            }
            Metric("Estimated range from usable window", "${result.estimatedRangeKm.oneDecimal()} km")
            Text(
                text = result.explanation,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
            )
        }
    }
}

@Composable
private fun Metric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.64f),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            text = value,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

private fun TripSafety.label(): String = when (this) {
    TripSafety.Safe -> "Safe"
    TripSafety.Marginal -> "Marginal"
    TripSafety.NotRecommended -> "Not recommended"
}

private fun ChargeTargetStatus.label(): String = when (this) {
    ChargeTargetStatus.OptimalChargingStop -> "Optimal charging stop"
    ChargeTargetStatus.ExtendedChargingRecommended -> "Extended charging recommended"
    ChargeTargetStatus.LongChargingStop -> "Long charging stop"
    ChargeTargetStatus.AdditionalStopRequired -> "Additional stop required"
    ChargeTargetStatus.AlreadyEnoughCharge -> "Already enough charge"
}

private fun ChargeTargetResult.mainRecommendation(): String = when (status) {
    ChargeTargetStatus.AdditionalStopRequired ->
        "This leg requires ${requiredChargeToPercent.oneDecimal()}% battery including reserve. Add another charging stop."
    ChargeTargetStatus.AlreadyEnoughCharge ->
        "You already have enough charge to arrive with ${arrivalReservePercent.oneDecimal()}% remaining."
    else ->
        "Charge to ${displayedChargeToPercent.oneDecimal()}% to arrive with ${arrivalReservePercent.oneDecimal()}% remaining."
}

private fun ChargeTargetResult.chargeNeededNowRecommendation(): String = when (status) {
    ChargeTargetStatus.AlreadyEnoughCharge ->
        "You need 0.0% more charge right now."
    ChargeTargetStatus.AdditionalStopRequired ->
        "This leg needs more than a full battery including reserve."
    else ->
        "You need ${chargeNeededPercent.oneDecimal()}% more charge right now."
}

private fun ChargeTargetResult.secondaryRecommendation(): String = when (status) {
    ChargeTargetStatus.OptimalChargingStop ->
        "This is within the preferred ${preferredFastChargeMinPercent.oneDecimal()}-${preferredFastChargeMaxPercent.oneDecimal()}% fast-charge window."
    ChargeTargetStatus.ExtendedChargingRecommended ->
        "This is above the ideal fast-charge window, so the final part of the charge may be slower."
    ChargeTargetStatus.LongChargingStop ->
        "Charging may be significantly slower near the top of the battery."
    ChargeTargetStatus.AdditionalStopRequired -> recommendation
    ChargeTargetStatus.AlreadyEnoughCharge -> recommendation
}

private fun Double.oneDecimal(): String = String.format("%.1f", this)
private fun Double.signedMeters(): String = if (this >= 0.0) "+${oneDecimal()} m" else "${oneDecimal()} m"
private fun Long.durationLabel(): String {
    val hours = this / 3600
    val minutes = (this % 3600) / 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

private fun readLastDeviceLocation(context: Context, viewModel: TripCalculatorViewModel) {
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
    ) {
        viewModel.showLocationError("Location permission is required to use device location.")
        return
    }
    val location = locationManager.getBestLastKnownLocation()
    if (location == null) {
        viewModel.showLocationError("No device location is available yet. Try opening Maps briefly, then tap Get again.")
    } else {
        viewModel.useDeviceLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            altitudeM = if (location.hasAltitude()) location.altitude else null,
        )
    }
}

private fun LocationManager.getBestLastKnownLocation(): Location? {
    val locations = getProviders(true).mapNotNull { provider ->
        runCatching { getLastKnownLocation(provider) }.getOrNull()
    }
    return locations.maxByOrNull { it.time }
}
