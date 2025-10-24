package com.dpc.mobilefinance.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.dpc.mobilefinance.R
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.repository.SyncRepository
import com.dpc.mobilefinance.security.TokenManager
import com.dpc.mobilefinance.ui.MainActivity
import kotlinx.coroutines.*
import java.util.concurrent.TimeUnit

class DataSyncService : Service() {
    
    companion object {
        private const val TAG = "DataSyncService"
        private const val NOTIFICATION_ID = 2001
        private const val CHANNEL_ID = "data_sync_channel"
        private const val SYNC_INTERVAL = 5L // 5 minutes
        private const val LOCATION_SYNC_INTERVAL = 1L // 1 minute
        private const val EMI_SYNC_INTERVAL = 10L // 10 minutes
        
        fun startService(context: Context) {
            val intent = Intent(context, DataSyncService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
        
        fun stopService(context: Context) {
            val intent = Intent(context, DataSyncService::class.java)
            context.stopService(intent)
        }
    }
    
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var syncRepository: SyncRepository
    private lateinit var tokenManager: TokenManager
    
    private var deviceSyncJob: Job? = null
    private var locationSyncJob: Job? = null
    private var emiSyncJob: Job? = null
    private var realTimeUpdateJob: Job? = null
    
    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "DataSyncService created")
        
        syncRepository = SyncRepository(this)
        tokenManager = TokenManager.getInstance(this)
        
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
        
        startPeriodicSync()
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "DataSyncService started")
        
        when (intent?.action) {
            "START_SYNC" -> {
                startPeriodicSync()
            }
            "STOP_SYNC" -> {
                stopPeriodicSync()
            }
            "FORCE_SYNC" -> {
                forceSync()
            }
            "SYNC_DEVICE_STATUS" -> {
                syncDeviceStatus()
            }
            "SYNC_EMI_PAYMENT" -> {
                syncEmiPayment()
            }
            "SYNC_LOCATION" -> {
                syncLocation()
            }
        }
        
