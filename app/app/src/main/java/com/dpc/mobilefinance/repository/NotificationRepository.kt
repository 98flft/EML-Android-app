package com.dpc.mobilefinance.repository

import android.content.Context
import com.dpc.mobilefinance.api.ApiClient
import com.dpc.mobilefinance.api.NotificationApiService
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.security.TokenManager
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class NotificationRepository(private val context: Context) {
    
    private val apiService: NotificationApiService = ApiClient.apiService as NotificationApiService
    
    suspend fun getFCMToken(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            Result.success(token)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateFCMToken(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val fcmToken = FirebaseMessaging.getInstance().token.await()
            val deviceId = getDeviceId()
            
            val tokenRequest = FCMTokenRequest(
                deviceId = deviceId,
                token = fcmToken,
                platform = "android",
                appVersion = getAppVersion(),
                deviceModel = getDeviceModel(),
                osVersion = getOSVersion()
            )
            
            val response = apiService.updateFCMToken("Bearer $token", tokenRequest)
            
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
    
    suspend fun getNotificationSettings(): Result<NotificationSettings> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val response = apiService.getNotificationSettings("Bearer $token", deviceId)
            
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
    
    suspend fun updateNotificationSettings(settings: NotificationSettings): Result<NotificationSettings> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val response = apiService.updateNotificationSettings("Bearer $token", deviceId, settings)
            
            if (response.isSuccessful) {
                val updatedSettings = response.body()
                if (updatedSettings != null) {
                    Result.success(updatedSettings)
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
    
    suspend fun getNotificationHistory(
        limit: Int = 50,
        offset: Int = 0,
        type: NotificationType? = null,
        unreadOnly: Boolean = false
    ): Result<List<NotificationData>> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val response = apiService.getNotificationHistory(
                "Bearer $token",
                deviceId,
                limit,
                offset,
                type?.name,
                unreadOnly
            )
            
            if (response.isSuccessful) {
                val notifications = response.body()
                if (notifications != null) {
                    Result.success(notifications)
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
    
    suspend fun markNotificationAsRead(notificationId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val readRequest = NotificationReadRequest(
                notificationId = notificationId,
                deviceId = deviceId
            )
            
            val response = apiService.markNotificationAsRead("Bearer $token", readRequest)
            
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
    
    suspend fun markAllNotificationsAsRead(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val deviceRequest = DeviceRequest(deviceId = deviceId)
            
            val response = apiService.markAllNotificationsAsRead("Bearer $token", deviceRequest)
            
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
    
    suspend fun trackNotificationDelivery(
        notificationId: String,
        status: NotificationStatus,
        errorMessage: String? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val deliveryData = NotificationDeliveryData(
                notificationId = notificationId,
                deviceId = deviceId,
                status = status,
                errorMessage = errorMessage
            )
            
            val response = apiService.trackNotificationDelivery("Bearer $token", deliveryData)
            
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
    
    suspend fun trackNotificationAction(
        notificationId: String,
        actionType: NotificationActionType,
        actionData: Map<String, String>? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val actionData = NotificationActionData(
                notificationId = notificationId,
                deviceId = deviceId,
                actionType = actionType,
                actionData = actionData
            )
            
            val response = apiService.trackNotificationAction("Bearer $token", actionData)
            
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
    
    suspend fun getNotificationTemplates(
        type: NotificationType? = null,
        active: Boolean = true
    ): Result<List<NotificationTemplate>> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = apiService.getNotificationTemplates("Bearer $token", type?.name, active)
            
            if (response.isSuccessful) {
                val templates = response.body()
                if (templates != null) {
                    Result.success(templates)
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
    
    suspend fun sendEmiReminder(
        emiPaymentId: String,
        dueDate: Long,
        amount: Double
    ): Result<NotificationData> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val emiReminderRequest = EmiReminderRequest(
                deviceId = deviceId,
                emiPaymentId = emiPaymentId,
                dueDate = dueDate,
                amount = amount
            )
            
            val response = apiService.sendEmiReminder("Bearer $token", emiReminderRequest)
            
            if (response.isSuccessful) {
                val notification = response.body()
                if (notification != null) {
                    Result.success(notification)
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
    
    suspend fun sendEmiOverdueAlert(
        emiPaymentId: String,
        overdueDays: Int,
        amount: Double,
        lateFee: Double = 0.0
    ): Result<NotificationData> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val emiOverdueRequest = EmiOverdueRequest(
                deviceId = deviceId,
                emiPaymentId = emiPaymentId,
                overdueDays = overdueDays,
                amount = amount,
                lateFee = lateFee
            )
            
            val response = apiService.sendEmiOverdueAlert("Bearer $token", emiOverdueRequest)
            
            if (response.isSuccessful) {
                val notification = response.body()
                if (notification != null) {
                    Result.success(notification)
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
    
    suspend fun sendDeviceLockNotification(
        lockReason: String,
        message: String,
        unlockInstructions: String? = null
    ): Result<NotificationData> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val deviceLockRequest = DeviceLockRequest(
                deviceId = deviceId,
                lockReason = lockReason,
                message = message,
                unlockInstructions = unlockInstructions
            )
            
            val response = apiService.sendDeviceLockNotification("Bearer $token", deviceLockRequest)
            
            if (response.isSuccessful) {
                val notification = response.body()
                if (notification != null) {
                    Result.success(notification)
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
    
    suspend fun sendDeviceUnlockNotification(
        unlockReason: String,
        message: String
    ): Result<NotificationData> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val deviceUnlockRequest = DeviceUnlockRequest(
                deviceId = deviceId,
                unlockReason = unlockReason,
                message = message
            )
            
            val response = apiService.sendDeviceUnlockNotification("Bearer $token", deviceUnlockRequest)
            
            if (response.isSuccessful) {
                val notification = response.body()
                if (notification != null) {
                    Result.success(notification)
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
    
    suspend fun sendGeofenceAlert(
        geofenceId: String,
        eventType: GeofenceEventType,
        location: LocationData,
        alertMessage: String
    ): Result<NotificationData> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val geofenceAlertRequest = GeofenceAlertRequest(
                deviceId = deviceId,
                geofenceId = geofenceId,
                eventType = eventType,
                location = location,
                alertMessage = alertMessage
            )
            
            val response = apiService.sendGeofenceAlert("Bearer $token", geofenceAlertRequest)
            
            if (response.isSuccessful) {
                val notification = response.body()
                if (notification != null) {
                    Result.success(notification)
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
    
    suspend fun sendEmergencyNotification(
        emergencyType: String,
        message: String,
        contactInfo: String,
        location: LocationData? = null
    ): Result<NotificationData> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val emergencyRequest = EmergencyNotificationRequest(
                deviceId = deviceId,
                emergencyType = emergencyType,
                message = message,
                contactInfo = contactInfo,
                location = location
            )
            
            val response = apiService.sendEmergencyNotification("Bearer $token", emergencyRequest)
            
            if (response.isSuccessful) {
                val notification = response.body()
                if (notification != null) {
                    Result.success(notification)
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
    
    suspend fun getNotificationStatistics(
        startDate: Long,
        endDate: Long
    ): Result<NotificationStatistics> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = getDeviceId()
            val response = apiService.getNotificationStatistics("Bearer $token", deviceId, startDate, endDate)
            
            if (response.isSuccessful) {
                val statistics = response.body()
                if (statistics != null) {
                    Result.success(statistics)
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
    
    private fun getDeviceId(): String {
        return android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )
    }
    
    private fun getAppVersion(): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            packageInfo.versionName
        } catch (e: Exception) {
            "1.0.0"
        }
    }
    
    private fun getDeviceModel(): String {
        return "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"
    }
    
    private fun getOSVersion(): String {
        return "Android ${android.os.Build.VERSION.RELEASE}"
    }
    
    fun formatNotificationType(type: NotificationType): String {
        return when (type) {
            NotificationType.EMI_REMINDER -> "EMI Reminder"
            NotificationType.EMI_OVERDUE -> "EMI Overdue"
            NotificationType.EMI_PAID -> "EMI Paid"
            NotificationType.DEVICE_LOCKED -> "Device Locked"
            NotificationType.DEVICE_UNLOCKED -> "Device Unlocked"
            NotificationType.GEOFENCE_ALERT -> "Geofence Alert"
            NotificationType.LOCATION_ALERT -> "Location Alert"
            NotificationType.EMERGENCY_ALERT -> "Emergency Alert"
            NotificationType.SYSTEM_UPDATE -> "System Update"
            NotificationType.CUSTOM_MESSAGE -> "Custom Message"
            NotificationType.PROMOTIONAL -> "Promotional"
            NotificationType.SECURITY_ALERT -> "Security Alert"
            NotificationType.MAINTENANCE -> "Maintenance"
            NotificationType.FEATURE_UPDATE -> "Feature Update"
        }
    }
    
    fun formatNotificationPriority(priority: NotificationPriority): String {
        return when (priority) {
            NotificationPriority.LOW -> "Low"
            NotificationPriority.NORMAL -> "Normal"
            NotificationPriority.HIGH -> "High"
            NotificationPriority.URGENT -> "Urgent"
            NotificationPriority.EMERGENCY -> "Emergency"
        }
    }
    
    fun getPriorityColor(priority: NotificationPriority): Int {
        return when (priority) {
            NotificationPriority.LOW -> android.graphics.Color.parseColor("#4CAF50") // Green
            NotificationPriority.NORMAL -> android.graphics.Color.parseColor("#2196F3") // Blue
            NotificationPriority.HIGH -> android.graphics.Color.parseColor("#FF9800") // Orange
            NotificationPriority.URGENT -> android.graphics.Color.parseColor("#F44336") // Red
            NotificationPriority.EMERGENCY -> android.graphics.Color.parseColor("#9C27B0") // Purple
        }
    }
}

