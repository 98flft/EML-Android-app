package com.dpc.mobilefinance.repository

import com.dpc.mobilefinance.api.ApiClient
import com.dpc.mobilefinance.api.DeviceControlApiService
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.security.TokenManager
import com.dpc.mobilefinance.service.DeviceControlService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DeviceControlRepository(
    private val deviceControlService: DeviceControlService
) {
    
    private val apiService: DeviceControlApiService = ApiClient.apiService as DeviceControlApiService
    
    suspend fun lockDevice(
        reason: String,
        message: String? = null,
        lockScreenMessage: LockScreenMessage? = null
    ): Result<DeviceControlResponse> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            // Execute local lock command
            val localResponse = deviceControlService.lockDevice(reason, message, lockScreenMessage)
            
            if (localResponse.success) {
                // Send command to backend
                val command = DeviceControlCommand(
                    id = localResponse.commandId,
                    deviceId = localResponse.deviceId,
                    command = DeviceCommand.LOCK,
                    reason = reason,
                    message = message,
                    executedBy = "mobile_app",
                    status = CommandStatus.COMPLETED
                )
                
                val apiResponse = apiService.sendDeviceCommand("Bearer $token", command)
                
                if (apiResponse.isSuccessful) {
                    Result.success(localResponse)
                } else {
                    Result.failure(Exception("Failed to sync lock command with backend"))
                }
            } else {
                Result.failure(Exception(localResponse.message ?: "Failed to lock device"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun unlockDevice(): Result<DeviceControlResponse> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            // Execute local unlock command
            val localResponse = deviceControlService.unlockDevice()
            
            if (localResponse.success) {
                // Send command to backend
                val command = DeviceControlCommand(
                    id = localResponse.commandId,
                    deviceId = localResponse.deviceId,
                    command = DeviceCommand.UNLOCK,
                    reason = "Payment made",
                    executedBy = "mobile_app",
                    status = CommandStatus.COMPLETED
                )
                
                val apiResponse = apiService.sendDeviceCommand("Bearer $token", command)
                
                if (apiResponse.isSuccessful) {
                    Result.success(localResponse)
                } else {
                    Result.failure(Exception("Failed to sync unlock command with backend"))
                }
            } else {
                Result.failure(Exception(localResponse.message ?: "Failed to unlock device"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun wipeDevice(reason: String): Result<DeviceControlResponse> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            // Execute local wipe command
            val localResponse = deviceControlService.wipeDevice()
            
            if (localResponse.success) {
                // Send command to backend
                val command = DeviceControlCommand(
                    id = localResponse.commandId,
                    deviceId = localResponse.deviceId,
                    command = DeviceCommand.WIPE_DATA,
                    reason = reason,
                    executedBy = "mobile_app",
                    status = CommandStatus.COMPLETED
                )
                
                val apiResponse = apiService.sendDeviceCommand("Bearer $token", command)
                
                if (apiResponse.isSuccessful) {
                    Result.success(localResponse)
                } else {
                    Result.failure(Exception("Failed to sync wipe command with backend"))
                }
            } else {
                Result.failure(Exception(localResponse.message ?: "Failed to wipe device"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getPendingCommands(): Result<List<DeviceControlCommand>> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = deviceControlService.getDeviceStatus().deviceId
            val response = apiService.getPendingCommands("Bearer $token", deviceId)
            
            if (response.isSuccessful) {
                val commands = response.body()
                if (commands != null) {
                    Result.success(commands)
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
    
    suspend fun updateDeviceStatus(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceStatus = deviceControlService.getDeviceStatus()
            val response = apiService.updateDeviceStatus("Bearer $token", deviceStatus)
            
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
    
    suspend fun sendDeviceEvent(event: DeviceControlEvent): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = apiService.sendDeviceEvent("Bearer $token", event)
            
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
    
    suspend fun getDeviceEvents(limit: Int = 50, offset: Int = 0): Result<List<DeviceControlEvent>> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = deviceControlService.getDeviceStatus().deviceId
            val response = apiService.getDeviceEvents("Bearer $token", deviceId, limit, offset)
            
            if (response.isSuccessful) {
                val events = response.body()
                if (events != null) {
                    Result.success(events)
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
    
    fun getDeviceStatus(): DeviceStatus {
        return deviceControlService.getDeviceStatus()
    }
    
    fun isDeviceAdminActive(): Boolean {
        return deviceControlService.isDeviceAdminActive()
    }
    
    suspend fun lockDeviceForOverduePayment(
        paymentAmount: Double,
        dueDate: Long,
        customerName: String
    ): Result<DeviceControlResponse> = withContext(Dispatchers.IO) {
        try {
            val lockScreenMessage = LockScreenMessage(
                title = "Payment Overdue",
                message = "Dear $customerName, your EMI payment of ₹${String.format("%.2f", paymentAmount)} is overdue. Please make the payment immediately to unlock your device.",
                contactInfo = "Contact Support: +91-XXXX-XXXX",
                paymentAmount = paymentAmount,
                dueDate = dueDate,
                showPaymentButton = true,
                backgroundColor = "#FF000000",
                textColor = "#FFFFFFFF",
                buttonColor = "#FF4CAF50"
            )
            
            lockDevice(
                reason = "EMI Payment Overdue",
                message = "Payment overdue for ₹${String.format("%.2f", paymentAmount)}",
                lockScreenMessage = lockScreenMessage
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun unlockDeviceForPaymentMade(
        paymentAmount: Double,
        customerName: String
    ): Result<DeviceControlResponse> = withContext(Dispatchers.IO) {
        try {
            val result = unlockDevice()
            
            if (result.isSuccess) {
                // Send payment made event
                val event = DeviceControlEvent(
                    eventId = "event_${System.currentTimeMillis()}",
                    deviceId = getDeviceStatus().deviceId,
                    eventType = EventType.PAYMENT_MADE,
                    reason = "Payment of ₹${String.format("%.2f", paymentAmount)} made by $customerName",
                    data = mapOf(
                        "paymentAmount" to paymentAmount,
                        "customerName" to customerName,
                        "paymentDate" to System.currentTimeMillis()
                    )
                )
                
                sendDeviceEvent(event)
            }
            
            result
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

