package com.dpc.mobilefinance.api

import com.dpc.mobilefinance.model.*
import retrofit2.Response
import retrofit2.http.*

interface SyncApiService {
    
    @POST("api/sync/device-status")
    suspend fun syncDeviceStatus(
        @Header("Authorization") token: String,
        @Body deviceData: DeviceSyncData
    ): Response<SyncResponse>
    
    @POST("api/sync/emi-payment")
    suspend fun syncEmiPayment(
        @Header("Authorization") token: String,
        @Body emiData: EmiSyncData
    ): Response<SyncResponse>
    
    @POST("api/sync/device-action")
    suspend fun syncDeviceAction(
        @Header("Authorization") token: String,
        @Body actionData: DeviceActionSyncData
    ): Response<SyncResponse>
    
    @POST("api/sync/location-update")
    suspend fun syncLocationUpdate(
        @Header("Authorization") token: String,
        @Body locationData: LocationData
    ): Response<SyncResponse>
    
    @POST("api/sync/notification-status")
    suspend fun syncNotificationStatus(
        @Header("Authorization") token: String,
        @Body notificationData: NotificationData
    ): Response<SyncResponse>
    
    @POST("api/sync/full-sync")
    suspend fun performFullSync(
        @Header("Authorization") token: String,
        @Body syncRequest: SyncRequest
    ): Response<SyncResponse>
    
    @POST("api/sync/incremental-sync")
    suspend fun performIncrementalSync(
        @Header("Authorization") token: String,
        @Body syncRequest: SyncRequest
    ): Response<SyncResponse>
    
    @GET("api/sync/device-data/{deviceId}")
    suspend fun getDeviceData(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("lastSyncTime") lastSyncTime: Long? = null
    ): Response<DeviceSyncData>
    
    @GET("api/sync/emi-data/{deviceId}")
    suspend fun getEmiData(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("lastSyncTime") lastSyncTime: Long? = null
    ): Response<EmiSyncData>
    
    @GET("api/sync/pending-actions/{deviceId}")
    suspend fun getPendingActions(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("limit") limit: Int = 50
    ): Response<List<DeviceActionSyncData>>
    
    @GET("api/sync/notifications/{deviceId}")
    suspend fun getPendingNotifications(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("lastSyncTime") lastSyncTime: Long? = null
    ): Response<List<NotificationData>>
    
    @GET("api/sync/config/{deviceId}")
    suspend fun getSyncConfig(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<SyncConfig>
    
    @PUT("api/sync/config/{deviceId}")
    suspend fun updateSyncConfig(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Body config: SyncConfig
    ): Response<SyncConfig>
    
    @POST("api/sync/offline-data")
    suspend fun syncOfflineData(
        @Header("Authorization") token: String,
        @Body offlineData: List<OfflineSyncData>
    ): Response<OfflineSyncResponse>
    
    @GET("api/sync/conflicts/{deviceId}")
    suspend fun getSyncConflicts(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<List<SyncConflict>>
    
    @POST("api/sync/conflicts/{deviceId}/resolve")
    suspend fun resolveSyncConflict(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Body conflictResolution: ConflictResolutionRequest
    ): Response<ApiResponse>
    
    @GET("api/sync/statistics/{deviceId}")
    suspend fun getSyncStatistics(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("startDate") startDate: Long,
        @Query("endDate") endDate: Long
    ): Response<SyncStatistics>
    
    @GET("api/sync/health/{deviceId}")
    suspend fun getSyncHealth(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<SyncHealth>
    
    @POST("api/sync/real-time-update")
    suspend fun sendRealTimeUpdate(
        @Header("Authorization") token: String,
        @Body update: RealTimeUpdate
    ): Response<ApiResponse>
    
    @GET("api/sync/real-time-updates/{deviceId}")
    suspend fun getRealTimeUpdates(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("lastUpdateTime") lastUpdateTime: Long? = null
    ): Response<List<RealTimeUpdate>>
    
    @POST("api/sync/events")
    suspend fun logSyncEvent(
        @Header("Authorization") token: String,
        @Body event: SyncEvent
    ): Response<ApiResponse>
    
    @GET("api/sync/events/{deviceId}")
    suspend fun getSyncEvents(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("startDate") startDate: Long,
        @Query("endDate") endDate: Long,
        @Query("limit") limit: Int = 100
    ): Response<List<SyncEvent>>
    
    @POST("api/sync/bulk-sync")
    suspend fun performBulkSync(
        @Header("Authorization") token: String,
        @Body bulkSyncRequest: BulkSyncRequest
    ): Response<BulkSyncResponse>
    
    @GET("api/sync/status/{deviceId}")
    suspend fun getSyncStatus(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<SyncStatusResponse>
    
    @POST("api/sync/force-sync")
    suspend fun forceSync(
        @Header("Authorization") token: String,
        @Body forceSyncRequest: ForceSyncRequest
    ): Response<SyncResponse>
    
    @DELETE("api/sync/clear-offline-data/{deviceId}")
    suspend fun clearOfflineData(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<ApiResponse>
    
    @GET("api/sync/version")
    suspend fun getSyncVersion(
        @Header("Authorization") token: String
    ): Response<SyncVersionResponse>
}

data class OfflineSyncResponse(
    val success: Boolean,
    val message: String,
    val syncedCount: Int,
    val failedCount: Int,
    val failedItems: List<OfflineSyncData> = emptyList(),
    val error: String? = null
)

data class ConflictResolutionRequest(
    val conflictId: String,
    val resolution: ConflictResolution,
    val resolvedData: String? = null,
    val notes: String? = null
)

data class BulkSyncRequest(
    val deviceId: String,
    val syncTypes: List<SyncType>,
    val data: Map<SyncType, Any>,
    val timestamp: Long = System.currentTimeMillis()
)

data class BulkSyncResponse(
    val success: Boolean,
    val message: String,
    val results: Map<SyncType, SyncResponse>,
    val totalSynced: Int,
    val totalFailed: Int,
    val error: String? = null
)

data class SyncStatusResponse(
    val deviceId: String,
    val isOnline: Boolean,
    val lastSyncTime: Long,
    val nextSyncTime: Long,
    val pendingActions: Int,
    val offlineDataCount: Int,
    val conflictsCount: Int,
    val syncHealth: SyncHealth
)

data class ForceSyncRequest(
    val deviceId: String,
    val syncType: SyncType,
    val forceFullSync: Boolean = false,
    val clearOfflineData: Boolean = false
)

data class SyncVersionResponse(
    val currentVersion: String,
    val minSupportedVersion: String,
    val latestVersion: String,
    val updateRequired: Boolean,
    val updateMessage: String? = null
)

