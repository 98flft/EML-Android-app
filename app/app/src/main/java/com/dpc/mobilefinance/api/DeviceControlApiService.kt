package com.dpc.mobilefinance.api

import com.dpc.mobilefinance.model.*
import retrofit2.Response
import retrofit2.http.*

interface DeviceControlApiService {
    
    @POST("api/device-control/commands")
    suspend fun sendDeviceCommand(
        @Header("Authorization") token: String,
        @Body command: DeviceControlCommand
    ): Response<DeviceControlResponse>
    
    @GET("api/device-control/commands/{deviceId}")
    suspend fun getPendingCommands(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<List<DeviceControlCommand>>
    
    @PUT("api/device-control/commands/{commandId}/status")
    suspend fun updateCommandStatus(
        @Header("Authorization") token: String,
        @Path("commandId") commandId: String,
        @Body statusUpdate: CommandStatusUpdate
    ): Response<ApiResponse>
    
    @POST("api/device-control/status")
    suspend fun updateDeviceStatus(
        @Header("Authorization") token: String,
        @Body deviceStatus: DeviceStatus
    ): Response<ApiResponse>
    
    @GET("api/device-control/status/{deviceId}")
    suspend fun getDeviceStatus(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<DeviceStatus>
    
    @POST("api/device-control/events")
    suspend fun sendDeviceEvent(
        @Header("Authorization") token: String,
        @Body event: DeviceControlEvent
    ): Response<ApiResponse>
    
    @GET("api/device-control/events/{deviceId}")
    suspend fun getDeviceEvents(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): Response<List<DeviceControlEvent>>
    
    @POST("api/device-control/lock")
    suspend fun lockDevice(
        @Header("Authorization") token: String,
        @Body lockRequest: DeviceLockRequest
    ): Response<DeviceControlResponse>
    
    @POST("api/device-control/unlock")
    suspend fun unlockDevice(
        @Header("Authorization") token: String,
        @Body unlockRequest: DeviceUnlockRequest
    ): Response<DeviceControlResponse>
    
    @POST("api/device-control/wipe")
    suspend fun wipeDevice(
        @Header("Authorization") token: String,
        @Body wipeRequest: DeviceWipeRequest
    ): Response<DeviceControlResponse>
    
    @WebSocket("ws://your-api-url/device-control/ws/{deviceId}")
    suspend fun connectWebSocket(
        @Path("deviceId") deviceId: String,
        @Header("Authorization") token: String
    ): Response<WebSocketResponse>
}

data class CommandStatusUpdate(
    val commandId: String,
    val status: CommandStatus,
    val message: String? = null,
    val errorCode: String? = null,
    val executedAt: Long = System.currentTimeMillis(),
    val responseData: Map<String, Any>? = null
)

data class DeviceLockRequest(
    val deviceId: String,
    val reason: String,
    val message: String? = null,
    val lockScreenMessage: LockScreenMessage? = null,
    val priority: CommandPriority = CommandPriority.HIGH
)

data class DeviceUnlockRequest(
    val deviceId: String,
    val reason: String,
    val message: String? = null,
    val priority: CommandPriority = CommandPriority.HIGH
)

data class DeviceWipeRequest(
    val deviceId: String,
    val reason: String,
    val message: String? = null,
    val priority: CommandPriority = CommandPriority.CRITICAL
)

data class WebSocketResponse(
    val type: String,
    val data: Map<String, Any>,
    val timestamp: Long
)

