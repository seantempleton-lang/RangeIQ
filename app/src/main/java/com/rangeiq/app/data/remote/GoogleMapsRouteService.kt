package com.rangeiq.app.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class GoogleMapsRouteService(
    private val apiKey: String,
) {
    suspend fun planRoute(
        originInput: String,
        destinationInput: String,
        samples: Int = 100,
    ): RemoteRouteResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            error("Google Maps API key is not configured. Add GOOGLE_MAPS_API_KEY to local.properties.")
        }

        val origin = resolvePlace(originInput)
        val destination = resolvePlace(destinationInput)
        val routeJson = computeRoute(origin.point, destination.point)
        val route = routeJson.getJSONArray("routes").getJSONObject(0)
        val distanceMeters = route.getInt("distanceMeters")
        val durationSeconds = route.optString("duration")
            .removeSuffix("s")
            .toDoubleOrNull()
            ?.toLong()
        val encodedPolyline = route
            .optJSONObject("polyline")
            ?.optString("encodedPolyline")
            ?.takeIf { it.isNotBlank() }
        val elevation = encodedPolyline?.let { fetchElevationAnalysis(it, samples) }

        RemoteRouteResult(
            origin = origin,
            destination = destination,
            distanceMeters = distanceMeters,
            durationSeconds = durationSeconds,
            encodedPolyline = encodedPolyline,
            elevation = elevation,
        )
    }

    private fun resolvePlace(input: String): ResolvedPlace {
        val coordinate = parseCoordinateInput(input)
        if (coordinate != null) {
            return ResolvedPlace(
                input = input,
                formattedAddress = "${coordinate.latitude.sixDecimals()}, ${coordinate.longitude.sixDecimals()}",
                point = coordinate,
            )
        }

        val encodedAddress = URLEncoder.encode(input, Charsets.UTF_8.name())
        val url = "https://maps.googleapis.com/maps/api/geocode/json?address=$encodedAddress&key=$apiKey"
        val json = JSONObject(get(url))
        val status = json.optString("status")
        if (status != "OK") {
            error("Google Geocoding failed for \"$input\": $status")
        }
        val result = json.getJSONArray("results").getJSONObject(0)
        val location = result.getJSONObject("geometry").getJSONObject("location")
        return ResolvedPlace(
            input = input,
            formattedAddress = result.optString("formatted_address", input),
            point = RoutePoint(
                latitude = location.getDouble("lat"),
                longitude = location.getDouble("lng"),
            ),
        )
    }

    private fun computeRoute(origin: RoutePoint, destination: RoutePoint): JSONObject {
        val body = JSONObject()
            .put("origin", JSONObject().put("location", origin.toLatLngJson()))
            .put("destination", JSONObject().put("location", destination.toLatLngJson()))
            .put("travelMode", "DRIVE")
            .put("routingPreference", "TRAFFIC_UNAWARE")
            .put("computeAlternativeRoutes", false)
            .put("polylineQuality", "HIGH_QUALITY")
            .put("polylineEncoding", "ENCODED_POLYLINE")

        val json = JSONObject(
            post(
                url = "https://routes.googleapis.com/directions/v2:computeRoutes",
                body = body.toString(),
                headers = mapOf(
                    "Content-Type" to "application/json",
                    "X-Goog-Api-Key" to apiKey,
                    "X-Goog-FieldMask" to "routes.distanceMeters,routes.duration,routes.polyline.encodedPolyline",
                ),
            ),
        )
        if (!json.has("routes") || json.getJSONArray("routes").length() == 0) {
            error("Google Routes did not return a drive route.")
        }
        return json
    }

    private fun fetchElevationAnalysis(encodedPolyline: String, samples: Int): ElevationAnalysis {
        val encodedPath = URLEncoder.encode("enc:$encodedPolyline", Charsets.UTF_8.name())
        val url = "https://maps.googleapis.com/maps/api/elevation/json?path=$encodedPath&samples=$samples&key=$apiKey"
        val json = JSONObject(get(url))
        val status = json.optString("status")
        if (status != "OK") {
            error("Google Elevation failed: $status")
        }
        val results = json.getJSONArray("results")
        val elevations = (0 until results.length()).map { index ->
            results.getJSONObject(index).getDouble("elevation")
        }
        return elevations.toElevationAnalysis()
    }

    private fun List<Double>.toElevationAnalysis(): ElevationAnalysis {
        if (isEmpty()) {
            return ElevationAnalysis(
                startElevationM = null,
                endElevationM = null,
                elevationDifferenceM = null,
                elevationGainM = 0.0,
                elevationLossM = 0.0,
                minElevationM = null,
                maxElevationM = null,
                sampleCount = 0,
                source = "Google Elevation API",
            )
        }
        var gain = 0.0
        var loss = 0.0
        zipWithNext().forEach { (a, b) ->
            val delta = b - a
            if (delta > 0.0) gain += delta else loss += -delta
        }
        return ElevationAnalysis(
            startElevationM = first(),
            endElevationM = last(),
            elevationDifferenceM = last() - first(),
            elevationGainM = gain,
            elevationLossM = loss,
            minElevationM = minOrNull(),
            maxElevationM = maxOrNull(),
            sampleCount = size,
            source = "Google Elevation API",
        )
    }

    private fun RoutePoint.toLatLngJson(): JSONObject = JSONObject()
        .put(
            "latLng",
            JSONObject()
                .put("latitude", latitude)
                .put("longitude", longitude),
        )

    private fun get(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        return connection.readResponse()
    }

    private fun post(url: String, body: String, headers: Map<String, String>): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        headers.forEach { (key, value) -> connection.setRequestProperty(key, value) }
        connection.doOutput = true
        OutputStreamWriter(connection.outputStream).use { it.write(body) }
        return connection.readResponse()
    }

    private fun HttpURLConnection.readResponse(): String {
        val stream = if (responseCode in 200..299) inputStream else errorStream
        val response = BufferedReader(InputStreamReader(stream)).use { it.readText() }
        if (responseCode !in 200..299) {
            error("Google Maps request failed with HTTP $responseCode: $response")
        }
        return response
    }
}

private fun Double.sixDecimals(): String = String.format("%.6f", this)
