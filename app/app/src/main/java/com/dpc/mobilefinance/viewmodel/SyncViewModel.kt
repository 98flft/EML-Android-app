package com.dpc.mobilefinance.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.repository.SyncRepository
import com.dpc.mobilefinance.service.DataSyncService
import kotlinx.coroutines.launch

class SyncViewModel(application: Application) : AndroidViewModel(application) {
    
    private val syncRepository = SyncRepository(application)
    
    private val _syncConfig = MutableLiveData<SyncConfig>()
    val syncConfig: LiveData<SyncConfig> = _syncConfig
    
    private val _syncStatistics = MutableLiveData<SyncStatistics>()
    val syncStatistics: LiveData<SyncStatistics> = _syncStatistics
    
    private val _syncHealth = MutableLiveData<SyncHealth>()
    val syncHealth: LiveData<SyncHealth> = _syncHealth
    
    private val _pendingActions = MutableLiveData<List<DeviceActionSyncData>>()
    val pendingActions: LiveData<List<DeviceActionSyncData>> = _pendingActions
    
    private val _realTimeUpdates = MutableLiveData<List<RealTimeUpdate>>()
    val realTimeUpdates: LiveData<List<RealTimeUpdate>> = _realTimeUpdates
    
    private val _syncEvents = MutableLiveData<List<SyncEvent>>()
    val syncEvents: LiveData<List<SyncEvent>> = _syncEvents
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage
    
    private val _lastSyncTime = MutableLiveData<Long>()
    val lastSyncTime: LiveData<Long> = _lastSyncTime
    
    private val _isSyncActive = MutableLiveData<Boolean>()
    val isSyncActive: LiveData<Boolean> = _isSyncActive
    
    init {
        loadSyncConfig()
        loadSyncStatistics()
        loadSyncHealth()
        loadPendingActions()
        loadRealTimeUpdates()
        loadSyncEvents()
    }
    
