package com.dpc.mobilefinance.api

import com.dpc.mobilefinance.model.DeviceInfo
import com.dpc.mobilefinance.model.EnrollmentResponse
import com.dpc.mobilefinance.model.CustomerInfo
import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    
    @POST("api/devices/enroll")
    suspend fun enrollDevice(
        @Header("Authorization") token: String,
        @Body deviceInfo: DeviceInfo
    ): Response<EnrollmentResponse>
    
    @GET("api/devices/{deviceId}")
    suspend fun getDeviceInfo(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<DeviceInfo>
    
    @PUT("api/devices/{deviceId}")
    suspend fun updateDeviceInfo(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Body deviceInfo: DeviceInfo
    ): Response<DeviceInfo>
    
    @GET("api/devices/{deviceId}/status")
    suspend fun getDeviceStatus(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<DeviceStatusResponse>
    
    @POST("api/devices/{deviceId}/lock")
    suspend fun lockDevice(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<ApiResponse>
    
    @POST("api/devices/{deviceId}/unlock")
    suspend fun unlockDevice(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<ApiResponse>
    
    @POST("api/devices/{deviceId}/wipe")
    suspend fun wipeDevice(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<ApiResponse>
    
    @POST("api/devices/{deviceId}/location")
    suspend fun updateDeviceLocation(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Body locationData: LocationData
    ): Response<ApiResponse>
    
    @GET("api/emi/{deviceId}/status")
    suspend fun getEmiStatus(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<EmiStatusResponse>
    
    @POST("api/auth/login")
    suspend fun login(
        @Body loginRequest: LoginRequest
    ): Response<LoginResponse>
    
    @POST("api/auth/refresh")
    suspend fun refreshToken(
        @Body refreshRequest: RefreshTokenRequest
    ): Response<LoginResponse>
}

data class DeviceStatusResponse(
    val deviceId: String,
    val isLocked: Boolean,
    val isOnline: Boolean,
    val lastSeen: Long,
    val batteryLevel: Int?,
    val location: LocationData?
)

data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val timestamp: Long,
    val address: String? = null
)

data class EmiStatusResponse(
    val deviceId: String,
    val paymentStatus: String,
    val dueDate: Long,
    val amount: Double,
    val overdueDays: Int?,
    val nextPaymentDate: Long?
)

data class ApiResponse(
    val success: Boolean,
    val message: String?,
    val errorCode: String?
)

data class LoginRequest(
    val username: String,
    val password: String,
    val role: String
)

data class LoginResponse(
    val success: Boolean,
    val token: String?,
    val refreshToken: String?,
    val user: UserInfo?,
    val message: String?
)

data class RefreshTokenRequest(
    val refreshToken: String
)

data class UserInfo(
    val id: String,
    val username: String,
    val role: String,
    val permissions: List<String>
)

