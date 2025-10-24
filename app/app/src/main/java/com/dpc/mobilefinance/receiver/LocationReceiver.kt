package com.dpc.mobilefinance.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.service.LocationTrackingService
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.*

class LocationReceiver : BroadcastReceiver() {
    
    companion object {
        private const val TAG = "LocationReceiver"
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "LocationReceiver received intent: ${intent.action}")
        
        when (intent.action) {
            "com.dpc.mobilefinance.LOCATION_UPDATE" -> {
                handleLocationUpdate(context, intent)
            }
            "com.dpc.mobilefinance.GEOFENCE_EVENT" -> {
                handleGeofenceEvent(context, intent)
            }
            else -> {
                // Handle geofence events from Google Play Services
                val geofencingEvent = GeofencingEvent.fromIntent(intent)
                if (geofencingEvent.hasError()) {
                    Log.e(TAG, "Geofencing error: ${geofencingEvent.errorCode}")
                    return
                }
                
                handleGeofenceTransition(context, geofencingEvent)
            }
        }
    }
    
    private fun handleLocationUpdate(context: Context, intent: Intent) {
        // Handle custom location update events
        Log.d(TAG, "Handling location update")
    }
    
    private fun handleGeofenceEvent(context: Context, intent: Intent) {
        // Handle custom geofence events
        Log.d(TAG, "Handling geofence event")
    }
    
    private fun handleGeofenceTransition(context: Context, geofencingEvent: GeofencingEvent) {
        val geofenceTransition = geofencingEvent.geofenceTransition
        val triggeringGeofences = geofencingEvent.triggeringGeofences
        
        Log.d(TAG, "Geofence transition: $geofenceTransition")
        
        when (geofenceTransition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> {
                handleGeofenceEnter(context, triggeringGeofences, geofencingEvent.triggeringLocation)
            }
            Geofence.GEOFENCE_TRANSITION_EXIT -> {
                handleGeofenceExit(context, triggeringGeofences, geofencingEvent.triggeringLocation)
            }
            Geofence.GEOFENCE_TRANSITION_DWELL -> {
                handleGeofenceDwell(context, triggeringGeofences, geofencingEvent.triggeringLocation)
            }
            else -> {
                Log.w(TAG, "Unknown geofence transition: $geofenceTransition")
            }
        }
    }
    
    private fun handleGeofenceEnter(
        context: Context,
        triggeringGeofences: List<Geofence>,
        triggeringLocation: android.location.Location?
    ) {
        Log.d(TAG, "Device entered geofence(s): ${triggeringGeofences.size}")
        
        triggeringGeofences.forEach { geofence ->
            val geofenceEvent = GeofenceEvent(
                id = "event_${System.currentTimeMillis()}_${geofence.requestId}",
                geofenceId = geofence.requestId,
                deviceId = getDeviceId(context),
                eventType = GeofenceEventType.ENTER,
                location = triggeringLocation?.let { convertToLocationData(it) }
            )
            
            // Send geofence event to backend
            CoroutineScope(Dispatchers.IO).launch {
                sendGeofenceEvent(context, geofenceEvent)
            }
            
            // Send notification
            sendGeofenceNotification(context, "Entered Geofence", "Device entered ${geofence.requestId}")
        }
    }
    
    private fun handleGeofenceExit(
        context: Context,
        triggeringGeofences: List<Geofence>,
        triggeringLocation: android.location.Location?
    ) {
        Log.d(TAG, "Device exited geofence(s): ${triggeringGeofences.size}")
        
        triggeringGeofences.forEach { geofence ->
            val geofenceEvent = GeofenceEvent(
                id = "event_${System.currentTimeMillis()}_${geofence.requestId}",
                geofenceId = geofence.requestId,
                deviceId = getDeviceId(context),
                eventType = GeofenceEventType.EXIT,
                location = triggeringLocation?.let { convertToLocationData(it) }
            )
            
            // Send geofence event to backend
            CoroutineScope(Dispatchers.IO).launch {
                sendGeofenceEvent(context, geofenceEvent)
            }
            
            // Send notification
            sendGeofenceNotification(context, "Exited Geofence", "Device exited ${geofence.requestId}")
        }
    }
    
    private fun handleGeofenceDwell(
        context: Context,
        triggeringGeofences: List<Geofence>,
        triggeringLocation: android.location.Location?
    ) {
        Log.d(TAG, "Device dwelling in geofence(s): ${triggeringGeofences.size}")
        
        triggeringGeofences.forEach { geofence ->
            val geofenceEvent = GeofenceEvent(
                id = "event_${System.currentTimeMillis()}_${geofence.requestId}",
                geofenceId = geofence.requestId,
                deviceId = getDeviceId(context),
                eventType = GeofenceEventType.DWELL,
                location = triggeringLocation?.let { convertToLocationData(it) }
            )
            
            // Send geofence event to backend
            CoroutineScope(Dispatchers.IO).launch {
                sendGeofenceEvent(context, geofenceEvent)
            }
            
            // Send notification
            sendGeofenceNotification(context, "Dwelling in Geofence", "Device dwelling in ${geofence.requestId}")
        }
    }
    
    private fun convertToLocationData(location: android.location.Location): LocationData {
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
    
    private suspend fun sendGeofenceEvent(context: Context, geofenceEvent: GeofenceEvent) {
        try {
            Log.d(TAG, "Sending geofence event: ${geofenceEvent.eventType} for ${geofenceEvent.geofenceId}")
            
            // TODO: Implement actual API call to send geofence event
            // val apiService = ApiClient.apiService
            // val token = TokenManager.getAccessToken()
            // if (!token.isNullOrEmpty()) {
            //     apiService.sendGeofenceEvent("Bearer $token", geofenceEvent)
            // }
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send geofence event: ${e.message}")
        }
    }
    
    private fun sendGeofenceNotification(context: Context, title: String, message: String) {
        try {
            // Create notification for geofence event
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                val channel = android.app.NotificationChannel(
                    "geofence_events",
                    "Geofence Events",
                    android.app.NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifications for geofence events"
                }
                notificationManager.createNotificationChannel(channel)
            }
            
            val notification = android.app.NotificationCompat.Builder(context, "geofence_events")
                .setContentTitle(title)
                .setContentText(message)
                .setSmallIcon(android.R.drawable.ic_dialog_map)
                .setPriority(android.app.NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            
            notificationManager.notify(System.currentTimeMillis().toInt(), notification)
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send geofence notification: ${e.message}")
        }
    }
    
    private fun getDeviceId(context: Context): String {
        return android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )
    }
}

