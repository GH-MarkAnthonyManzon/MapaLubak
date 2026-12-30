package com.pupspc.mapalubak.state

import com.pupspc.mapalubak.data.model.DetectionRecord
import org.osmdroid.util.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.*

object RideStateManager {
    private val _isRideActive = MutableStateFlow(false)
    val isRideActive: StateFlow<Boolean> = _isRideActive.asStateFlow()

    private val _isDeviceConnected = MutableStateFlow(false)
    val isDeviceConnected: StateFlow<Boolean> = _isDeviceConnected.asStateFlow()

    private val _isSensorActive = MutableStateFlow(false)
    val isSensorActive: StateFlow<Boolean> = _isSensorActive.asStateFlow()

    private val _rideDurationSeconds = MutableStateFlow(0L)
    val rideDurationSeconds: StateFlow<Long> = _rideDurationSeconds.asStateFlow()

    private val _rideDistanceKm = MutableStateFlow(0.0)
    val rideDistanceKm: StateFlow<Double> = _rideDistanceKm.asStateFlow()

    private val _bumpCount = MutableStateFlow(0)
    val bumpCount: StateFlow<Int> = _bumpCount.asStateFlow()

    private val _routePoints = MutableStateFlow<List<GeoPoint>>(emptyList())
    val routePoints: StateFlow<List<GeoPoint>> = _routePoints.asStateFlow()

    private val _currentLocation = MutableStateFlow<GeoPoint?>(null)
    val currentLocation: StateFlow<GeoPoint?> = _currentLocation.asStateFlow()

    private val _severePotholes = MutableStateFlow<List<DetectionRecord>>(emptyList())
    val severePotholes: StateFlow<List<DetectionRecord>> = _severePotholes.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(true)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    fun setRideActive(active: Boolean) { _isRideActive.value = active }
    fun setDeviceConnected(connected: Boolean) { _isDeviceConnected.value = connected }
    fun setSensorActive(active: Boolean) { _isSensorActive.value = active }
    fun setNotificationsEnabled(enabled: Boolean) { _notificationsEnabled.value = enabled }

    fun incrementDuration() { _rideDurationSeconds.value += 1 }

    fun addRoutePoint(point: GeoPoint) {
        _currentLocation.value = point
        if (_isRideActive.value) {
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
    }

    fun resetRide() {
        _rideDurationSeconds.value = 0L
        _rideDistanceKm.value = 0.0
        _bumpCount.value = 0
        _routePoints.value = emptyList()
    }

    fun updateSeverePotholes(potholes: List<DetectionRecord>) {
        _severePotholes.value = potholes
    }

    fun calculateHaversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun incrementBumpCount() { _bumpCount.value += 1 }
}