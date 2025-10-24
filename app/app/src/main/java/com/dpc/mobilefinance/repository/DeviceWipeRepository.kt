package com.dpc.mobilefinance.repository

import com.dpc.mobilefinance.api.ApiClient
import com.dpc.mobilefinance.api.DeviceWipeApiService
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.security.TokenManager
import com.dpc.mobilefinance.service.DeviceWipeService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DeviceWipeRepository(
    private val deviceWipeService: DeviceWipeService
) {
    
    private val apiService: DeviceWipeApiService = ApiClient.apiService as DeviceWipeApiService
    
    suspend fun initiateWipe(
        wipeType: WipeType,
        reason: WipeReason,
        initiatedBy: String,
        customMessage: String? = null
    ): Result<DeviceWipeCommand> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = deviceWipeService.getDeviceId()
            val confirmationCode = deviceWipeService.generateConfirmationCode()
            
            val wipeCommand = DeviceWipeCommand(
                id = "wipe_${System.currentTimeMillis()}",
                deviceId = deviceId,
                wipeType = wipeType,
                reason = reason,
                initiatedBy = initiatedBy,
                confirmationRequired = true,
                confirmationCode = confirmationCode,
                customMessage = customMessage,
                emergencyContact = "Emergency: +91-XXXX-XXXX"
            )
            
            val response = apiService.sendWipeCommand("Bearer $token", wipeCommand)
            
            if (response.isSuccessful) {
                val result = response.body()
                if (result != null) {
                    Result.success(wipeCommand)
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
    
    suspend fun confirmWipeCommand(
        commandId: String,
        confirmationCode: String,
        confirmedBy: String,
        additionalNotes: String? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = deviceWipeService.getDeviceId()
            val confirmation = WipeConfirmation(
                commandId = commandId,
                deviceId = deviceId,
                confirmationCode = confirmationCode,
                confirmedBy = confirmedBy,
                additionalNotes = additionalNotes
            )
            
            val response = apiService.confirmWipeCommand("Bearer $token", confirmation)
            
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
    
    suspend fun executeWipeCommand(
        wipeCommand: DeviceWipeCommand,
        confirmationCode: String? = null
    ): Result<WipeResult> = withContext(Dispatchers.IO) {
        try {
            val result = deviceWipeService.performWipe(wipeCommand, confirmationCode)
            
            // Send result to backend
            val token = TokenManager.getAccessToken()
            if (!token.isNullOrEmpty()) {
                val response = apiService.sendWipeResult("Bearer $token", result)
                if (!response.isSuccessful) {
                    // Log error but don't fail the operation
                    android.util.Log.w("DeviceWipeRepository", "Failed to send wipe result to backend")
                }
            }
            
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getPendingWipeCommands(): Result<List<DeviceWipeCommand>> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = deviceWipeService.getDeviceId()
            val response = apiService.getPendingWipeCommands("Bearer $token", deviceId)
            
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
    
    suspend fun updateWipeProgress(
        commandId: String,
        status: WipeStatus,
        progressPercentage: Int = 0,
        currentStep: String? = null,
        errorMessage: String? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val progress = WipeProgress(
                commandId = commandId,
                deviceId = deviceWipeService.getDeviceId(),
                status = status,
                progressPercentage = progressPercentage,
                currentStep = currentStep,
                errorMessage = errorMessage
            )
            
            val response = apiService.updateWipeProgress("Bearer $token", progress)
            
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
    
    suspend fun getWipeHistory(limit: Int = 50, offset: Int = 0): Result<List<WipeResult>> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = deviceWipeService.getDeviceId()
            val response = apiService.getWipeHistory("Bearer $token", deviceId, limit, offset)
            
            if (response.isSuccessful) {
                val history = response.body()
                if (history != null) {
                    Result.success(history)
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
    
    suspend fun getSafetyCheck(): Result<WipeSafetyCheck> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = deviceWipeService.getDeviceId()
            val response = apiService.getSafetyCheck("Bearer $token", deviceId)
            
            if (response.isSuccessful) {
                val safetyCheck = response.body()
                if (safetyCheck != null) {
                    Result.success(safetyCheck)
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
    
    suspend fun sendEmergencyWipeRequest(
        reason: WipeReason,
        emergencyCode: String,
        contactInfo: String,
        location: String? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = deviceWipeService.getDeviceId()
            val emergencyRequest = EmergencyWipeRequest(
                deviceId = deviceId,
                reason = reason,
                emergencyCode = emergencyCode,
                contactInfo = contactInfo,
                location = location
            )
            
            val response = apiService.sendEmergencyWipeRequest("Bearer $token", emergencyRequest)
            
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
    
    suspend fun cancelWipeCommand(
        commandId: String,
        reason: String,
        cancelledBy: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val deviceId = deviceWipeService.getDeviceId()
            val cancelRequest = WipeCancelRequest(
                commandId = commandId,
                deviceId = deviceId,
                reason = reason,
                cancelledBy = cancelledBy
            )
            
            val response = apiService.cancelWipeCommand("Bearer $token", cancelRequest)
            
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
    
    fun performLocalSafetyCheck(): WipeSafetyCheck {
        return deviceWipeService.performSafetyCheck()
    }
    
    fun isDeviceAdminActive(): Boolean {
        return deviceWipeService.isDeviceAdminActive()
    }
    
    fun getDeviceId(): String {
        return deviceWipeService.getDeviceId()
    }
    
    fun generateConfirmationCode(): String {
        return deviceWipeService.generateConfirmationCode()
    }
    
    fun formatWipeType(wipeType: WipeType): String {
        return when (wipeType) {
            WipeType.FACTORY_RESET -> "Factory Reset"
            WipeType.SELECTIVE_WIPE -> "Selective Wipe"
            WipeType.SECURE_WIPE -> "Secure Wipe"
            WipeType.REMOTE_WIPE -> "Remote Wipe"
            WipeType.EMERGENCY_WIPE -> "Emergency Wipe"
        }
    }
    
    fun formatWipeReason(reason: WipeReason): String {
        return when (reason) {
            WipeReason.THEFT -> "Device Stolen"
            WipeReason.LOSS -> "Device Lost"
            WipeReason.PERMANENT_DEFAULT -> "Payment Default"
            WipeReason.SECURITY_BREACH -> "Security Breach"
            WipeReason.EMPLOYEE_TERMINATION -> "Employee Termination"
            WipeReason.DEVICE_RETIREMENT -> "Device Retirement"
            WipeReason.COMPLIANCE_REQUIREMENT -> "Compliance Requirement"
            WipeReason.USER_REQUEST -> "User Request"
        }
    }
    
    fun formatWipeStatus(status: WipeStatus): String {
        return when (status) {
            WipeStatus.PENDING -> "Pending"
            WipeStatus.CONFIRMATION_REQUIRED -> "Confirmation Required"
            WipeStatus.CONFIRMED -> "Confirmed"
            WipeStatus.IN_PROGRESS -> "In Progress"
            WipeStatus.COMPLETED -> "Completed"
            WipeStatus.FAILED -> "Failed"
            WipeStatus.CANCELLED -> "Cancelled"
            WipeStatus.PARTIAL -> "Partial"
        }
    }
}

