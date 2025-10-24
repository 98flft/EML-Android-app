package com.dpc.mobilefinance.api

import com.dpc.mobilefinance.model.*
import retrofit2.Response
import retrofit2.http.*

interface NotificationApiService {
    
    @POST("api/notifications/fcm-token")
    suspend fun updateFCMToken(
        @Header("Authorization") token: String,
        @Body tokenRequest: FCMTokenRequest
    ): Response<ApiResponse>
    
    @GET("api/notifications/settings/{deviceId}")
    suspend fun getNotificationSettings(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<NotificationSettings>
    
    @PUT("api/notifications/settings/{deviceId}")
    suspend fun updateNotificationSettings(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Body settings: NotificationSettings
    ): Response<NotificationSettings>
    
    @GET("api/notifications/history/{deviceId}")
    suspend fun getNotificationHistory(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
        @Query("type") type: String? = null,
        @Query("unreadOnly") unreadOnly: Boolean = false
    ): Response<List<NotificationData>>
    
    @POST("api/notifications/mark-read")
    suspend fun markNotificationAsRead(
        @Header("Authorization") token: String,
        @Body readRequest: NotificationReadRequest
    ): Response<ApiResponse>
    
    @POST("api/notifications/mark-all-read")
    suspend fun markAllNotificationsAsRead(
        @Header("Authorization") token: String,
        @Body deviceRequest: DeviceRequest
    ): Response<ApiResponse>
    
    @POST("api/notifications/track-delivery")
    suspend fun trackNotificationDelivery(
        @Header("Authorization") token: String,
        @Body deliveryData: NotificationDeliveryData
    ): Response<ApiResponse>
    
    @POST("api/notifications/track-action")
    suspend fun trackNotificationAction(
        @Header("Authorization") token: String,
        @Body actionData: NotificationActionData
    ): Response<ApiResponse>
    
    @GET("api/notifications/templates")
    suspend fun getNotificationTemplates(
        @Header("Authorization") token: String,
        @Query("type") type: String? = null,
        @Query("active") active: Boolean = true
    ): Response<List<NotificationTemplate>>
    
    @POST("api/notifications/template")
    suspend fun createNotificationTemplate(
        @Header("Authorization") token: String,
        @Body template: NotificationTemplate
    ): Response<NotificationTemplate>
    
    @PUT("api/notifications/template/{templateId}")
    suspend fun updateNotificationTemplate(
        @Header("Authorization") token: String,
        @Path("templateId") templateId: String,
        @Body template: NotificationTemplate
    ): Response<NotificationTemplate>
    
    @DELETE("api/notifications/template/{templateId}")
    suspend fun deleteNotificationTemplate(
        @Header("Authorization") token: String,
        @Path("templateId") templateId: String
    ): Response<ApiResponse>
    
    @POST("api/notifications/send")
    suspend fun sendNotification(
        @Header("Authorization") token: String,
        @Body notificationRequest: SendNotificationRequest
    ): Response<NotificationData>
    
    @POST("api/notifications/send-bulk")
    suspend fun sendBulkNotification(
        @Header("Authorization") token: String,
        @Body bulkRequest: SendBulkNotificationRequest
    ): Response<BulkNotificationResponse>
    
    @POST("api/notifications/campaign")
    suspend fun createNotificationCampaign(
        @Header("Authorization") token: String,
        @Body campaign: NotificationCampaign
    ): Response<NotificationCampaign>
    
    @GET("api/notifications/campaigns")
    suspend fun getNotificationCampaigns(
        @Header("Authorization") token: String,
        @Query("status") status: String? = null,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): Response<List<NotificationCampaign>>
    
    @PUT("api/notifications/campaign/{campaignId}")
    suspend fun updateNotificationCampaign(
        @Header("Authorization") token: String,
        @Path("campaignId") campaignId: String,
        @Body campaign: NotificationCampaign
    ): Response<NotificationCampaign>
    
    @DELETE("api/notifications/campaign/{campaignId}")
    suspend fun deleteNotificationCampaign(
        @Header("Authorization") token: String,
        @Path("campaignId") campaignId: String
    ): Response<ApiResponse>
    
    @POST("api/notifications/campaign/{campaignId}/send")
    suspend fun sendNotificationCampaign(
        @Header("Authorization") token: String,
        @Path("campaignId") campaignId: String
    ): Response<ApiResponse>
    
    @GET("api/notifications/campaign/{campaignId}/analytics")
    suspend fun getCampaignAnalytics(
        @Header("Authorization") token: String,
        @Path("campaignId") campaignId: String
    ): Response<NotificationAnalytics>
    
    @POST("api/notifications/emi-reminder")
    suspend fun sendEmiReminder(
        @Header("Authorization") token: String,
        @Body emiReminderRequest: EmiReminderRequest
    ): Response<NotificationData>
    
    @POST("api/notifications/emi-overdue")
    suspend fun sendEmiOverdueAlert(
        @Header("Authorization") token: String,
        @Body emiOverdueRequest: EmiOverdueRequest
    ): Response<NotificationData>
    
    @POST("api/notifications/device-lock")
    suspend fun sendDeviceLockNotification(
        @Header("Authorization") token: String,
        @Body deviceLockRequest: DeviceLockRequest
    ): Response<NotificationData>
    
    @POST("api/notifications/device-unlock")
    suspend fun sendDeviceUnlockNotification(
        @Header("Authorization") token: String,
        @Body deviceUnlockRequest: DeviceUnlockRequest
    ): Response<NotificationData>
    
    @POST("api/notifications/geofence-alert")
    suspend fun sendGeofenceAlert(
        @Header("Authorization") token: String,
        @Body geofenceAlertRequest: GeofenceAlertRequest
    ): Response<NotificationData>
    
    @POST("api/notifications/emergency")
    suspend fun sendEmergencyNotification(
        @Header("Authorization") token: String,
        @Body emergencyRequest: EmergencyNotificationRequest
    ): Response<NotificationData>
    
    @GET("api/notifications/statistics/{deviceId}")
    suspend fun getNotificationStatistics(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("startDate") startDate: Long,
        @Query("endDate") endDate: Long
    ): Response<NotificationStatistics>
}

data class FCMTokenRequest(
    val deviceId: String,
    val token: String,
    val platform: String = "android",
    val appVersion: String,
    val deviceModel: String,
    val osVersion: String
)

data class NotificationReadRequest(
    val notificationId: String,
    val deviceId: String,
    val readAt: Long = System.currentTimeMillis()
)

data class NotificationDeliveryData(
    val notificationId: String,
    val deviceId: String,
    val status: NotificationStatus,
    val timestamp: Long = System.currentTimeMillis(),
    val errorMessage: String? = null
)

data class NotificationActionData(
    val notificationId: String,
    val deviceId: String,
    val actionType: NotificationActionType,
    val actionData: Map<String, String>? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class SendNotificationRequest(
    val deviceIds: List<String>,
    val title: String,
    val message: String,
    val type: NotificationType,
    val priority: NotificationPriority,
    val category: NotificationCategory,
    val actionRequired: Boolean = false,
    val actionUrl: String? = null,
    val actionButtonText: String? = null,
    val imageUrl: String? = null,
    val scheduledTime: Long? = null,
    val expiresAt: Long? = null,
    val metadata: Map<String, String>? = null
)

data class SendBulkNotificationRequest(
    val targetDevices: List<String>,
    val templateId: String,
    val variables: Map<String, String>? = null,
    val scheduledTime: Long? = null,
    val priority: NotificationPriority = NotificationPriority.NORMAL
)

data class BulkNotificationResponse(
    val campaignId: String,
    val totalSent: Int,
    val totalFailed: Int,
    val failedDevices: List<String>
)

data class EmiReminderRequest(
    val deviceId: String,
    val emiPaymentId: String,
    val dueDate: Long,
    val amount: Double,
    val reminderType: String = "payment_due"
)

data class EmiOverdueRequest(
    val deviceId: String,
    val emiPaymentId: String,
    val overdueDays: Int,
    val amount: Double,
    val lateFee: Double = 0.0
)

data class DeviceLockRequest(
    val deviceId: String,
    val lockReason: String,
    val message: String,
    val unlockInstructions: String? = null
)

data class DeviceUnlockRequest(
    val deviceId: String,
    val unlockReason: String,
    val message: String
)

data class GeofenceAlertRequest(
    val deviceId: String,
    val geofenceId: String,
    val eventType: GeofenceEventType,
    val location: LocationData,
    val alertMessage: String
)

data class EmergencyNotificationRequest(
    val deviceId: String,
    val emergencyType: String,
    val message: String,
    val contactInfo: String,
    val location: LocationData? = null
)

data class NotificationStatistics(
    val deviceId: String,
    val totalNotifications: Int,
    val totalRead: Int,
    val totalClicked: Int,
    val readRate: Double,
    val clickRate: Double,
    val typeBreakdown: Map<NotificationType, Int>,
    val priorityBreakdown: Map<NotificationPriority, Int>,
    val categoryBreakdown: Map<NotificationCategory, Int>,
    val dailyStats: List<DailyNotificationStats>
)

data class DailyNotificationStats(
    val date: Long,
    val totalSent: Int,
    val totalRead: Int,
    val totalClicked: Int
)

