package com.rangeiq.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rangeiq.app.ui.VehicleSetupViewModel

@Composable
fun VehicleSetupScreen(
    viewModel: VehicleSetupViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ScreenFrame {
        item {
            Text(
                text = "Vehicle Setup",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        item { ErrorPanel(state.errors) }
        item {
            DashboardCard {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    TextFieldRow("Vehicle name", state.name, viewModel::updateName)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NumberField(
                            label = "Battery capacity",
                            value = state.batteryCapacityKwh,
                            onValueChange = viewModel::updateBatteryCapacity,
                            suffix = "kWh",
                            modifier = Modifier.weight(1f),
                        )
                        NumberField(
                            label = "Everyday usage",
                            value = state.everydayUsageKwhPer100Km,
                            onValueChange = viewModel::updateEverydayUsage,
                            suffix = "kWh/100 km",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NumberField(
                            label = "Towing usage",
                            value = state.towingUsageKwhPer100Km,
                            onValueChange = viewModel::updateTowingUsage,
                            suffix = "kWh/100 km",
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NumberField(
                            label = "Min usable",
                            value = state.minUsableBatteryPercent,
                            onValueChange = viewModel::updateMinUsable,
                            suffix = "%",
                            modifier = Modifier.weight(1f),
                        )
                        NumberField(
                            label = "Max usable",
                            value = state.maxUsableBatteryPercent,
                            onValueChange = viewModel::updateMaxUsable,
                            suffix = "%",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NumberField(
                            label = "Starting battery",
                            value = state.startingBatteryPercent,
                            onValueChange = viewModel::updateStartingBattery,
                            suffix = "%",
                            modifier = Modifier.weight(1f),
                        )
                        NumberField(
                            label = "Target arrival",
                            value = state.targetArrivalBatteryPercent,
                            onValueChange = viewModel::updateTargetArrival,
                            suffix = "%",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    ToggleRow(
                        title = "Towing mode",
                        checked = state.towingModeEnabled,
                        onCheckedChange = viewModel::updateTowingEnabled,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NumberField(
                            label = "Arrival reserve",
                            value = state.defaultArrivalReservePercent,
                            onValueChange = viewModel::updateDefaultArrivalReserve,
                            suffix = "%",
                            modifier = Modifier.weight(1f),
                        )
                        NumberField(
                            label = "Charger arrival",
                            value = state.defaultChargerArrivalPercent,
                            onValueChange = viewModel::updateDefaultChargerArrival,
                            suffix = "%",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NumberField(
                            label = "Fast-charge min",
                            value = state.preferredFastChargeMinPercent,
                            onValueChange = viewModel::updateFastChargeMin,
                            suffix = "%",
                            modifier = Modifier.weight(1f),
                        )
                        NumberField(
                            label = "Fast-charge max",
                            value = state.preferredFastChargeMaxPercent,
                            onValueChange = viewModel::updateFastChargeMax,
                            suffix = "%",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    state.savedMessage?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Back")
                        }
                        Button(
                            onClick = viewModel::saveVehicle,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Save Vehicle")
                        }
                    }
                }
            }
        }
    }
}
