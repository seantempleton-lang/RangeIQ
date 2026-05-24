package com.rangeiq.app.data.remote

data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
)

data class ResolvedPlace(
    val input: String,
    val formattedAddress: String,
    val point: RoutePoint,
)

data class ElevationAnalysis(
    val startElevationM: Double?,
    val endElevationM: Double?,
    val elevationDifferenceM: Double?,
    val elevationGainM: Double,
    val elevationLossM: Double,
    val minElevationM: Double?,
    val maxElevationM: Double?,
    val sampleCount: Int,
    val source: String,
)

data class RemoteRouteResult(
    val origin: ResolvedPlace,
    val destination: ResolvedPlace,
    val distanceMeters: Int,
    val durationSeconds: Long?,
    val encodedPolyline: String?,
    val elevation: ElevationAnalysis?,
) {
    val distanceKm: Double = distanceMeters / 1000.0
}

fun parseCoordinateInput(value: String): RoutePoint? {
    val parts = value.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    if (parts.size < 2) return null
    val latitude = parts[0].toDoubleOrNull() ?: return null
    val longitude = parts[1].toDoubleOrNull() ?: return null
    if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null
    return RoutePoint(latitude, longitude)
}
