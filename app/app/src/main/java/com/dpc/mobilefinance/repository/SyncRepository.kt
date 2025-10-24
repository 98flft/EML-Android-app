package com.dpc.mobilefinance.repository

import android.content.Context
import com.dpc.mobilefinance.api.ApiClient
import com.dpc.mobilefinance.api.SyncApiService
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.security.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncRepository(private val context: Context) {
    
    private val apiClient = ApiClient.getInstance(context)
    private val syncApiService: SyncApiService = apiClient.syncApiService
    private val tokenManager = TokenManager.getInstance(context)
    
    suspend fun syncDeviceStatus(): Result<SyncResponse> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceData = createDeviceSyncData()
            val response = syncApiService.syncDeviceStatus(token, deviceData)
            
            if (response.isSuccessful) {
                val syncResponse = response.body()
                if (syncResponse != null) {
                    Result.success(syncResponse)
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
    
    suspend fun syncEmiPayment(): Result<SyncResponse> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val emiData = createEmiSyncData()
            val response = syncApiService.syncEmiPayment(token, emiData)
            
            if (response.isSuccessful) {
                val syncResponse = response.body()
                if (syncResponse != null) {
                    Result.success(syncResponse)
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
    
    suspend fun syncDeviceAction(actionData: DeviceActionSyncData): Result<SyncResponse> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = syncApiService.syncDeviceAction(token, actionData)
            
            if (response.isSuccessful) {
                val syncResponse = response.body()
                if (syncResponse != null) {
                    Result.success(syncResponse)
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
    
    suspend fun syncLocation(): Result<SyncResponse> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val locationData = getCurrentLocation()
            if (locationData != null) {
                val response = syncApiService.syncLocationUpdate(token, locationData)
                
                if (response.isSuccessful) {
                    val syncResponse = response.body()
                    if (syncResponse != null) {
                        Result.success(syncResponse)
                    } else {
                        Result.failure(Exception("Empty response"))
                    }
                } else {
                    Result.failure(Exception("API call failed: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Location data not available"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun syncNotificationStatus(notificationData: NotificationData): Result<SyncResponse> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = syncApiService.syncNotificationStatus(token, notificationData)
            
            if (response.isSuccessful) {
                val syncResponse = response.body()
                if (syncResponse != null) {
                    Result.success(syncResponse)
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
    
    suspend fun performFullSync(): Result<SyncResponse> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = tokenManager.getDeviceId()
            val syncRequest = SyncRequest(
                deviceId = deviceId,
                syncType = SyncType.FULL_SYNC,
                data = mapOf(
                    "deviceData" to createDeviceSyncData(),
                    "emiData" to createEmiSyncData(),
                    "locationData" to getCurrentLocation()
                )
            )
            
            val response = syncApiService.performFullSync(token, syncRequest)
            
            if (response.isSuccessful) {
                val syncResponse = response.body()
                if (syncResponse != null) {
                    Result.success(syncResponse)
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
    
    suspend fun performIncrementalSync(lastSyncTime: Long): Result<SyncResponse> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = tokenManager.getDeviceId()
            val syncRequest = SyncRequest(
                deviceId = deviceId,
                syncType = SyncType.INCREMENTAL_SYNC,
                data = mapOf("lastSyncTime" to lastSyncTime)
            )
            
            val response = syncApiService.performIncrementalSync(token, syncRequest)
            
            if (response.isSuccessful) {
                val syncResponse = response.body()
                if (syncResponse != null) {
                    Result.success(syncResponse)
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
    
    suspend fun getDeviceData(lastSyncTime: Long? = null): Result<DeviceSyncData> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = tokenManager.getDeviceId()
            val response = syncApiService.getDeviceData(token, deviceId, lastSyncTime)
            
            if (response.isSuccessful) {
                val deviceData = response.body()
                if (deviceData != null) {
                    Result.success(deviceData)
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
    
    suspend fun getEmiData(lastSyncTime: Long? = null): Result<EmiSyncData> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = tokenManager.getDeviceId()
            val response = syncApiService.getEmiData(token, deviceId, lastSyncTime)
            
            if (response.isSuccessful) {
                val emiData = response.body()
                if (emiData != null) {
                    Result.success(emiData)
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
    
    suspend fun getPendingActions(): Result<List<DeviceActionSyncData>> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = tokenManager.getDeviceId()
            val response = syncApiService.getPendingActions(token, deviceId)
            
            if (response.isSuccessful) {
                val actions = response.body()
                if (actions != null) {
                    Result.success(actions)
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
    
    suspend fun getPendingNotifications(lastSyncTime: Long? = null): Result<List<NotificationData>> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = tokenManager.getDeviceId()
            val response = syncApiService.getPendingNotifications(token, deviceId, lastSyncTime)
            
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
    
    suspend fun getSyncConfig(): Result<SyncConfig> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = tokenManager.getDeviceId()
            val response = syncApiService.getSyncConfig(token, deviceId)
            
            if (response.isSuccessful) {
                val config = response.body()
                if (config != null) {
                    Result.success(config)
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
    
    suspend fun updateSyncConfig(config: SyncConfig): Result<SyncConfig> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = tokenManager.getDeviceId()
            val response = syncApiService.updateSyncConfig(token, deviceId, config)
            
            if (response.isSuccessful) {
                val updatedConfig = response.body()
                if (updatedConfig != null) {
                    Result.success(updatedConfig)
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
    
    suspend fun syncOfflineData(offlineData: List<OfflineSyncData>): Result<OfflineSyncResponse> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = syncApiService.syncOfflineData(token, offlineData)
            
            if (response.isSuccessful) {
                val syncResponse = response.body()
                if (syncResponse != null) {
                    Result.success(syncResponse)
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
    
    suspend fun getRealTimeUpdates(lastUpdateTime: Long? = null): Result<List<RealTimeUpdate>> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = tokenManager.getDeviceId()
            val response = syncApiService.getRealTimeUpdates(token, deviceId, lastUpdateTime)
            
            if (response.isSuccessful) {
                val updates = response.body()
                if (updates != null) {
                    Result.success(updates)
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
    
    suspend fun sendRealTimeUpdate(update: RealTimeUpdate): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = syncApiService.sendRealTimeUpdate(token, update)
            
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
    
    suspend fun logSyncEvent(event: SyncEvent): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = syncApiService.logSyncEvent(token, event)
            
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
    
    suspend fun getSyncStatistics(startDate: Long, endDate: Long): Result<SyncStatistics> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = tokenManager.getDeviceId()
            val response = syncApiService.getSyncStatistics(token, deviceId, startDate, endDate)
            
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
    
    suspend fun getSyncHealth(): Result<SyncHealth> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = tokenManager.getDeviceId()
            val response = syncApiService.getSyncHealth(token, deviceId)
            
            if (response.isSuccessful) {
                val health = response.body()
                if (health != null) {
                    Result.success(health)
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
    
    private fun createDeviceSyncData(): DeviceSyncData {
        val deviceId = tokenManager.getDeviceId()
        val deviceModel = tokenManager.getDeviceModel()
        val osVersion = tokenManager.getOSVersion()
        val appVersion = tokenManager.getAppVersion()
        
        return DeviceSyncData(
            deviceId = deviceId,
            imei = getIMEI(),
            serialNumber = getSerialNumber(),
            deviceModel = deviceModel,
            osVersion = osVersion,
            appVersion = appVersion,
            status = DeviceStatus.ACTIVE,
            isLocked = isDeviceLocked(),
            lockReason = getLockReason(),
            lastSeen = System.currentTimeMillis(),
            location = getCurrentLocation(),
            batteryLevel = getBatteryLevel(),
            networkType = getNetworkType(),
            isOnline = isNetworkAvailable(),
            fcmToken = getFCMToken(),
            deviceInfo = tokenManager.getDeviceInfo()
        )
    }
    
    private fun createEmiSyncData(): EmiSyncData {
        val deviceId = tokenManager.getDeviceId()
        
        return EmiSyncData(
            deviceId = deviceId,
            emiSchedule = getEmiSchedule(),
            paymentStatus = getPaymentStatus(),
            lastPaymentDate = getLastPaymentDate(),
            nextDueDate = getNextDueDate(),
            overdueAmount = getOverdueAmount(),
            lateFee = getLateFee(),
            totalPaid = getTotalPaid(),
            remainingAmount = getRemainingAmount(),
            isOverdue = isOverdue(),
            overdueDays = getOverdueDays()
        )
    }
    
    private fun getIMEI(): String {
        return try {
            val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as android.telephony.TelephonyManager
            telephonyManager.imei ?: "unknown"
        } catch (e: Exception) {
            "unknown"
        }
    }
    
    private fun getSerialNumber(): String {
        return try {
            android.os.Build.SERIAL
        } catch (e: Exception) {
            "unknown"
        }
    }
    
    private fun isDeviceLocked(): Boolean {
        return try {
            val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
            keyguardManager.isKeyguardLocked
        } catch (e: Exception) {
            false
        }
    }
    
    private fun getLockReason(): String? {
        // This would be retrieved from local storage or device admin
        return null
    }
    
    private fun getCurrentLocation(): LocationData? {
        // This would be retrieved from the location service
        return null
    }
    
    private fun getBatteryLevel(): Int? {
        return try {
            val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager
            batteryManager.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
        } catch (e: Exception) {
            null
        }
    }
    
    private fun getNetworkType(): String? {
        return try {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val network = connectivityManager.activeNetwork
            val capabilities = connectivityManager.getNetworkCapabilities(network)
            
            when {
                capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true -> "WiFi"
                capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Cellular"
                capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
                else -> "Unknown"
            }
        } catch (e: Exception) {
            "Unknown"
        }
    }
    
    private fun isNetworkAvailable(): Boolean {
        return try {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val network = connectivityManager.activeNetwork
            val capabilities = connectivityManager.getNetworkCapabilities(network)
            capabilities != null
        } catch (e: Exception) {
            false
        }
    }
    
    private fun getFCMToken(): String? {
        // This would be retrieved from Firebase
        return null
    }
    
    private fun getEmiSchedule(): EmiSchedule {
        // This would be retrieved from local storage
        return EmiSchedule(
            deviceId = tokenManager.getDeviceId(),
            totalAmount = 0.0,
            totalInstallments = 0,
            payments = emptyList()
        )
    }
    
    private fun getPaymentStatus(): PaymentStatus {
        // This would be retrieved from local storage
        return PaymentStatus.PAID
    }
    
    private fun getLastPaymentDate(): Long? {
        // This would be retrieved from local storage
        return null
    }
    
    private fun getNextDueDate(): Long? {
        // This would be retrieved from local storage
        return null
    }
    
    private fun getOverdueAmount(): Double {
        // This would be retrieved from local storage
        return 0.0
    }
    
    private fun getLateFee(): Double {
        // This would be retrieved from local storage
        return 0.0
    }
    
    private fun getTotalPaid(): Double {
        // This would be retrieved from local storage
        return 0.0
    }
    
    private fun getRemainingAmount(): Double {
        // This would be retrieved from local storage
        return 0.0
    }
    
    private fun isOverdue(): Boolean {
        // This would be retrieved from local storage
        return false
    }
    
    private fun getOverdueDays(): Int {
        // This would be retrieved from local storage
        return 0
    }
}

