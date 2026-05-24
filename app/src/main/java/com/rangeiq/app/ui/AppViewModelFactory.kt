package com.rangeiq.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.rangeiq.app.domain.calculation.RangeCalculator
import com.rangeiq.app.repository.RouteRepository
import com.rangeiq.app.repository.TripRepository
import com.rangeiq.app.repository.VehicleRepository

class AppViewModelFactory(
    private val vehicleRepository: VehicleRepository,
    private val tripRepository: TripRepository,
    private val routeRepository: RouteRepository,
    private val rangeCalculator: RangeCalculator,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(VehicleSetupViewModel::class.java) ->
            VehicleSetupViewModel(vehicleRepository, rangeCalculator) as T
        modelClass.isAssignableFrom(TripCalculatorViewModel::class.java) ->
            TripCalculatorViewModel(vehicleRepository, tripRepository, routeRepository, rangeCalculator) as T
        else -> error("Unknown ViewModel class: ${modelClass.name}")
    }
}
