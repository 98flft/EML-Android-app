package com.dpc.mobilefinance.api

import com.dpc.mobilefinance.model.*
import retrofit2.Response
import retrofit2.http.*

interface LocationApiService {
    
    @POST("api/location/update")
    suspend fun sendLocationUpdate(
        @Header("Authorization") token: String,
        @Body locationUpdate: LocationUpdate
    ): Response<ApiResponse>
    
    @GET("api/location/current/{deviceId}")
    suspend fun getCurrentLocation(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<LocationData>
    
    @GET("api/location/history/{deviceId}")
    suspend fun getLocationHistory(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("startTime") startTime: Long,
        @Query("endTime") endTime: Long,
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0
    ): Response<LocationHistory>
    
    @POST("api/location/geofence")
    suspend fun createGeofence(
        @Header("Authorization") token: String,
        @Body geofenceData: GeofenceData
    ): Response<GeofenceData>
    
    @GET("api/location/geofences/{deviceId}")
    suspend fun getGeofences(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<List<GeofenceData>>
    
    @PUT("api/location/geofence/{geofenceId}")
    suspend fun updateGeofence(
        @Header("Authorization") token: String,
        @Path("geofenceId") geofenceId: String,
        @Body geofenceData: GeofenceData
    ): Response<GeofenceData>
    
    @DELETE("api/location/geofence/{geofenceId}")
    suspend fun deleteGeofence(
        @Header("Authorization") token: String,
        @Path("geofenceId") geofenceId: String
    ): Response<ApiResponse>
    
    @POST("api/location/geofence/event")
    suspend fun sendGeofenceEvent(
        @Header("Authorization") token: String,
        @Body geofenceEvent: GeofenceEvent
    ): Response<ApiResponse>
    
    @GET("api/location/geofence/events/{deviceId}")
    suspend fun getGeofenceEvents(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("startTime") startTime: Long? = null,
        @Query("endTime") endTime: Long? = null,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): Response<List<GeofenceEvent>>
    
    @POST("api/location/alert")
    suspend fun sendLocationAlert(
        @Header("Authorization") token: String,
        @Body locationAlert: LocationAlert
    ): Response<ApiResponse>
    
    @GET("api/location/alerts/{deviceId}")
    suspend fun getLocationAlerts(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("unreadOnly") unreadOnly: Boolean = false,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): Response<List<LocationAlert>>
    
    @PUT("api/location/alert/{alertId}/read")
    suspend fun markAlertAsRead(
        @Header("Authorization") token: String,
        @Path("alertId") alertId: String
    ): Response<ApiResponse>
    
    @GET("api/location/settings/{deviceId}")
    suspend fun getLocationSettings(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<LocationSettings>
    
    @PUT("api/location/settings/{deviceId}")
    suspend fun updateLocationSettings(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Body locationSettings: LocationSettings
    ): Response<LocationSettings>
    
    @POST("api/location/emergency")
    suspend fun sendEmergencyLocation(
        @Header("Authorization") token: String,
        @Body emergencyLocation: EmergencyLocationRequest
    ): Response<ApiResponse>
    
    @GET("api/location/permissions/{deviceId}")
    suspend fun getLocationPermissionStatus(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<LocationPermissionStatus>
    
    @POST("api/location/address")
    suspend fun getAddressFromLocation(
        @Header("Authorization") token: String,
        @Body locationRequest: LocationAddressRequest
    ): Response<LocationAddressResponse>
    
    @GET("api/location/distance")
    suspend fun calculateDistance(
        @Header("Authorization") token: String,
        @Query("lat1") lat1: Double,
        @Query("lng1") lng1: Double,
        @Query("lat2") lat2: Double,
        @Query("lng2") lng2: Double
    ): Response<DistanceResponse>
}

data class EmergencyLocationRequest(
    val deviceId: String,
    val location: LocationData,
    val emergencyType: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class LocationAddressRequest(
    val latitude: Double,
    val longitude: Double,
    val maxResults: Int = 1
)

data class LocationAddressResponse(
    val address: String,
    val formattedAddress: String,
    val components: Map<String, String>
)

data class DistanceResponse(
    val distance: Double, // in meters
    val duration: Long, // in seconds
    val route: List<LocationData>? = null
)

