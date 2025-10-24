package com.dpc.mobilefinance.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.repository.LocationRepository
import kotlinx.coroutines.launch

class LocationViewModel(application: Application) : AndroidViewModel(application) {
    
    private val locationRepository = LocationRepository(application)
    
    private val _currentLocation = MutableLiveData<LocationData?>()
    val currentLocation: LiveData<LocationData?> = _currentLocation
    
    private val _locationHistory = MutableLiveData<LocationHistory>()
    val locationHistory: LiveData<LocationHistory> = _locationHistory
    
    private val _geofences = MutableLiveData<List<GeofenceData>>()
    val geofences: LiveData<List<GeofenceData>> = _geofences
    
    private val _geofenceEvents = MutableLiveData<List<GeofenceEvent>>()
    val geofenceEvents: LiveData<List<GeofenceEvent>> = _geofenceEvents
    
    private val _locationAlerts = MutableLiveData<List<LocationAlert>>()
    val locationAlerts: LiveData<List<LocationAlert>> = _locationAlerts
    
    private val _locationSettings = MutableLiveData<LocationSettings>()
    val locationSettings: LiveData<LocationSettings> = _locationSettings
    
    private val _permissionStatus = MutableLiveData<LocationPermissionStatus>()
    val permissionStatus: LiveData<LocationPermissionStatus> = _permissionStatus
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage
    
    private val _isTracking = MutableLiveData<Boolean>()
    val isTracking: LiveData<Boolean> = _isTracking
    
    init {
        checkLocationPermissions()
        loadLocationSettings()
        loadGeofences()
        loadGeofenceEvents()
        loadLocationAlerts()
    }
    
    fun checkLocationPermissions() {
        _permissionStatus.value = locationRepository.checkLocationPermissions()
    }
    
