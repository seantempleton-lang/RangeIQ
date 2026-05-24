package com.rangeiq.app

import android.content.Context
import com.rangeiq.app.BuildConfig
import com.rangeiq.app.data.local.RangeIqDatabase
import com.rangeiq.app.data.remote.GoogleMapsRouteService
import com.rangeiq.app.domain.calculation.RangeCalculator
import com.rangeiq.app.repository.RouteRepository
import com.rangeiq.app.repository.TripRepository
import com.rangeiq.app.repository.VehicleRepository

class AppContainer(context: Context) {
    private val database = RangeIqDatabase.create(context)
    val vehicleRepository = VehicleRepository(database.vehicleDao())
    val tripRepository = TripRepository(database.tripDao())
    val routeRepository = RouteRepository(GoogleMapsRouteService(BuildConfig.GOOGLE_MAPS_API_KEY))
    val rangeCalculator = RangeCalculator()
}
