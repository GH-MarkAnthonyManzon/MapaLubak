package com.pupspc.mapalubak.state

import org.osmdroid.util.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.*

object RideStateManager {
    private val _isRideActive = MutableStateFlow(false)
    val isRideActive: StateFlow<Boolean> = _isRideActive.asStateFlow()

    private val _rideDurationSeconds = MutableStateFlow(0L)
    val rideDurationSeconds: StateFlow<Long> = _rideDurationSeconds.asStateFlow()

    private val _rideDistanceKm = MutableStateFlow(0.0)
    val rideDistanceKm: StateFlow<Double> = _rideDistanceKm.asStateFlow()

    private val _routePoints = MutableStateFlow<List<GeoPoint>>(emptyList())
    val routePoints: StateFlow<List<GeoPoint>> = _routePoints.asStateFlow()

    fun setRideActive(active: Boolean) {
        _isRideActive.value = active
    }

    fun incrementDuration() {
        _rideDurationSeconds.value += 1
    }

    fun addRoutePoint(point: GeoPoint) {
        val currentList = _routePoints.value
        if (currentList.isNotEmpty()) {
            val lastPoint = currentList.last()
            val distance = calculateHaversineDistance(
                lastPoint.latitude, lastPoint.longitude,
                point.latitude, point.longitude
            )
            _rideDistanceKm.value += distance
        }
        _routePoints.value = currentList + point
    }

    fun resetRide() {
        _rideDurationSeconds.value = 0L
        _rideDistanceKm.value = 0.0
        _routePoints.value = emptyList()
    }

    private fun calculateHaversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0 // Radius of earth in kilometers
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