    fun loadCurrentLocation() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = locationRepository.getCurrentLocation()
                if (result.isSuccess) {
                    _currentLocation.value = result.getOrNull()
                } else {
                    _errorMessage.value = "Failed to get current location: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error getting current location: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadLocationHistory(startTime: Long, endTime: Long) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = locationRepository.getLocationHistory(startTime, endTime)
                if (result.isSuccess) {
                    _locationHistory.value = result.getOrNull()
                } else {
                    _errorMessage.value = "Failed to load location history: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading location history: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadLocationSettings() {
        viewModelScope.launch {
            try {
                val result = locationRepository.getLocationSettings()
                if (result.isSuccess) {
                    _locationSettings.value = result.getOrNull()
                } else {
                    // Use default settings if API call fails
                    _locationSettings.value = getDefaultLocationSettings()
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading location settings: ${e.message}"
                _locationSettings.value = getDefaultLocationSettings()
            }
        }
    }
    
    fun updateLocationSettings(locationSettings: LocationSettings) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = locationRepository.updateLocationSettings(locationSettings)
                if (result.isSuccess) {
                    _locationSettings.value = result.getOrNull()
                    _errorMessage.value = "Location settings updated successfully"
                } else {
                    _errorMessage.value = "Failed to update location settings: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error updating location settings: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun startLocationTracking() {
        val settings = _locationSettings.value
        locationRepository.startLocationTracking(settings)
        _isTracking.value = true
        _errorMessage.value = "Location tracking started"
    }
    
    fun stopLocationTracking() {
        locationRepository.stopLocationTracking()
        _isTracking.value = false
        _errorMessage.value = "Location tracking stopped"
    }
    
    fun loadGeofences() {
        viewModelScope.launch {
            try {
                val result = locationRepository.getGeofences()
                if (result.isSuccess) {
                    _geofences.value = result.getOrNull() ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to load geofences: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading geofences: ${e.message}"
            }
        }
    }
    
    fun createGeofence(geofenceData: GeofenceData) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = locationRepository.createGeofence(geofenceData)
                if (result.isSuccess) {
                    _errorMessage.value = "Geofence created successfully"
                    loadGeofences() // Reload the list
                } else {
                    _errorMessage.value = "Failed to create geofence: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error creating geofence: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun updateGeofence(geofenceId: String, geofenceData: GeofenceData) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = locationRepository.updateGeofence(geofenceId, geofenceData)
                if (result.isSuccess) {
                    _errorMessage.value = "Geofence updated successfully"
                    loadGeofences() // Reload the list
                } else {
                    _errorMessage.value = "Failed to update geofence: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error updating geofence: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun deleteGeofence(geofenceId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = locationRepository.deleteGeofence(geofenceId)
                if (result.isSuccess) {
                    _errorMessage.value = "Geofence deleted successfully"
                    loadGeofences() // Reload the list
                } else {
                    _errorMessage.value = "Failed to delete geofence: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error deleting geofence: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadGeofenceEvents(startTime: Long? = null, endTime: Long? = null) {
        viewModelScope.launch {
            try {
                val result = locationRepository.getGeofenceEvents(startTime, endTime)
                if (result.isSuccess) {
                    _geofenceEvents.value = result.getOrNull() ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to load geofence events: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading geofence events: ${e.message}"
            }
        }
    }
    
    fun loadLocationAlerts(unreadOnly: Boolean = false) {
        viewModelScope.launch {
            try {
                val result = locationRepository.getLocationAlerts(unreadOnly)
                if (result.isSuccess) {
                    _locationAlerts.value = result.getOrNull() ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to load location alerts: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading location alerts: ${e.message}"
            }
        }
    }
    
    fun markAlertAsRead(alertId: String) {
        viewModelScope.launch {
            try {
                val result = locationRepository.markAlertAsRead(alertId)
                if (result.isSuccess) {
                    loadLocationAlerts() // Reload the list
                } else {
                    _errorMessage.value = "Failed to mark alert as read: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error marking alert as read: ${e.message}"
            }
        }
    }
    
    fun sendEmergencyLocation(
        locationData: LocationData,
        emergencyType: String,
        message: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = locationRepository.sendEmergencyLocation(locationData, emergencyType, message)
                if (result.isSuccess) {
                    _errorMessage.value = "Emergency location sent successfully"
                } else {
                    _errorMessage.value = "Failed to send emergency location: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error sending emergency location: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun getAddressFromLocation(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = locationRepository.getAddressFromLocation(latitude, longitude)
                if (result.isSuccess) {
                    val address = result.getOrNull()
                    _errorMessage.value = "Address: $address"
                } else {
                    _errorMessage.value = "Failed to get address: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error getting address: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun refreshData() {
        checkLocationPermissions()
        loadCurrentLocation()
        loadLocationSettings()
        loadGeofences()
        loadGeofenceEvents()
        loadLocationAlerts()
    }
    
    fun clearError() {
        _errorMessage.value = null
    }
    
    private fun getDefaultLocationSettings(): LocationSettings {
        return LocationSettings(
            deviceId = getDeviceId(),
            trackingEnabled = true,
            updateInterval = 30000L, // 30 seconds
            fastestUpdateInterval = 10000L, // 10 seconds
            smallestDisplacement = 10f, // 10 meters
            batteryOptimized = true,
            highAccuracy = true,
            backgroundTracking = true,
            geofencingEnabled = true,
            significantChangeDetection = true,
            emergencyTracking = true
        )
    }
    
    private fun getDeviceId(): String {
        return android.provider.Settings.Secure.getString(
            getApplication<Application>().contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )
    }
    
    fun formatGeofenceType(type: GeofenceType): String {
        return locationRepository.formatGeofenceType(type)
    }
    
    fun formatGeofenceEventType(eventType: GeofenceEventType): String {
        return locationRepository.formatGeofenceEventType(eventType)
    }
    
    fun formatLocationAlertType(alertType: LocationAlertType): String {
        return locationRepository.formatLocationAlertType(alertType)
    }
    
    fun getAlertSeverityColor(severity: AlertSeverity): Int {
        return locationRepository.getAlertSeverityColor(severity)
    }
    
    fun formatTimestamp(timestamp: Long): String {
        val date = java.util.Date(timestamp)
        val formatter = java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault())
        return formatter.format(date)
    }
    
    fun formatDistance(distance: Double): String {
        return when {
            distance < 1000 -> "${distance.toInt()}m"
            distance < 10000 -> "${String.format("%.1f", distance / 1000)}km"
            else -> "${String.format("%.2f", distance / 1000)}km"
        }
    }
    
    fun formatSpeed(speed: Double): String {
        return when {
            speed < 1 -> "${(speed * 1000).toInt()}mm/s"
            speed < 10 -> "${String.format("%.1f", speed)}m/s"
            else -> "${String.format("%.1f", speed * 3.6)}km/h"
        }
    }
    
    fun isLocationPermissionGranted(): Boolean {
        val status = _permissionStatus.value
        return status?.fineLocationGranted == true && status.coarseLocationGranted == true
    }
    
    fun isBackgroundLocationPermissionGranted(): Boolean {
        val status = _permissionStatus.value
        return status?.backgroundLocationGranted == true
    }
}

