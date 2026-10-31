package com.pupspc.mapalubak.data.model

data class UserRecord(
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val dpwhConsent: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class RoutePoint(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

data class RideRecord(
    val userId: String = "",
    val startTime: Long = 0L,
    val endTime: Long = 0L,
    val distanceKm: Double = 0.0,
    val durationMin: Long = 0L,
    val bumpCount: Int = 0,
    val routePoints: List<RoutePoint> = emptyList(),
    val syncStatus: String = "Pending"
)

data class DetectionRecord(
    val userId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val endLatitude: Double? = null,
    val endLongitude: Double? = null,
    val severity: String = "",
    val timestamp: Long = 0L,
    val roadName: String = ""
)