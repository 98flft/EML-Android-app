package com.dpc.mobilefinance.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import com.dpc.mobilefinance.api.ApiClient
import com.dpc.mobilefinance.api.DeviceControlApiService
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.security.TokenManager
import kotlinx.coroutines.*
import java.util.concurrent.TimeUnit

class DeviceControlSyncService : Service() {
    
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val deviceControlService = DeviceControlService(this)
    private val apiService: DeviceControlApiService = ApiClient.apiService as DeviceControlApiService
    
    companion object {
        private const val TAG = "DeviceControlSyncService"
        private const val SYNC_INTERVAL_MINUTES = 1L
        private const val COMMAND_CHECK_INTERVAL_SECONDS = 30L
    }
    
    private var syncJob: Job? = null
    private var commandCheckJob: Job? = null
    
    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "DeviceControlSyncService created")
        startPeriodicSync()
        startCommandChecking()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "DeviceControlSyncService started")
        
        when (intent?.action) {
            "SYNC_DEVICE_STATUS" -> {
                syncDeviceStatus()
            }
            "CHECK_PENDING_COMMANDS" -> {
                checkPendingCommands()
            }
            "LOCK_DEVICE" -> {
                val reason = intent.getStringExtra("reason") ?: "Payment Overdue"
                val message = intent.getStringExtra("message")
                lockDevice(reason, message)
            }
            "UNLOCK_DEVICE" -> {
                unlockDevice()
            }
        }
        
        return START_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    private fun startPeriodicSync() {
        syncJob = serviceScope.launch {
            while (isActive) {
                try {
                    syncDeviceStatus()
                    delay(TimeUnit.MINUTES.toMillis(SYNC_INTERVAL_MINUTES))
                } catch (e: Exception) {
                    Log.e(TAG, "Error in periodic sync: ${e.message}")
                    delay(TimeUnit.MINUTES.toMillis(5)) // Retry after 5 minutes on error
                }
            }
        }
    }
    
    private fun startCommandChecking() {
        commandCheckJob = serviceScope.launch {
            while (isActive) {
                try {
                    checkPendingCommands()
                    delay(TimeUnit.SECONDS.toMillis(COMMAND_CHECK_INTERVAL_SECONDS))
                } catch (e: Exception) {
                    Log.e(TAG, "Error checking pending commands: ${e.message}")
                    delay(TimeUnit.MINUTES.toMillis(1)) // Retry after 1 minute on error
                }
            }
        }
    }
    
    private suspend fun syncDeviceStatus() {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                Log.w(TAG, "No authentication token available for sync")
                return
            }
            
            val deviceStatus = deviceControlService.getDeviceStatus()
            val response = apiService.updateDeviceStatus("Bearer $token", deviceStatus)
            
            if (response.isSuccessful) {
                Log.d(TAG, "Device status synced successfully")
            } else {
                Log.e(TAG, "Failed to sync device status: ${response.code()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error syncing device status: ${e.message}")
        }
    }
    
    private suspend fun checkPendingCommands() {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                Log.w(TAG, "No authentication token available for command check")
                return
            }
            
            val deviceId = deviceControlService.getDeviceStatus().deviceId
            val response = apiService.getPendingCommands("Bearer $token", deviceId)
            
            if (response.isSuccessful) {
                val commands = response.body()
                commands?.let { commandList ->
                    for (command in commandList) {
                        executeCommand(command)
                    }
                }
            } else {
                Log.e(TAG, "Failed to get pending commands: ${response.code()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking pending commands: ${e.message}")
        }
    }
    
    private suspend fun executeCommand(command: DeviceControlCommand) {
        try {
            Log.d(TAG, "Executing command: ${command.command} for reason: ${command.reason}")
            
            val response = when (command.command) {
                DeviceCommand.LOCK -> {
                    val lockScreenMessage = LockScreenMessage(
                        title = "Payment Overdue",
                        message = command.message ?: "Your EMI payment is overdue. Please contact us immediately.",
                        contactInfo = "Contact: +91-XXXX-XXXX",
                        paymentAmount = null,
                        dueDate = null,
                        showPaymentButton = true,
                        backgroundColor = "#FF000000",
                        textColor = "#FFFFFFFF",
                        buttonColor = "#FF4CAF50"
                    )
                    deviceControlService.lockDevice(command.reason, command.message, lockScreenMessage)
                }
                DeviceCommand.UNLOCK -> {
                    deviceControlService.unlockDevice()
                }
                DeviceCommand.WIPE_DATA -> {
                    deviceControlService.wipeDevice()
                }
                DeviceCommand.DISABLE_CAMERA -> {
                    deviceControlService.disableCamera()
                }
                DeviceCommand.ENABLE_CAMERA -> {
                    deviceControlService.enableCamera()
                }
                else -> {
                    DeviceControlResponse(
                        commandId = command.id,
                        deviceId = command.deviceId,
                        success = false,
                        message = "Command not implemented: ${command.command}",
                        errorCode = "NOT_IMPLEMENTED"
                    )
                }
            }
            
            // Send response back to server
            sendCommandResponse(response)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error executing command ${command.command}: ${e.message}")
            
            val errorResponse = DeviceControlResponse(
                commandId = command.id,
                deviceId = command.deviceId,
                success = false,
                message = "Command execution failed: ${e.message}",
                errorCode = "EXECUTION_ERROR"
            )
            
            sendCommandResponse(errorResponse)
        }
    }
    
    private suspend fun sendCommandResponse(response: DeviceControlResponse) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                Log.w(TAG, "No authentication token available for command response")
                return
            }
            
            val statusUpdate = CommandStatusUpdate(
                commandId = response.commandId,
                status = if (response.success) CommandStatus.COMPLETED else CommandStatus.FAILED,
                message = response.message,
                errorCode = response.errorCode,
                executedAt = response.executedAt,
                responseData = response.responseData
            )
            
            val apiResponse = apiService.updateCommandStatus("Bearer $token", response.commandId, statusUpdate)
            
            if (apiResponse.isSuccessful) {
                Log.d(TAG, "Command response sent successfully")
            } else {
                Log.e(TAG, "Failed to send command response: ${apiResponse.code()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error sending command response: ${e.message}")
        }
    }
    
    private suspend fun lockDevice(reason: String, message: String?) {
        try {
            val lockScreenMessage = LockScreenMessage(
                title = "Payment Overdue",
                message = message ?: "Your EMI payment is overdue. Please contact us immediately.",
                contactInfo = "Contact: +91-XXXX-XXXX",
                paymentAmount = null,
                dueDate = null,
                showPaymentButton = true,
                backgroundColor = "#FF000000",
                textColor = "#FFFFFFFF",
                buttonColor = "#FF4CAF50"
            )
            
            val response = deviceControlService.lockDevice(reason, message, lockScreenMessage)
            
            if (response.success) {
                // Send device event
                sendDeviceEvent(DeviceControlEvent(
                    eventId = "event_${System.currentTimeMillis()}",
                    deviceId = response.deviceId,
                    eventType = EventType.DEVICE_LOCKED,
                    command = DeviceCommand.LOCK,
                    reason = reason,
                    data = mapOf(
                        "message" to (message ?: ""),
                        "lockedAt" to System.currentTimeMillis()
                    )
                ))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error locking device: ${e.message}")
        }
    }
    
    private suspend fun unlockDevice() {
        try {
            val response = deviceControlService.unlockDevice()
            
            if (response.success) {
                // Send device event
                sendDeviceEvent(DeviceControlEvent(
                    eventId = "event_${System.currentTimeMillis()}",
                    deviceId = response.deviceId,
                    eventType = EventType.DEVICE_UNLOCKED,
                    command = DeviceCommand.UNLOCK,
                    reason = "Payment made",
                    data = mapOf(
                        "unlockedAt" to System.currentTimeMillis()
                    )
                ))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error unlocking device: ${e.message}")
        }
    }
    
    private suspend fun sendDeviceEvent(event: DeviceControlEvent) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                Log.w(TAG, "No authentication token available for device event")
                return
            }
            
            val response = apiService.sendDeviceEvent("Bearer $token", event)
            
            if (response.isSuccessful) {
                Log.d(TAG, "Device event sent successfully: ${event.eventType}")
            } else {
                Log.e(TAG, "Failed to send device event: ${response.code()}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error sending device event: ${e.message}")
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "DeviceControlSyncService destroyed")
        syncJob?.cancel()
        commandCheckJob?.cancel()
        serviceScope.cancel()
    }
}

