package com.dpc.mobilefinance.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.dpc.mobilefinance.R
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.receiver.LocationReceiver
import com.dpc.mobilefinance.ui.MainActivity
import com.google.android.gms.location.*
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.*
import java.util.concurrent.TimeUnit

class LocationTrackingService : Service() {
    
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var geofencingClient: GeofencingClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var geofencePendingIntent: PendingIntent
    
    private var locationSettings: LocationSettings? = null
    private var isTracking = false
    private var lastKnownLocation: LocationData? = null
    
    companion object {
        private const val TAG = "LocationTrackingService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "location_tracking_channel"
        private const val ACTION_START_TRACKING = "start_tracking"
        private const val ACTION_STOP_TRACKING = "stop_tracking"
        private const val ACTION_UPDATE_SETTINGS = "update_settings"
        
        fun startService(context: Context, settings: LocationSettings? = null) {
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                action = ACTION_START_TRACKING
                putExtra("settings", settings)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
        
        fun stopService(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                action = ACTION_STOP_TRACKING
            }
            context.startService(intent)
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "LocationTrackingService created")
        
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        geofencingClient = LocationServices.getGeofencingClient(this)
        
        createNotificationChannel()
        setupLocationCallback()
        setupGeofencePendingIntent()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "LocationTrackingService started")
        
        when (intent?.action) {
            ACTION_START_TRACKING -> {
                locationSettings = intent.getParcelableExtra("settings")
                startLocationTracking()
            }
            ACTION_STOP_TRACKING -> {
                stopLocationTracking()
                stopSelf()
            }
            ACTION_UPDATE_SETTINGS -> {
                locationSettings = intent.getParcelableExtra("settings")
                if (isTracking) {
                    restartLocationTracking()
                }
            }
        }
        
