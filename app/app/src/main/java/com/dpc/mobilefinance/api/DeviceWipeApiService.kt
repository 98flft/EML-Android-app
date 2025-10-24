package com.dpc.mobilefinance.api

import com.dpc.mobilefinance.model.*
import retrofit2.Response
import retrofit2.http.*

interface DeviceWipeApiService {
    
    @POST("api/device-wipe/commands")
    suspend fun sendWipeCommand(
        @Header("Authorization") token: String,
        @Body wipeCommand: DeviceWipeCommand
    ): Response<DeviceWipeResult>
    
    @GET("api/device-wipe/commands/{deviceId}")
    suspend fun getPendingWipeCommands(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<List<DeviceWipeCommand>>
    
    @PUT("api/device-wipe/commands/{commandId}/status")
    suspend fun updateWipeCommandStatus(
        @Header("Authorization") token: String,
        @Path("commandId") commandId: String,
        @Body statusUpdate: WipeStatusUpdate
    ): Response<ApiResponse>
    
    @POST("api/device-wipe/confirm")
    suspend fun confirmWipeCommand(
        @Header("Authorization") token: String,
        @Body confirmation: WipeConfirmation
    ): Response<ApiResponse>
    
    @POST("api/device-wipe/progress")
    suspend fun updateWipeProgress(
        @Header("Authorization") token: String,
        @Body progress: WipeProgress
    ): Response<ApiResponse>
    
    @POST("api/device-wipe/result")
    suspend fun sendWipeResult(
        @Header("Authorization") token: String,
        @Body result: WipeResult
    ): Response<ApiResponse>
    
    @GET("api/device-wipe/safety-check/{deviceId}")
    suspend fun getSafetyCheck(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<WipeSafetyCheck>
    
    @POST("api/device-wipe/emergency")
    suspend fun sendEmergencyWipeRequest(
        @Header("Authorization") token: String,
        @Body emergencyRequest: EmergencyWipeRequest
    ): Response<ApiResponse>
    
    @GET("api/device-wipe/history/{deviceId}")
    suspend fun getWipeHistory(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): Response<List<WipeResult>>
    
    @POST("api/device-wipe/cancel")
    suspend fun cancelWipeCommand(
        @Header("Authorization") token: String,
        @Body cancelRequest: WipeCancelRequest
    ): Response<ApiResponse>
    
    @GET("api/device-wipe/status/{deviceId}")
    suspend fun getWipeStatus(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<WipeStatusResponse>
}

data class WipeStatusUpdate(
    val commandId: String,
    val status: WipeStatus,
    val progressPercentage: Int = 0,
    val currentStep: String? = null,
    val errorMessage: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

data class WipeCancelRequest(
    val commandId: String,
    val deviceId: String,
    val reason: String,
    val cancelledBy: String,
    val cancelledAt: Long = System.currentTimeMillis()
)

data class WipeStatusResponse(
    val deviceId: String,
    val hasPendingWipe: Boolean,
    val currentWipeCommand: DeviceWipeCommand?,
    val lastWipeResult: WipeResult?,
    val canInitiateWipe: Boolean,
    val safetyCheck: WipeSafetyCheck
)

