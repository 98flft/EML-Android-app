package com.dpc.mobilefinance.repository

import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.core.app.ActivityCompat
import com.dpc.mobilefinance.api.ApiClient
import com.dpc.mobilefinance.api.LocationApiService
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.security.TokenManager
import com.dpc.mobilefinance.service.LocationTrackingService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.*

class LocationRepository(private val context: Context) {
    
    private val apiService: LocationApiService = ApiClient.apiService as LocationApiService
    private val geocoder = Geocoder(context, Locale.getDefault())
    
    suspend fun sendLocationUpdate(locationData: LocationData): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val locationUpdate = LocationUpdate(
                deviceId = deviceId,
                location = locationData,
                updateType = LocationUpdateType.REAL_TIME
            )
            
            val response = apiService.sendLocationUpdate("Bearer $token", locationUpdate)
            
            if (response.isSuccessful) {
                val result = response.body()
                Result.success(result?.success == true)
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getCurrentLocation(): Result<LocationData?> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val response = apiService.getCurrentLocation("Bearer $token", deviceId)
            
            if (response.isSuccessful) {
                val location = response.body()
                Result.success(location)
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getLocationHistory(
        startTime: Long,
        endTime: Long,
        limit: Int = 100,
        offset: Int = 0
    ): Result<LocationHistory> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val response = apiService.getLocationHistory(
                "Bearer $token",
                deviceId,
                startTime,
                endTime,
                limit,
                offset
            )
            
            if (response.isSuccessful) {
                val history = response.body()
                if (history != null) {
                    Result.success(history)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun createGeofence(geofenceData: GeofenceData): Result<GeofenceData> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = apiService.createGeofence("Bearer $token", geofenceData)
            
            if (response.isSuccessful) {
                val geofence = response.body()
                if (geofence != null) {
                    Result.success(geofence)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getGeofences(): Result<List<GeofenceData>> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val response = apiService.getGeofences("Bearer $token", deviceId)
            
            if (response.isSuccessful) {
                val geofences = response.body()
                if (geofences != null) {
                    Result.success(geofences)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateGeofence(geofenceId: String, geofenceData: GeofenceData): Result<GeofenceData> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = apiService.updateGeofence("Bearer $token", geofenceId, geofenceData)
            
            if (response.isSuccessful) {
                val geofence = response.body()
                if (geofence != null) {
                    Result.success(geofence)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun deleteGeofence(geofenceId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = apiService.deleteGeofence("Bearer $token", geofenceId)
            
            if (response.isSuccessful) {
                val result = response.body()
                Result.success(result?.success == true)
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun sendGeofenceEvent(geofenceEvent: GeofenceEvent): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = apiService.sendGeofenceEvent("Bearer $token", geofenceEvent)
            
            if (response.isSuccessful) {
                val result = response.body()
                Result.success(result?.success == true)
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getGeofenceEvents(
        startTime: Long? = null,
        endTime: Long? = null,
        limit: Int = 50,
        offset: Int = 0
    ): Result<List<GeofenceEvent>> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val response = apiService.getGeofenceEvents(
                "Bearer $token",
                deviceId,
                startTime,
                endTime,
                limit,
                offset
            )
            
            if (response.isSuccessful) {
                val events = response.body()
                if (events != null) {
                    Result.success(events)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun sendLocationAlert(locationAlert: LocationAlert): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = apiService.sendLocationAlert("Bearer $token", locationAlert)
            
            if (response.isSuccessful) {
                val result = response.body()
                Result.success(result?.success == true)
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getLocationAlerts(
        unreadOnly: Boolean = false,
        limit: Int = 50,
        offset: Int = 0
    ): Result<List<LocationAlert>> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val response = apiService.getLocationAlerts("Bearer $token", deviceId, unreadOnly, limit, offset)
            
            if (response.isSuccessful) {
                val alerts = response.body()
                if (alerts != null) {
                    Result.success(alerts)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun markAlertAsRead(alertId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = apiService.markAlertAsRead("Bearer $token", alertId)
            
            if (response.isSuccessful) {
                val result = response.body()
                Result.success(result?.success == true)
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getLocationSettings(): Result<LocationSettings> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val response = apiService.getLocationSettings("Bearer $token", deviceId)
            
            if (response.isSuccessful) {
                val settings = response.body()
                if (settings != null) {
                    Result.success(settings)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateLocationSettings(locationSettings: LocationSettings): Result<LocationSettings> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val response = apiService.updateLocationSettings("Bearer $token", deviceId, locationSettings)
            
            if (response.isSuccessful) {
                val settings = response.body()
                if (settings != null) {
                    Result.success(settings)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun sendEmergencyLocation(
        locationData: LocationData,
        emergencyType: String,
        message: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val emergencyRequest = EmergencyLocationRequest(
                deviceId = deviceId,
                location = locationData,
                emergencyType = emergencyType,
                message = message
            )
            
            val response = apiService.sendEmergencyLocation("Bearer $token", emergencyRequest)
            
            if (response.isSuccessful) {
                val result = response.body()
                Result.success(result?.success == true)
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getAddressFromLocation(latitude: Double, longitude: Double): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Use new Geocoder API for Android 13+
                if (geocoder.isPresent) {
                    val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                    if (addresses.isNotEmpty()) {
                        val address = addresses[0]
                        val addressString = buildString {
                            address.getAddressLine(0)?.let { append(it) }
                        }
                        Result.success(addressString)
                    } else {
                        Result.failure(Exception("No address found"))
                    }
                } else {
                    Result.failure(Exception("Geocoder not available"))
                }
            } else {
                // Use legacy Geocoder API
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                if (addresses.isNotEmpty()) {
                    val address = addresses[0]
                    val addressString = buildString {
                        address.getAddressLine(0)?.let { append(it) }
                    }
                    Result.success(addressString)
                } else {
                    Result.failure(Exception("No address found"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun checkLocationPermissions(): LocationPermissionStatus {
        val fineLocationGranted = ActivityCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        
        val coarseLocationGranted = ActivityCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        
        val backgroundLocationGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ActivityCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true // Not required for older versions
        }
        
        return LocationPermissionStatus(
            fineLocationGranted = fineLocationGranted,
            coarseLocationGranted = coarseLocationGranted,
            backgroundLocationGranted = backgroundLocationGranted
        )
    }
    
    fun startLocationTracking(locationSettings: LocationSettings? = null) {
        LocationTrackingService.startService(context, locationSettings)
    }
    
    fun stopLocationTracking() {
        LocationTrackingService.stopService(context)
    }
    
    fun isLocationTrackingActive(): Boolean {
        // This would typically check if the service is running
        // For now, return a default value
        return false
    }
    
    private fun getDeviceId(): String {
        return android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )
    }
    
    fun formatGeofenceType(type: GeofenceType): String {
        return when (type) {
            GeofenceType.HOME -> "Home"
            GeofenceType.OFFICE -> "Office"
            GeofenceType.RESTRICTED_AREA -> "Restricted Area"
            GeofenceType.ALLOWED_AREA -> "Allowed Area"
            GeofenceType.CUSTOM -> "Custom"
        }
    }
    
    fun formatGeofenceEventType(eventType: GeofenceEventType): String {
        return when (eventType) {
            GeofenceEventType.ENTER -> "Entered"
            GeofenceEventType.EXIT -> "Exited"
            GeofenceEventType.DWELL -> "Dwelling"
            GeofenceEventType.EXPIRED -> "Expired"
        }
    }
    
    fun formatLocationAlertType(alertType: LocationAlertType): String {
        return when (alertType) {
            LocationAlertType.GEOFENCE_ENTER -> "Geofence Enter"
            LocationAlertType.GEOFENCE_EXIT -> "Geofence Exit"
            LocationAlertType.LOCATION_LOST -> "Location Lost"
            LocationAlertType.BATTERY_LOW -> "Battery Low"
            LocationAlertType.UNAUTHORIZED_MOVEMENT -> "Unauthorized Movement"
            LocationAlertType.EMERGENCY_LOCATION -> "Emergency Location"
            LocationAlertType.TRACKING_DISABLED -> "Tracking Disabled"
            LocationAlertType.GEOFENCE_VIOLATION -> "Geofence Violation"
        }
    }
    
    fun getAlertSeverityColor(severity: AlertSeverity): Int {
        return when (severity) {
            AlertSeverity.LOW -> android.graphics.Color.parseColor("#4CAF50") // Green
            AlertSeverity.MEDIUM -> android.graphics.Color.parseColor("#FF9800") // Orange
            AlertSeverity.HIGH -> android.graphics.Color.parseColor("#F44336") // Red
            AlertSeverity.EMERGENCY -> android.graphics.Color.parseColor("#9C27B0") // Purple
        }
    }
}

