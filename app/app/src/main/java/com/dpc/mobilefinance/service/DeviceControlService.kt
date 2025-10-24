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

class DeviceControlService(private val context: Context) {
    
    private val devicePolicyManager = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val adminComponent = ComponentName(context, DeviceAdminReceiver::class.java)
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    companion object {
        private const val TAG = "DeviceControlService"
        private const val LOCK_SCREEN_ACTIVITY = "com.dpc.mobilefinance.ui.LockScreenActivity"
    }
    
    fun isDeviceAdminActive(): Boolean {
        return devicePolicyManager.isAdminActive(adminComponent)
    }
    
    suspend fun lockDevice(
        reason: String,
        message: String? = null,
        lockScreenMessage: LockScreenMessage? = null
    ): DeviceControlResponse {
        return withContext(Dispatchers.Main) {
            try {
                if (!isDeviceAdminActive()) {
                    return@withContext DeviceControlResponse(
                        commandId = "",
                        deviceId = "",
                        success = false,
                        message = "Device admin not active",
                        errorCode = "ADMIN_NOT_ACTIVE"
                    )
                }
                
                // Set custom lock screen message if provided
                lockScreenMessage?.let { msg ->
                    setLockScreenMessage(msg)
                }
                
                // Lock the device
                devicePolicyManager.lockNow()
                
                // Log the lock event
                Log.d(TAG, "Device locked: $reason")
                
                DeviceControlResponse(
                    commandId = generateCommandId(),
                    deviceId = getDeviceId(),
                    success = true,
                    message = "Device locked successfully",
                    responseData = mapOf(
                        "reason" to reason,
                        "message" to (message ?: ""),
                        "lockedAt" to System.currentTimeMillis()
                    )
                )
                
            } catch (e: SecurityException) {
                Log.e(TAG, "Failed to lock device: ${e.message}")
                DeviceControlResponse(
                    commandId = "",
                    deviceId = "",
                    success = false,
                    message = "Security exception: ${e.message}",
                    errorCode = "SECURITY_EXCEPTION"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to lock device: ${e.message}")
                DeviceControlResponse(
                    commandId = "",
                    deviceId = "",
                    success = false,
                    message = "Failed to lock device: ${e.message}",
                    errorCode = "UNKNOWN_ERROR"
                )
            }
        }
    }
    
    suspend fun unlockDevice(): DeviceControlResponse {
        return withContext(Dispatchers.Main) {
            try {
                if (!isDeviceAdminActive()) {
                    return@withContext DeviceControlResponse(
                        commandId = "",
                        deviceId = "",
                        success = false,
                        message = "Device admin not active",
                        errorCode = "ADMIN_NOT_ACTIVE"
                    )
                }
                
                // Note: Unlocking requires user interaction or biometric authentication
                // This is a placeholder for unlock logic
                Log.d(TAG, "Device unlock requested")
                
                DeviceControlResponse(
                    commandId = generateCommandId(),
                    deviceId = getDeviceId(),
                    success = true,
                    message = "Device unlock requested",
                    responseData = mapOf(
                        "unlockRequestedAt" to System.currentTimeMillis()
                    )
                )
                
            } catch (e: Exception) {
                Log.e(TAG, "Failed to unlock device: ${e.message}")
                DeviceControlResponse(
                    commandId = "",
                    deviceId = "",
                    success = false,
                    message = "Failed to unlock device: ${e.message}",
                    errorCode = "UNLOCK_FAILED"
                )
            }
        }
    }
    
    suspend fun wipeDevice(): DeviceControlResponse {
        return withContext(Dispatchers.Main) {
            try {
                if (!isDeviceAdminActive()) {
                    return@withContext DeviceControlResponse(
                        commandId = "",
                        deviceId = "",
                        success = false,
                        message = "Device admin not active",
                        errorCode = "ADMIN_NOT_ACTIVE"
                    )
                }
                
                // Wipe device data
                devicePolicyManager.wipeData(0)
                
                Log.d(TAG, "Device wipe initiated")
                
                DeviceControlResponse(
                    commandId = generateCommandId(),
                    deviceId = getDeviceId(),
                    success = true,
                    message = "Device wipe initiated",
                    responseData = mapOf(
                        "wipeInitiatedAt" to System.currentTimeMillis()
                    )
                )
                
            } catch (e: SecurityException) {
                Log.e(TAG, "Failed to wipe device: ${e.message}")
                DeviceControlResponse(
                    commandId = "",
                    deviceId = "",
                    success = false,
                    message = "Security exception: ${e.message}",
                    errorCode = "SECURITY_EXCEPTION"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to wipe device: ${e.message}")
                DeviceControlResponse(
                    commandId = "",
                    deviceId = "",
                    success = false,
                    message = "Failed to wipe device: ${e.message}",
                    errorCode = "WIPE_FAILED"
                )
            }
        }
    }
    
    @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
    suspend fun disableCamera(): DeviceControlResponse {
        return withContext(Dispatchers.Main) {
            try {
                if (!isDeviceAdminActive()) {
                    return@withContext DeviceControlResponse(
                        commandId = "",
                        deviceId = "",
                        success = false,
                        message = "Device admin not active",
                        errorCode = "ADMIN_NOT_ACTIVE"
                    )
                }
                
                devicePolicyManager.setCameraDisabled(adminComponent, true)
                
                Log.d(TAG, "Camera disabled")
                
                DeviceControlResponse(
                    commandId = generateCommandId(),
                    deviceId = getDeviceId(),
                    success = true,
                    message = "Camera disabled successfully"
                )
                
            } catch (e: Exception) {
                Log.e(TAG, "Failed to disable camera: ${e.message}")
                DeviceControlResponse(
                    commandId = "",
                    deviceId = "",
                    success = false,
                    message = "Failed to disable camera: ${e.message}",
                    errorCode = "CAMERA_DISABLE_FAILED"
                )
            }
        }
    }
    
    @RequiresApi(Build.VERSION_CODES.LOLLIPOP)
    suspend fun enableCamera(): DeviceControlResponse {
        return withContext(Dispatchers.Main) {
            try {
                if (!isDeviceAdminActive()) {
                    return@withContext DeviceControlResponse(
                        commandId = "",
                        deviceId = "",
                        success = false,
                        message = "Device admin not active",
                        errorCode = "ADMIN_NOT_ACTIVE"
                    )
                }
                
                devicePolicyManager.setCameraDisabled(adminComponent, false)
                
                Log.d(TAG, "Camera enabled")
                
                DeviceControlResponse(
                    commandId = generateCommandId(),
                    deviceId = getDeviceId(),
                    success = true,
                    message = "Camera enabled successfully"
                )
                
            } catch (e: Exception) {
                Log.e(TAG, "Failed to enable camera: ${e.message}")
                DeviceControlResponse(
                    commandId = "",
                    deviceId = "",
                    success = false,
                    message = "Failed to enable camera: ${e.message}",
                    errorCode = "CAMERA_ENABLE_FAILED"
                )
            }
        }
    }
    
    private fun setLockScreenMessage(message: LockScreenMessage) {
        try {
            // Store lock screen message in SharedPreferences for the lock screen activity to use
            val prefs = context.getSharedPreferences("lock_screen", Context.MODE_PRIVATE)
            prefs.edit().apply {
                putString("title", message.title)
                putString("message", message.message)
                putString("contact_info", message.contactInfo)
                putFloat("payment_amount", message.paymentAmount?.toFloat() ?: 0f)
                putLong("due_date", message.dueDate ?: 0L)
                putBoolean("show_payment_button", message.showPaymentButton)
                putString("background_color", message.backgroundColor)
                putString("text_color", message.textColor)
                putString("button_color", message.buttonColor)
                apply()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set lock screen message: ${e.message}")
        }
    }
    
    fun getDeviceStatus(): DeviceStatus {
        return DeviceStatus(
            deviceId = getDeviceId(),
            isLocked = isDeviceLocked(),
            lockReason = getLockReason(),
            lockMessage = getLockMessage(),
            lockedAt = getLockedAt(),
            lockedBy = getLockedBy(),
            batteryLevel = getBatteryLevel(),
            isOnline = true,
            lastSeen = System.currentTimeMillis(),
            cameraEnabled = !devicePolicyManager.getCameraDisabled(adminComponent)
        )
    }
    
    private fun isDeviceLocked(): Boolean {
        // This is a simplified check - in reality, you'd need to track lock state
        val prefs = context.getSharedPreferences("device_status", Context.MODE_PRIVATE)
        return prefs.getBoolean("is_locked", false)
    }
    
    private fun getLockReason(): String? {
        val prefs = context.getSharedPreferences("device_status", Context.MODE_PRIVATE)
        return prefs.getString("lock_reason", null)
    }
    
    private fun getLockMessage(): String? {
        val prefs = context.getSharedPreferences("device_status", Context.MODE_PRIVATE)
        return prefs.getString("lock_message", null)
    }
    
    private fun getLockedAt(): Long? {
        val prefs = context.getSharedPreferences("device_status", Context.MODE_PRIVATE)
        val timestamp = prefs.getLong("locked_at", 0L)
        return if (timestamp > 0) timestamp else null
    }
    
    private fun getLockedBy(): String? {
        val prefs = context.getSharedPreferences("device_status", Context.MODE_PRIVATE)
        return prefs.getString("locked_by", null)
    }
    
    private fun getBatteryLevel(): Int? {
        // This would typically be obtained from a battery monitoring service
        return null
    }
    
    private fun getDeviceId(): String {
        // This should return the actual device ID (IMEI, Android ID, etc.)
        return android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )
    }
    
    private fun generateCommandId(): String {
        return "cmd_${System.currentTimeMillis()}_${(1000..9999).random()}"
    }
    
    fun updateDeviceStatus(status: DeviceStatus) {
        val prefs = context.getSharedPreferences("device_status", Context.MODE_PRIVATE)
        prefs.edit().apply {
            putBoolean("is_locked", status.isLocked)
            putString("lock_reason", status.lockReason)
            putString("lock_message", status.lockMessage)
            putLong("locked_at", status.lockedAt ?: 0L)
            putString("locked_by", status.lockedBy)
            putInt("battery_level", status.batteryLevel ?: -1)
            putBoolean("is_online", status.isOnline)
            putLong("last_seen", status.lastSeen)
            apply()
        }
    }
    
    fun cleanup() {
        serviceScope.cancel()
    }
}

