package com.rangeiq.app.repository

import com.rangeiq.app.data.remote.GoogleMapsRouteService
import com.rangeiq.app.data.remote.RemoteRouteResult

class RouteRepository(
    private val googleMapsRouteService: GoogleMapsRouteService,
) {
    suspend fun planRoute(origin: String, destination: String): RemoteRouteResult =
        googleMapsRouteService.planRoute(origin, destination)
}
