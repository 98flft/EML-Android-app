package com.dpc.mobilefinance.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val altitude: Double? = null,
    val speed: Float? = null,
    val bearing: Float? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val provider: String = "GPS",
    val address: String? = null,
    val batteryLevel: Int? = null,
    val isCharging: Boolean? = null,
    val networkType: String? = null
) : Parcelable

@Parcelize
data class GeofenceData(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radius: Float, // in meters
    val type: GeofenceType,
    val isActive: Boolean = true,
    val createdBy: String,
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long? = null,
    val description: String? = null,
    val alertMessage: String? = null,
    val notificationEnabled: Boolean = true,
    val autoLockEnabled: Boolean = false
) : Parcelable

enum class GeofenceType {
    HOME,                   // Home location
    OFFICE,                 // Office location
    RESTRICTED_AREA,        // Restricted/forbidden area
    ALLOWED_AREA,           // Allowed area only
    CUSTOM                  // Custom geofence
}

@Parcelize
data class GeofenceEvent(
    val id: String,
    val geofenceId: String,
    val deviceId: String,
    val eventType: GeofenceEventType,
    val location: LocationData,
    val timestamp: Long = System.currentTimeMillis(),
    val isProcessed: Boolean = false,
    val notificationSent: Boolean = false,
    val autoActionTaken: Boolean = false,
    val additionalData: Map<String, Any>? = null
) : Parcelable

enum class GeofenceEventType {
    ENTER,                  // Device entered geofence
    EXIT,                   // Device exited geofence
    DWELL,                  // Device dwelling in geofence
    EXPIRED                 // Geofence expired
}

@Parcelize
data class LocationUpdate(
    val deviceId: String,
    val location: LocationData,
    val updateType: LocationUpdateType,
    val isSignificant: Boolean = false,
    val batteryOptimized: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
) : Parcelable

enum class LocationUpdateType {
    REAL_TIME,              // Real-time location update
    PERIODIC,               // Periodic location update
    SIGNIFICANT_CHANGE,     // Significant location change
    GEOFENCE_TRIGGER,       // Triggered by geofence event
    MANUAL,                 // Manual location request
    EMERGENCY               // Emergency location request
}

@Parcelize
data class LocationSettings(
    val deviceId: String,
    val trackingEnabled: Boolean = true,
    val updateInterval: Long = 30000L, // 30 seconds
    val fastestUpdateInterval: Long = 10000L, // 10 seconds
    val smallestDisplacement: Float = 10f, // 10 meters
    val batteryOptimized: Boolean = true,
    val highAccuracy: Boolean = true,
    val backgroundTracking: Boolean = true,
    val geofencingEnabled: Boolean = true,
    val significantChangeDetection: Boolean = true,
    val emergencyTracking: Boolean = true,
    val maxLocationAge: Long = 300000L, // 5 minutes
    val locationTimeout: Long = 60000L, // 1 minute
    val lastUpdated: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class LocationAlert(
    val id: String,
    val deviceId: String,
    val alertType: LocationAlertType,
    val message: String,
    val location: LocationData? = null,
    val geofence: GeofenceData? = null,
    val severity: AlertSeverity,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val actionRequired: Boolean = false,
    val autoActionTaken: Boolean = false
) : Parcelable

enum class LocationAlertType {
    GEOFENCE_ENTER,         // Entered restricted area
    GEOFENCE_EXIT,          // Exited allowed area
    LOCATION_LOST,          // Lost GPS signal
    BATTERY_LOW,            // Low battery during tracking
    UNAUTHORIZED_MOVEMENT,  // Unauthorized movement detected
    EMERGENCY_LOCATION,     // Emergency location request
    TRACKING_DISABLED,      // Location tracking disabled
    GEOFENCE_VIOLATION      // Geofence violation
}

enum class AlertSeverity {
    LOW,                    // Informational
    MEDIUM,                 // Warning
    HIGH,                   // Critical
    EMERGENCY               // Emergency
}

@Parcelize
data class LocationHistory(
    val deviceId: String,
    val locations: List<LocationData>,
    val startTime: Long,
    val endTime: Long,
    val totalDistance: Double = 0.0, // in meters
    val averageSpeed: Double = 0.0, // in m/s
    val maxSpeed: Double = 0.0, // in m/s
    val geofenceEvents: List<GeofenceEvent> = emptyList(),
    val alerts: List<LocationAlert> = emptyList()
) : Parcelable

@Parcelize
data class LocationPermissionStatus(
    val fineLocationGranted: Boolean = false,
    val coarseLocationGranted: Boolean = false,
    val backgroundLocationGranted: Boolean = false,
    val lastChecked: Long = System.currentTimeMillis(),
    val permissionRationale: String? = null
) : Parcelable

