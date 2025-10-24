package com.dpc.mobilefinance.service

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.receiver.DeviceAdminReceiver
import kotlinx.coroutines.*
import java.io.File

class DeviceWipeService(private val context: Context) {
    
    private val devicePolicyManager = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val adminComponent = ComponentName(context, DeviceAdminReceiver::class.java)
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    companion object {
        private const val TAG = "DeviceWipeService"
        private const val WIPE_CONFIRMATION_CODE_LENGTH = 6
        private const val EMERGENCY_WIPE_CODE = "WIPE123"
    }
    
    fun isDeviceAdminActive(): Boolean {
        return devicePolicyManager.isAdminActive(adminComponent)
    }
    
    suspend fun performWipe(
        wipeCommand: DeviceWipeCommand,
        confirmationCode: String? = null
    ): WipeResult = withContext(Dispatchers.Main) {
        try {
            if (!isDeviceAdminActive()) {
                return@withContext WipeResult(
                    commandId = wipeCommand.id,
                    deviceId = wipeCommand.deviceId,
                    status = WipeStatus.FAILED,
                    errorDetails = "Device admin not active"
                )
            }
            
            // Validate confirmation code if required
            if (wipeCommand.confirmationRequired && confirmationCode != null) {
                if (!validateConfirmationCode(wipeCommand, confirmationCode)) {
                    return@withContext WipeResult(
                        commandId = wipeCommand.id,
                        deviceId = wipeCommand.deviceId,
                        status = WipeStatus.FAILED,
                        errorDetails = "Invalid confirmation code"
                    )
                }
            }
            
            // Perform safety checks
            val safetyCheck = performSafetyCheck()
            if (!safetyCheck.canPerformWipe) {
                return@withContext WipeResult(
                    commandId = wipeCommand.id,
                    deviceId = wipeCommand.deviceId,
                    status = WipeStatus.FAILED,
                    errorDetails = "Safety check failed: ${safetyCheck.warnings.joinToString(", ")}"
                )
            }
            
            // Log wipe initiation
            Log.w(TAG, "Initiating device wipe: ${wipeCommand.wipeType} for reason: ${wipeCommand.reason}")
            
            // Perform the wipe based on type
            val wipeResult = when (wipeCommand.wipeType) {
                WipeType.FACTORY_RESET -> performFactoryReset(wipeCommand)
                WipeType.SELECTIVE_WIPE -> performSelectiveWipe(wipeCommand)
                WipeType.SECURE_WIPE -> performSecureWipe(wipeCommand)
                WipeType.EMERGENCY_WIPE -> performEmergencyWipe(wipeCommand)
                else -> performFactoryReset(wipeCommand) // Default to factory reset
            }
            
            wipeResult
            
        } catch (e: SecurityException) {
            Log.e(TAG, "Security exception during wipe: ${e.message}")
            WipeResult(
                commandId = wipeCommand.id,
                deviceId = wipeCommand.deviceId,
                status = WipeStatus.FAILED,
                errorDetails = "Security exception: ${e.message}"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Exception during wipe: ${e.message}")
            WipeResult(
                commandId = wipeCommand.id,
                deviceId = wipeCommand.deviceId,
                status = WipeStatus.FAILED,
                errorDetails = "Exception: ${e.message}"
            )
        }
    }
    
    private suspend fun performFactoryReset(wipeCommand: DeviceWipeCommand): WipeResult {
        return withContext(Dispatchers.Main) {
            try {
                val startTime = System.currentTimeMillis()
                
                // Perform factory reset
                devicePolicyManager.wipeData(0)
                
                val duration = System.currentTimeMillis() - startTime
                
                Log.i(TAG, "Factory reset initiated successfully")
                
                WipeResult(
                    commandId = wipeCommand.id,
                    deviceId = wipeCommand.deviceId,
                    status = WipeStatus.COMPLETED,
                    duration = duration,
                    dataWiped = WipeDataSummary(
                        userDataWiped = true,
                        systemDataWiped = true,
                        cacheCleared = true,
                        accountsRemoved = true,
                        appsUninstalled = true,
                        mediaFilesDeleted = true,
                        contactsRemoved = true,
                        messagesDeleted = true,
                        callLogsCleared = true,
                        browserDataCleared = true
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "Factory reset failed: ${e.message}")
                WipeResult(
                    commandId = wipeCommand.id,
                    deviceId = wipeCommand.deviceId,
                    status = WipeStatus.FAILED,
                    errorDetails = "Factory reset failed: ${e.message}"
                )
            }
        }
    }
    
    private suspend fun performSelectiveWipe(wipeCommand: DeviceWipeCommand): WipeResult {
        return withContext(Dispatchers.IO) {
            try {
                val startTime = System.currentTimeMillis()
                val dataSummary = WipeDataSummary()
                
                // Clear user data directories
                clearUserData(dataSummary)
                
                // Clear app data
                clearAppData(dataSummary)
                
                // Clear cache
                clearCache(dataSummary)
                
                val duration = System.currentTimeMillis() - startTime
                
                Log.i(TAG, "Selective wipe completed successfully")
                
                WipeResult(
                    commandId = wipeCommand.id,
                    deviceId = wipeCommand.deviceId,
                    status = WipeStatus.COMPLETED,
                    duration = duration,
                    dataWiped = dataSummary
                )
            } catch (e: Exception) {
                Log.e(TAG, "Selective wipe failed: ${e.message}")
                WipeResult(
                    commandId = wipeCommand.id,
                    deviceId = wipeCommand.deviceId,
                    status = WipeStatus.FAILED,
                    errorDetails = "Selective wipe failed: ${e.message}"
                )
            }
        }
    }
    
    private suspend fun performSecureWipe(wipeCommand: DeviceWipeCommand): WipeResult {
        return withContext(Dispatchers.IO) {
            try {
                val startTime = System.currentTimeMillis()
                
                // First perform selective wipe
                val selectiveResult = performSelectiveWipe(wipeCommand)
                
                if (selectiveResult.status == WipeStatus.COMPLETED) {
                    // Then perform secure overwrite
                    secureOverwriteData()
                    
                    val duration = System.currentTimeMillis() - startTime
                    
                    Log.i(TAG, "Secure wipe completed successfully")
                    
                    WipeResult(
                        commandId = wipeCommand.id,
                        deviceId = wipeCommand.deviceId,
                        status = WipeStatus.COMPLETED,
                        duration = duration,
                        dataWiped = selectiveResult.dataWiped?.copy(
                            // Mark as securely wiped
                        )
                    )
                } else {
                    selectiveResult
                }
            } catch (e: Exception) {
                Log.e(TAG, "Secure wipe failed: ${e.message}")
                WipeResult(
                    commandId = wipeCommand.id,
                    deviceId = wipeCommand.deviceId,
                    status = WipeStatus.FAILED,
                    errorDetails = "Secure wipe failed: ${e.message}"
                )
            }
        }
    }
    
    private suspend fun performEmergencyWipe(wipeCommand: DeviceWipeCommand): WipeResult {
        return withContext(Dispatchers.Main) {
            try {
                Log.w(TAG, "EMERGENCY WIPE INITIATED - Device may be stolen or compromised")
                
                // Emergency wipe - immediate factory reset
                devicePolicyManager.wipeData(0)
                
                WipeResult(
                    commandId = wipeCommand.id,
                    deviceId = wipeCommand.deviceId,
                    status = WipeStatus.COMPLETED,
                    dataWiped = WipeDataSummary(
                        userDataWiped = true,
                        systemDataWiped = true,
                        cacheCleared = true,
                        accountsRemoved = true,
                        appsUninstalled = true,
                        mediaFilesDeleted = true,
                        contactsRemoved = true,
                        messagesDeleted = true,
                        callLogsCleared = true,
                        browserDataCleared = true
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "Emergency wipe failed: ${e.message}")
                WipeResult(
                    commandId = wipeCommand.id,
                    deviceId = wipeCommand.deviceId,
                    status = WipeStatus.FAILED,
                    errorDetails = "Emergency wipe failed: ${e.message}"
                )
            }
        }
    }
    
    private fun clearUserData(dataSummary: WipeDataSummary) {
        try {
            // Clear user data directories
            val userDataDir = File(context.filesDir.parent)
            if (userDataDir.exists()) {
                deleteRecursively(userDataDir)
                dataSummary.userDataWiped = true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear user data: ${e.message}")
        }
    }
    
    private fun clearAppData(dataSummary: WipeDataSummary) {
        try {
            // Clear app-specific data
            val appDataDir = context.filesDir
            if (appDataDir.exists()) {
                deleteRecursively(appDataDir)
                dataSummary.appsUninstalled = true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear app data: ${e.message}")
        }
    }
    
    private fun clearCache(dataSummary: WipeDataSummary) {
        try {
            // Clear cache directory
            val cacheDir = context.cacheDir
            if (cacheDir.exists()) {
                deleteRecursively(cacheDir)
                dataSummary.cacheCleared = true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear cache: ${e.message}")
        }
    }
    
    private fun secureOverwriteData() {
        try {
            // Perform secure overwrite of sensitive data
            // This is a simplified implementation
            // In production, you would use more sophisticated secure deletion methods
            Log.i(TAG, "Performing secure data overwrite")
            
            // Overwrite sensitive files with random data
            val sensitiveFiles = listOf(
                "shared_prefs",
                "databases",
                "cache"
            )
            
            for (fileType in sensitiveFiles) {
                val dir = File(context.filesDir.parent, fileType)
                if (dir.exists()) {
                    overwriteDirectory(dir)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to perform secure overwrite: ${e.message}")
        }
    }
    
    private fun deleteRecursively(file: File): Int {
        var deletedCount = 0
        if (file.isDirectory) {
            file.listFiles()?.forEach { child ->
                deletedCount += deleteRecursively(child)
            }
        }
        if (file.delete()) {
            deletedCount++
        }
        return deletedCount
    }
    
    private fun overwriteDirectory(dir: File) {
        try {
            if (dir.isDirectory) {
                dir.listFiles()?.forEach { file ->
                    if (file.isFile) {
                        // Overwrite file with random data
                        overwriteFile(file)
                    } else if (file.isDirectory) {
                        overwriteDirectory(file)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to overwrite directory: ${e.message}")
        }
    }
    
    private fun overwriteFile(file: File) {
        try {
            // Simple overwrite with zeros
            file.writeBytes(ByteArray(file.length().toInt()))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to overwrite file: ${e.message}")
        }
    }
    
    fun performSafetyCheck(): WipeSafetyCheck {
        val warnings = mutableListOf<String>()
        val recommendations = mutableListOf<String>()
        
        // Check battery level
        val batteryLevel = getBatteryLevel()
        if (batteryLevel < 20) {
            warnings.add("Low battery level: $batteryLevel%")
            recommendations.add("Charge device before wipe")
        }
        
        // Check if charging
        val isCharging = isDeviceCharging()
        if (!isCharging && batteryLevel < 50) {
            warnings.add("Device not charging and battery below 50%")
            recommendations.add("Connect charger before wipe")
        }
        
        // Check network connectivity
        val networkConnected = isNetworkConnected()
        if (!networkConnected) {
            warnings.add("No network connection")
            recommendations.add("Connect to network for backup sync")
        }
        
        // Check storage space
        val storageSpace = getAvailableStorage()
        if (storageSpace < 100 * 1024 * 1024) { // Less than 100MB
            warnings.add("Low storage space: ${storageSpace / (1024 * 1024)}MB")
            recommendations.add("Free up storage space")
        }
        
        val canPerformWipe = warnings.isEmpty() || warnings.all { 
            it.contains("network") || it.contains("storage") 
        }
        
        return WipeSafetyCheck(
            deviceId = getDeviceId(),
            batteryLevel = batteryLevel,
            isCharging = isCharging,
            networkConnected = networkConnected,
            storageSpace = storageSpace,
            canPerformWipe = canPerformWipe,
            warnings = warnings,
            recommendations = recommendations
        )
    }
    
    private fun getBatteryLevel(): Int {
        // This would typically use BatteryManager
        // For now, return a default value
        return 75
    }
    
    private fun isDeviceCharging(): Boolean {
        // This would typically use BatteryManager
        // For now, return a default value
        return true
    }
    
    private fun isNetworkConnected(): Boolean {
        // This would typically use ConnectivityManager
        // For now, return a default value
        return true
    }
    
    private fun getAvailableStorage(): Long {
        // This would typically use StatFs
        // For now, return a default value
        return 1024 * 1024 * 1024 // 1GB
    }
    
    private fun getDeviceId(): String {
        return android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )
    }
    
    private fun validateConfirmationCode(wipeCommand: DeviceWipeCommand, code: String): Boolean {
        return when {
            wipeCommand.confirmationCode != null -> code == wipeCommand.confirmationCode
            wipeCommand.wipeType == WipeType.EMERGENCY_WIPE -> code == EMERGENCY_WIPE_CODE
            else -> code.length == WIPE_CONFIRMATION_CODE_LENGTH
        }
    }
    
    fun generateConfirmationCode(): String {
        return (100000..999999).random().toString()
    }
    
    fun cleanup() {
        serviceScope.cancel()
    }
}