    fun loadSyncConfig() {
        viewModelScope.launch {
            try {
                val result = syncRepository.getSyncConfig()
                if (result.isSuccess) {
                    _syncConfig.value = result.getOrNull()
                } else {
                    _errorMessage.value = "Failed to load sync config: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading sync config: ${e.message}"
            }
        }
    }
    
    fun updateSyncConfig(config: SyncConfig) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = syncRepository.updateSyncConfig(config)
                if (result.isSuccess) {
                    _syncConfig.value = result.getOrNull()
                    _errorMessage.value = "Sync config updated successfully"
                } else {
                    _errorMessage.value = "Failed to update sync config: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error updating sync config: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadSyncStatistics() {
        viewModelScope.launch {
            try {
                val endDate = System.currentTimeMillis()
                val startDate = endDate - (30 * 24 * 60 * 60 * 1000L) // Last 30 days
                
                val result = syncRepository.getSyncStatistics(startDate, endDate)
                if (result.isSuccess) {
                    _syncStatistics.value = result.getOrNull()
                } else {
                    _errorMessage.value = "Failed to load sync statistics: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading sync statistics: ${e.message}"
            }
        }
    }
    
    fun loadSyncHealth() {
        viewModelScope.launch {
            try {
                val result = syncRepository.getSyncHealth()
                if (result.isSuccess) {
                    _syncHealth.value = result.getOrNull()
                } else {
                    _errorMessage.value = "Failed to load sync health: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading sync health: ${e.message}"
            }
        }
    }
    
    fun loadPendingActions() {
        viewModelScope.launch {
            try {
                val result = syncRepository.getPendingActions()
                if (result.isSuccess) {
                    _pendingActions.value = result.getOrNull() ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to load pending actions: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading pending actions: ${e.message}"
            }
        }
    }
    
    fun loadRealTimeUpdates() {
        viewModelScope.launch {
            try {
                val result = syncRepository.getRealTimeUpdates()
                if (result.isSuccess) {
                    _realTimeUpdates.value = result.getOrNull() ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to load real-time updates: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading real-time updates: ${e.message}"
            }
        }
    }
    
    fun loadSyncEvents() {
        viewModelScope.launch {
            try {
                val endDate = System.currentTimeMillis()
                val startDate = endDate - (7 * 24 * 60 * 60 * 1000L) // Last 7 days
                
                // This would need to be implemented in the repository
                // val result = syncRepository.getSyncEvents(startDate, endDate)
                // if (result.isSuccess) {
                //     _syncEvents.value = result.getOrNull() ?: emptyList()
                // }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading sync events: ${e.message}"
            }
        }
    }
    
    fun performFullSync() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = syncRepository.performFullSync()
                if (result.isSuccess) {
                    _lastSyncTime.value = System.currentTimeMillis()
                    _errorMessage.value = "Full sync completed successfully"
                    // Refresh all data
                    loadSyncConfig()
                    loadSyncStatistics()
                    loadSyncHealth()
                    loadPendingActions()
                    loadRealTimeUpdates()
                } else {
                    _errorMessage.value = "Full sync failed: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Full sync error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun performIncrementalSync() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val lastSyncTime = _lastSyncTime.value ?: 0L
                val result = syncRepository.performIncrementalSync(lastSyncTime)
                if (result.isSuccess) {
                    _lastSyncTime.value = System.currentTimeMillis()
                    _errorMessage.value = "Incremental sync completed successfully"
                    // Refresh relevant data
                    loadPendingActions()
                    loadRealTimeUpdates()
                } else {
                    _errorMessage.value = "Incremental sync failed: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Incremental sync error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun syncDeviceStatus() {
        viewModelScope.launch {
            try {
                val result = syncRepository.syncDeviceStatus()
                if (result.isSuccess) {
                    _lastSyncTime.value = System.currentTimeMillis()
                    _errorMessage.value = "Device status synced successfully"
                } else {
                    _errorMessage.value = "Device status sync failed: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Device status sync error: ${e.message}"
            }
        }
    }
    
    fun syncEmiPayment() {
        viewModelScope.launch {
            try {
                val result = syncRepository.syncEmiPayment()
                if (result.isSuccess) {
                    _lastSyncTime.value = System.currentTimeMillis()
                    _errorMessage.value = "EMI payment synced successfully"
                } else {
                    _errorMessage.value = "EMI payment sync failed: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "EMI payment sync error: ${e.message}"
            }
        }
    }
    
    fun syncLocation() {
        viewModelScope.launch {
            try {
                val result = syncRepository.syncLocation()
                if (result.isSuccess) {
                    _lastSyncTime.value = System.currentTimeMillis()
                    _errorMessage.value = "Location synced successfully"
                } else {
                    _errorMessage.value = "Location sync failed: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Location sync error: ${e.message}"
            }
        }
    }
    
    fun syncDeviceAction(actionData: DeviceActionSyncData) {
        viewModelScope.launch {
            try {
                val result = syncRepository.syncDeviceAction(actionData)
                if (result.isSuccess) {
                    _lastSyncTime.value = System.currentTimeMillis()
                    _errorMessage.value = "Device action synced successfully"
                    loadPendingActions() // Refresh pending actions
                } else {
                    _errorMessage.value = "Device action sync failed: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Device action sync error: ${e.message}"
            }
        }
    }
    
    fun sendRealTimeUpdate(update: RealTimeUpdate) {
        viewModelScope.launch {
            try {
                val result = syncRepository.sendRealTimeUpdate(update)
                if (result.isSuccess) {
                    _errorMessage.value = "Real-time update sent successfully"
                } else {
                    _errorMessage.value = "Real-time update failed: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Real-time update error: ${e.message}"
            }
        }
    }
    
    fun startSyncService() {
        val context = getApplication<Application>()
        DataSyncService.startService(context)
        _isSyncActive.value = true
        _errorMessage.value = "Sync service started"
    }
    
    fun stopSyncService() {
        val context = getApplication<Application>()
        DataSyncService.stopService(context)
        _isSyncActive.value = false
        _errorMessage.value = "Sync service stopped"
    }
    
    fun forceSync() {
        val context = getApplication<Application>()
        val intent = Intent(context, DataSyncService::class.java).apply {
            action = "FORCE_SYNC"
        }
        context.startService(intent)
        _errorMessage.value = "Force sync initiated"
    }
    
    fun refreshData() {
        loadSyncConfig()
        loadSyncStatistics()
        loadSyncHealth()
        loadPendingActions()
        loadRealTimeUpdates()
        loadSyncEvents()
    }
    
    fun clearError() {
        _errorMessage.value = null
    }
    
    fun formatSyncType(type: SyncType): String {
        return when (type) {
            SyncType.DEVICE_STATUS -> "Device Status"
            SyncType.EMI_PAYMENT -> "EMI Payment"
            SyncType.DEVICE_ACTION -> "Device Action"
            SyncType.LOCATION_UPDATE -> "Location Update"
            SyncType.NOTIFICATION_STATUS -> "Notification Status"
            SyncType.FULL_SYNC -> "Full Sync"
            SyncType.INCREMENTAL_SYNC -> "Incremental Sync"
        }
    }
    
    fun formatActionStatus(status: ActionStatus): String {
        return when (status) {
            ActionStatus.PENDING -> "Pending"
            ActionStatus.SENT -> "Sent"
            ActionStatus.CONFIRMED -> "Confirmed"
            ActionStatus.FAILED -> "Failed"
            ActionStatus.RETRYING -> "Retrying"
            ActionStatus.CANCELLED -> "Cancelled"
        }
    }
    
    fun getActionStatusColor(status: ActionStatus): Int {
        return when (status) {
            ActionStatus.PENDING -> android.graphics.Color.parseColor("#FF9800") // Orange
            ActionStatus.SENT -> android.graphics.Color.parseColor("#2196F3") // Blue
            ActionStatus.CONFIRMED -> android.graphics.Color.parseColor("#4CAF50") // Green
            ActionStatus.FAILED -> android.graphics.Color.parseColor("#F44336") // Red
            ActionStatus.RETRYING -> android.graphics.Color.parseColor("#9C27B0") // Purple
            ActionStatus.CANCELLED -> android.graphics.Color.parseColor("#9E9E9E") // Grey
        }
    }
    
    fun formatUpdateType(type: UpdateType): String {
        return when (type) {
            UpdateType.DEVICE_LOCKED -> "Device Locked"
            UpdateType.DEVICE_UNLOCKED -> "Device Unlocked"
            UpdateType.DEVICE_WIPED -> "Device Wiped"
            UpdateType.EMI_PAID -> "EMI Paid"
            UpdateType.EMI_OVERDUE -> "EMI Overdue"
            UpdateType.LOCATION_CHANGED -> "Location Changed"
            UpdateType.GEOFENCE_VIOLATION -> "Geofence Violation"
            UpdateType.NOTIFICATION_SENT -> "Notification Sent"
            UpdateType.NOTIFICATION_READ -> "Notification Read"
            UpdateType.DEVICE_STATUS_CHANGED -> "Device Status Changed"
            UpdateType.CONFIG_UPDATED -> "Config Updated"
        }
    }
    
    fun formatUpdatePriority(priority: UpdatePriority): String {
        return when (priority) {
            UpdatePriority.LOW -> "Low"
            UpdatePriority.NORMAL -> "Normal"
            UpdatePriority.HIGH -> "High"
            UpdatePriority.URGENT -> "Urgent"
            UpdatePriority.CRITICAL -> "Critical"
        }
    }
    
    fun getUpdatePriorityColor(priority: UpdatePriority): Int {
        return when (priority) {
            UpdatePriority.LOW -> android.graphics.Color.parseColor("#4CAF50") // Green
            UpdatePriority.NORMAL -> android.graphics.Color.parseColor("#2196F3") // Blue
            UpdatePriority.HIGH -> android.graphics.Color.parseColor("#FF9800") // Orange
            UpdatePriority.URGENT -> android.graphics.Color.parseColor("#F44336") // Red
            UpdatePriority.CRITICAL -> android.graphics.Color.parseColor("#9C27B0") // Purple
        }
    }
    
    fun formatTimestamp(timestamp: Long): String {
        val date = java.util.Date(timestamp)
        val formatter = java.text.SimpleDateFormat("dd MMM yyyy HH:mm:ss", java.util.Locale.getDefault())
        return formatter.format(date)
    }
    
    fun formatDuration(duration: Long): String {
        val seconds = duration / 1000
        val minutes = seconds / 60
        val hours = minutes / 60
        val days = hours / 24
        
        return when {
            days > 0 -> "${days}d ${hours % 24}h"
            hours > 0 -> "${hours}h ${minutes % 60}m"
            minutes > 0 -> "${minutes}m ${seconds % 60}s"
            else -> "${seconds}s"
        }
    }
    
    fun getSyncHealthColor(health: SyncHealth): Int {
        return when {
            health.healthScore >= 0.8 -> android.graphics.Color.parseColor("#4CAF50") // Green
            health.healthScore >= 0.6 -> android.graphics.Color.parseColor("#FF9800") // Orange
            else -> android.graphics.Color.parseColor("#F44336") // Red
        }
    }
    
    fun getSyncHealthText(health: SyncHealth): String {
        return when {
            health.healthScore >= 0.8 -> "Healthy"
            health.healthScore >= 0.6 -> "Warning"
            else -> "Critical"
        }
    }
}