        return START_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
    
    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "DataSyncService destroyed")
        
        stopPeriodicSync()
        serviceScope.cancel()
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Data Sync Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background data synchronization service"
                setShowBadge(false)
            }
            
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun createNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle("Data Sync Active")
        .setContentText("Synchronizing data with Admin Panel")
        .setSmallIcon(R.drawable.ic_sync)
        .setContentIntent(createPendingIntent())
        .setOngoing(true)
        .setSilent(true)
        .build()
    
    private fun createPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java)
        return PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
    
    private fun startPeriodicSync() {
        Log.d(TAG, "Starting periodic sync")
        
        // Device status sync every 5 minutes
        deviceSyncJob = serviceScope.launch {
            while (isActive) {
                try {
                    syncDeviceStatus()
                    delay(TimeUnit.MINUTES.toMillis(SYNC_INTERVAL))
                } catch (e: Exception) {
                    Log.e(TAG, "Device sync error: ${e.message}")
                    delay(TimeUnit.MINUTES.toMillis(1)) // Retry in 1 minute on error
                }
            }
        }
        
        // Location sync every 1 minute
        locationSyncJob = serviceScope.launch {
            while (isActive) {
                try {
                    syncLocation()
                    delay(TimeUnit.MINUTES.toMillis(LOCATION_SYNC_INTERVAL))
                } catch (e: Exception) {
                    Log.e(TAG, "Location sync error: ${e.message}")
                    delay(TimeUnit.MINUTES.toMillis(1)) // Retry in 1 minute on error
                }
            }
        }
        
        // EMI payment sync every 10 minutes
        emiSyncJob = serviceScope.launch {
            while (isActive) {
                try {
                    syncEmiPayment()
                    delay(TimeUnit.MINUTES.toMillis(EMI_SYNC_INTERVAL))
                } catch (e: Exception) {
                    Log.e(TAG, "EMI sync error: ${e.message}")
                    delay(TimeUnit.MINUTES.toMillis(2)) // Retry in 2 minutes on error
                }
            }
        }
        
        // Real-time updates monitoring
        realTimeUpdateJob = serviceScope.launch {
            while (isActive) {
                try {
                    checkForRealTimeUpdates()
                    delay(TimeUnit.SECONDS.toMillis(30)) // Check every 30 seconds
                } catch (e: Exception) {
                    Log.e(TAG, "Real-time update error: ${e.message}")
                    delay(TimeUnit.MINUTES.toMillis(1)) // Retry in 1 minute on error
                }
            }
        }
    }
    
    private fun stopPeriodicSync() {
        Log.d(TAG, "Stopping periodic sync")
        
        deviceSyncJob?.cancel()
        locationSyncJob?.cancel()
        emiSyncJob?.cancel()
        realTimeUpdateJob?.cancel()
        
        deviceSyncJob = null
        locationSyncJob = null
        emiSyncJob = null
        realTimeUpdateJob = null
    }
    
    private suspend fun syncDeviceStatus() {
        if (!tokenManager.isLoggedIn()) {
            Log.w(TAG, "User not logged in, skipping device sync")
            return
        }
        
        try {
            Log.d(TAG, "Syncing device status")
            
            val result = syncRepository.syncDeviceStatus()
            if (result.isSuccess) {
                Log.d(TAG, "Device status synced successfully")
                logSyncEvent(SyncEventType.SYNC_COMPLETED, "Device status sync completed")
            } else {
                Log.e(TAG, "Device status sync failed: ${result.exceptionOrNull()?.message}")
                logSyncEvent(SyncEventType.SYNC_FAILED, "Device status sync failed: ${result.exceptionOrNull()?.message}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Device status sync error: ${e.message}")
            logSyncEvent(SyncEventType.SYNC_FAILED, "Device status sync error: ${e.message}")
        }
    }
    
    private suspend fun syncEmiPayment() {
        if (!tokenManager.isLoggedIn()) {
            Log.w(TAG, "User not logged in, skipping EMI sync")
            return
        }
        
        try {
            Log.d(TAG, "Syncing EMI payment")
            
            val result = syncRepository.syncEmiPayment()
            if (result.isSuccess) {
                Log.d(TAG, "EMI payment synced successfully")
                logSyncEvent(SyncEventType.SYNC_COMPLETED, "EMI payment sync completed")
            } else {
                Log.e(TAG, "EMI payment sync failed: ${result.exceptionOrNull()?.message}")
                logSyncEvent(SyncEventType.SYNC_FAILED, "EMI payment sync failed: ${result.exceptionOrNull()?.message}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "EMI payment sync error: ${e.message}")
            logSyncEvent(SyncEventType.SYNC_FAILED, "EMI payment sync error: ${e.message}")
        }
    }
    
    private suspend fun syncLocation() {
        if (!tokenManager.isLoggedIn()) {
            Log.w(TAG, "User not logged in, skipping location sync")
            return
        }
        
        try {
            Log.d(TAG, "Syncing location")
            
            val result = syncRepository.syncLocation()
            if (result.isSuccess) {
                Log.d(TAG, "Location synced successfully")
                logSyncEvent(SyncEventType.SYNC_COMPLETED, "Location sync completed")
            } else {
                Log.e(TAG, "Location sync failed: ${result.exceptionOrNull()?.message}")
                logSyncEvent(SyncEventType.SYNC_FAILED, "Location sync failed: ${result.exceptionOrNull()?.message}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Location sync error: ${e.message}")
            logSyncEvent(SyncEventType.SYNC_FAILED, "Location sync error: ${e.message}")
        }
    }
    
    private suspend fun checkForRealTimeUpdates() {
        if (!tokenManager.isLoggedIn()) {
            return
        }
        
        try {
            val result = syncRepository.getRealTimeUpdates()
            if (result.isSuccess) {
                val updates = result.getOrNull() ?: emptyList()
                if (updates.isNotEmpty()) {
                    Log.d(TAG, "Received ${updates.size} real-time updates")
                    processRealTimeUpdates(updates)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Real-time update check error: ${e.message}")
        }
    }
    
    private suspend fun processRealTimeUpdates(updates: List<RealTimeUpdate>) {
        for (update in updates) {
            try {
                when (update.updateType) {
                    UpdateType.DEVICE_LOCKED -> {
                        handleDeviceLocked(update)
                    }
                    UpdateType.DEVICE_UNLOCKED -> {
                        handleDeviceUnlocked(update)
                    }
                    UpdateType.DEVICE_WIPED -> {
                        handleDeviceWiped(update)
                    }
                    UpdateType.EMI_PAID -> {
                        handleEmiPaid(update)
                    }
                    UpdateType.EMI_OVERDUE -> {
                        handleEmiOverdue(update)
                    }
                    UpdateType.CONFIG_UPDATED -> {
                        handleConfigUpdated(update)
                    }
                    else -> {
                        Log.d(TAG, "Unhandled update type: ${update.updateType}")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error processing real-time update: ${e.message}")
            }
        }
    }
    
    private suspend fun handleDeviceLocked(update: RealTimeUpdate) {
        Log.d(TAG, "Handling device locked update")
        // Implement device lock logic
        // This would trigger the device lock functionality
    }
    
    private suspend fun handleDeviceUnlocked(update: RealTimeUpdate) {
        Log.d(TAG, "Handling device unlocked update")
        // Implement device unlock logic
        // This would trigger the device unlock functionality
    }
    
    private suspend fun handleDeviceWiped(update: RealTimeUpdate) {
        Log.d(TAG, "Handling device wiped update")
        // Implement device wipe logic
        // This would trigger the device wipe functionality
    }
    
    private suspend fun handleEmiPaid(update: RealTimeUpdate) {
        Log.d(TAG, "Handling EMI paid update")
        // Update local EMI payment status
        // Send notification to user
    }
    
    private suspend fun handleEmiOverdue(update: RealTimeUpdate) {
        Log.d(TAG, "Handling EMI overdue update")
        // Update local EMI payment status
        // Trigger device lock if configured
        // Send notification to user
    }
    
    private suspend fun handleConfigUpdated(update: RealTimeUpdate) {
        Log.d(TAG, "Handling config updated")
        // Update local configuration
        // Apply new sync intervals if changed
    }
    
    private suspend fun forceSync() {
        Log.d(TAG, "Force sync requested")
        
        try {
            logSyncEvent(SyncEventType.SYNC_STARTED, "Force sync started")
            
            // Perform full sync
            val result = syncRepository.performFullSync()
            if (result.isSuccess) {
                Log.d(TAG, "Force sync completed successfully")
                logSyncEvent(SyncEventType.SYNC_COMPLETED, "Force sync completed")
            } else {
                Log.e(TAG, "Force sync failed: ${result.exceptionOrNull()?.message}")
                logSyncEvent(SyncEventType.SYNC_FAILED, "Force sync failed: ${result.exceptionOrNull()?.message}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Force sync error: ${e.message}")
            logSyncEvent(SyncEventType.SYNC_FAILED, "Force sync error: ${e.message}")
        }
    }
    
    private suspend fun logSyncEvent(eventType: SyncEventType, description: String) {
        try {
            val event = SyncEvent(
                deviceId = tokenManager.getDeviceId(),
                eventType = eventType,
                description = description,
                timestamp = System.currentTimeMillis()
            )
            
            syncRepository.logSyncEvent(event)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to log sync event: ${e.message}")
        }
    }
    
    fun updateNotification(message: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Data Sync Active")
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_sync)
            .setContentIntent(createPendingIntent())
            .setOngoing(true)
            .setSilent(true)
            .build()
        
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}