        return START_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Location Tracking",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Tracks device location for EMI payment monitoring"
                setShowBadge(false)
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun startForegroundService() {
        val notification = createNotification()
        startForeground(NOTIFICATION_ID, notification)
    }
    
    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Location Tracking Active")
            .setContentText("Monitoring device location for EMI payments")
            .setSmallIcon(R.drawable.ic_location)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }
    
    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                super.onLocationResult(locationResult)
                
                locationResult.lastLocation?.let { location ->
                    val locationData = convertToLocationData(location)
                    lastKnownLocation = locationData
                    
                    // Send location update to backend
                    serviceScope.launch {
                        sendLocationUpdate(locationData)
                    }
                    
                    Log.d(TAG, "Location updated: ${locationData.latitude}, ${locationData.longitude}")
                }
            }
            
            override fun onLocationAvailability(locationAvailability: LocationAvailability) {
                super.onLocationAvailability(locationAvailability)
                
                if (!locationAvailability.isLocationAvailable) {
                    Log.w(TAG, "Location services unavailable")
                    serviceScope.launch {
                        sendLocationAlert(LocationAlertType.LOCATION_LOST, "GPS signal lost")
                    }
                }
            }
        }
    }
    
    private fun setupGeofencePendingIntent() {
        val intent = Intent(this, LocationReceiver::class.java)
        geofencePendingIntent = PendingIntent.getBroadcast(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
    
    private fun startLocationTracking() {
        if (isTracking) return
        
        if (!checkLocationPermissions()) {
            Log.e(TAG, "Location permissions not granted")
            return
        }
        
        startForegroundService()
        
        val settings = locationSettings ?: getDefaultLocationSettings()
        
        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            settings.updateInterval
        ).apply {
            setMinUpdateIntervalMillis(settings.fastestUpdateInterval)
            setMinUpdateDistanceMeters(settings.smallestDisplacement)
            setMaxUpdateDelayMillis(settings.updateInterval * 2)
            setWaitForAccurateLocation(false)
        }.build()
        
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
            
            isTracking = true
            Log.d(TAG, "Location tracking started")
            
            // Get initial location
            getLastKnownLocation()
        }
    }
    
    private fun stopLocationTracking() {
        if (!isTracking) return
        
        fusedLocationClient.removeLocationUpdates(locationCallback)
        isTracking = false
        
        Log.d(TAG, "Location tracking stopped")
    }
    
    private fun restartLocationTracking() {
        stopLocationTracking()
        startLocationTracking()
    }
    
    private fun getLastKnownLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    val locationData = convertToLocationData(it)
                    lastKnownLocation = locationData
                    
                    serviceScope.launch {
                        sendLocationUpdate(locationData)
                    }
                }
            }
        }
    }
    
    private fun convertToLocationData(location: Location): LocationData {
        return LocationData(
            latitude = location.latitude,
            longitude = location.longitude,
            accuracy = location.accuracy,
            altitude = location.altitude.takeIf { it != 0.0 },
            speed = location.speed.takeIf { it >= 0 },
            bearing = location.bearing.takeIf { it >= 0 },
            timestamp = location.time,
            provider = location.provider ?: "GPS"
        )
    }
    
    private fun checkLocationPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED &&
        ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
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
            geofencingEnabled = true
        )
    }
    
    private fun getDeviceId(): String {
        return android.provider.Settings.Secure.getString(
            contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )
    }
    
    private suspend fun sendLocationUpdate(locationData: LocationData) {
        try {
            // This would typically send to your backend API
            // For now, we'll just log it
            Log.d(TAG, "Sending location update: ${locationData.latitude}, ${locationData.longitude}")
            
            // TODO: Implement actual API call to send location update
            // val locationUpdate = LocationUpdate(
            //     deviceId = getDeviceId(),
            //     location = locationData,
            //     updateType = LocationUpdateType.REAL_TIME
            // )
            // apiService.sendLocationUpdate(locationUpdate)
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send location update: ${e.message}")
        }
    }
    
    private suspend fun sendLocationAlert(alertType: LocationAlertType, message: String) {
        try {
            Log.d(TAG, "Sending location alert: $alertType - $message")
            
            // TODO: Implement actual API call to send location alert
            // val alert = LocationAlert(
            //     id = "alert_${System.currentTimeMillis()}",
            //     deviceId = getDeviceId(),
            //     alertType = alertType,
            //     message = message,
            //     location = lastKnownLocation,
            //     severity = AlertSeverity.MEDIUM
            // )
            // apiService.sendLocationAlert(alert)
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send location alert: ${e.message}")
        }
    }
    
    fun addGeofence(geofenceData: GeofenceData) {
        if (!checkLocationPermissions()) {
            Log.e(TAG, "Location permissions not granted for geofencing")
            return
        }
        
        val geofence = Geofence.Builder()
            .setRequestId(geofenceData.id)
            .setCircularRegion(
                geofenceData.latitude,
                geofenceData.longitude,
                geofenceData.radius
            )
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(
                Geofence.GEOFENCE_TRANSITION_ENTER or
                Geofence.GEOFENCE_TRANSITION_EXIT or
                Geofence.GEOFENCE_TRANSITION_DWELL
            )
            .setLoiteringDelay(TimeUnit.MINUTES.toMillis(5)) // 5 minutes dwell time
            .build()
        
        val geofencingRequest = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(geofence)
            .build()
        
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            geofencingClient.addGeofences(geofencingRequest, geofencePendingIntent)
                .addOnSuccessListener {
                    Log.d(TAG, "Geofence added successfully: ${geofenceData.name}")
                }
                .addOnFailureListener { exception ->
                    Log.e(TAG, "Failed to add geofence: ${exception.message}")
                }
        }
    }
    
    fun removeGeofence(geofenceId: String) {
        geofencingClient.removeGeofences(listOf(geofenceId))
            .addOnSuccessListener {
                Log.d(TAG, "Geofence removed successfully: $geofenceId")
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Failed to remove geofence: ${exception.message}")
            }
    }
    
    fun getCurrentLocation(): LocationData? {
        return lastKnownLocation
    }
    
    fun isLocationTrackingActive(): Boolean {
        return isTracking
    }
    
    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "LocationTrackingService destroyed")
        
        stopLocationTracking()
        serviceScope.cancel()
    }
}

