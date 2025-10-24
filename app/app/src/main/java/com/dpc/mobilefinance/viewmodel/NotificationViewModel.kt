package com.dpc.mobilefinance.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.repository.NotificationRepository
import kotlinx.coroutines.launch

class NotificationViewModel(application: Application) : AndroidViewModel(application) {
    
    private val notificationRepository = NotificationRepository(application)
    
    private val _notificationHistory = MutableLiveData<List<NotificationData>>()
    val notificationHistory: LiveData<List<NotificationData>> = _notificationHistory
    
    private val _notificationSettings = MutableLiveData<NotificationSettings>()
    val notificationSettings: LiveData<NotificationSettings> = _notificationSettings
    
    private val _notificationTemplates = MutableLiveData<List<NotificationTemplate>>()
    val notificationTemplates: LiveData<List<NotificationTemplate>> = _notificationTemplates
    
    private val _notificationStatistics = MutableLiveData<NotificationStatistics>()
    val notificationStatistics: LiveData<NotificationStatistics> = _notificationStatistics
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage
    
    private val _fcmToken = MutableLiveData<String>()
    val fcmToken: LiveData<String> = _fcmToken
    
    init {
        loadNotificationSettings()
        loadNotificationHistory()
        getFCMToken()
    }
    
    fun getFCMToken() {
        viewModelScope.launch {
            try {
                val result = notificationRepository.getFCMToken()
                if (result.isSuccess) {
                    _fcmToken.value = result.getOrNull()
                    // Update token on server
                    updateFCMToken()
                } else {
                    _errorMessage.value = "Failed to get FCM token: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error getting FCM token: ${e.message}"
            }
        }
    }
    
    fun updateFCMToken() {
        viewModelScope.launch {
            try {
                val result = notificationRepository.updateFCMToken()
                if (result.isSuccess) {
                    // Token updated successfully
                } else {
                    _errorMessage.value = "Failed to update FCM token: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error updating FCM token: ${e.message}"
            }
        }
    }
    
    fun loadNotificationSettings() {
        viewModelScope.launch {
            try {
                val result = notificationRepository.getNotificationSettings()
                if (result.isSuccess) {
                    _notificationSettings.value = result.getOrNull()
                } else {
                    // Use default settings if API call fails
                    _notificationSettings.value = getDefaultNotificationSettings()
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading notification settings: ${e.message}"
                _notificationSettings.value = getDefaultNotificationSettings()
            }
        }
    }
    
    fun updateNotificationSettings(settings: NotificationSettings) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = notificationRepository.updateNotificationSettings(settings)
                if (result.isSuccess) {
                    _notificationSettings.value = result.getOrNull()
                    _errorMessage.value = "Notification settings updated successfully"
                } else {
                    _errorMessage.value = "Failed to update notification settings: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error updating notification settings: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadNotificationHistory(
        limit: Int = 50,
        offset: Int = 0,
        type: NotificationType? = null,
        unreadOnly: Boolean = false
    ) {
        viewModelScope.launch {
            try {
                val result = notificationRepository.getNotificationHistory(limit, offset, type, unreadOnly)
                if (result.isSuccess) {
                    _notificationHistory.value = result.getOrNull() ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to load notification history: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading notification history: ${e.message}"
            }
        }
    }
    
    fun markNotificationAsRead(notificationId: String) {
        viewModelScope.launch {
            try {
                val result = notificationRepository.markNotificationAsRead(notificationId)
                if (result.isSuccess) {
                    // Reload notification history
                    loadNotificationHistory()
                } else {
                    _errorMessage.value = "Failed to mark notification as read: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error marking notification as read: ${e.message}"
            }
        }
    }
    
    fun markAllNotificationsAsRead() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = notificationRepository.markAllNotificationsAsRead()
                if (result.isSuccess) {
                    _errorMessage.value = "All notifications marked as read"
                    // Reload notification history
                    loadNotificationHistory()
                } else {
                    _errorMessage.value = "Failed to mark all notifications as read: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error marking all notifications as read: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun trackNotificationAction(
        notificationId: String,
        actionType: NotificationActionType,
        actionData: Map<String, String>? = null
    ) {
        viewModelScope.launch {
            try {
                notificationRepository.trackNotificationAction(notificationId, actionType, actionData)
            } catch (e: Exception) {
                // Log error but don't show to user
                android.util.Log.e("NotificationViewModel", "Error tracking notification action: ${e.message}")
            }
        }
    }
    
    fun loadNotificationTemplates(type: NotificationType? = null, active: Boolean = true) {
        viewModelScope.launch {
            try {
                val result = notificationRepository.getNotificationTemplates(type, active)
                if (result.isSuccess) {
                    _notificationTemplates.value = result.getOrNull() ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to load notification templates: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading notification templates: ${e.message}"
            }
        }
    }
    
    fun sendEmiReminder(emiPaymentId: String, dueDate: Long, amount: Double) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = notificationRepository.sendEmiReminder(emiPaymentId, dueDate, amount)
                if (result.isSuccess) {
                    _errorMessage.value = "EMI reminder sent successfully"
                } else {
                    _errorMessage.value = "Failed to send EMI reminder: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error sending EMI reminder: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun sendEmiOverdueAlert(emiPaymentId: String, overdueDays: Int, amount: Double, lateFee: Double = 0.0) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = notificationRepository.sendEmiOverdueAlert(emiPaymentId, overdueDays, amount, lateFee)
                if (result.isSuccess) {
                    _errorMessage.value = "EMI overdue alert sent successfully"
                } else {
                    _errorMessage.value = "Failed to send EMI overdue alert: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error sending EMI overdue alert: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun sendDeviceLockNotification(lockReason: String, message: String, unlockInstructions: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = notificationRepository.sendDeviceLockNotification(lockReason, message, unlockInstructions)
                if (result.isSuccess) {
                    _errorMessage.value = "Device lock notification sent successfully"
                } else {
                    _errorMessage.value = "Failed to send device lock notification: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error sending device lock notification: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun sendDeviceUnlockNotification(unlockReason: String, message: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = notificationRepository.sendDeviceUnlockNotification(unlockReason, message)
                if (result.isSuccess) {
                    _errorMessage.value = "Device unlock notification sent successfully"
                } else {
                    _errorMessage.value = "Failed to send device unlock notification: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error sending device unlock notification: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun sendGeofenceAlert(
        geofenceId: String,
        eventType: GeofenceEventType,
        location: LocationData,
        alertMessage: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = notificationRepository.sendGeofenceAlert(geofenceId, eventType, location, alertMessage)
                if (result.isSuccess) {
                    _errorMessage.value = "Geofence alert sent successfully"
                } else {
                    _errorMessage.value = "Failed to send geofence alert: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error sending geofence alert: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun sendEmergencyNotification(
        emergencyType: String,
        message: String,
        contactInfo: String,
        location: LocationData? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = notificationRepository.sendEmergencyNotification(emergencyType, message, contactInfo, location)
                if (result.isSuccess) {
                    _errorMessage.value = "Emergency notification sent successfully"
                } else {
                    _errorMessage.value = "Failed to send emergency notification: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error sending emergency notification: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadNotificationStatistics(startDate: Long, endDate: Long) {
        viewModelScope.launch {
            try {
                val result = notificationRepository.getNotificationStatistics(startDate, endDate)
                if (result.isSuccess) {
                    _notificationStatistics.value = result.getOrNull()
                } else {
                    _errorMessage.value = "Failed to load notification statistics: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading notification statistics: ${e.message}"
            }
        }
    }
    
    fun refreshData() {
        loadNotificationSettings()
        loadNotificationHistory()
        getFCMToken()
    }
    
    fun clearError() {
        _errorMessage.value = null
    }
    
    private fun getDefaultNotificationSettings(): NotificationSettings {
        return NotificationSettings(
            deviceId = getDeviceId(),
            emiRemindersEnabled = true,
            overdueAlertsEnabled = true,
            deviceAlertsEnabled = true,
            locationAlertsEnabled = true,
            promotionalEnabled = false,
            systemUpdatesEnabled = true,
            soundEnabled = true,
            vibrationEnabled = true,
            ledEnabled = true,
            showOnLockScreen = true,
            quietHoursEnabled = false,
            quietHoursStart = "22:00",
            quietHoursEnd = "08:00",
            reminderFrequency = ReminderFrequency.DAILY,
            maxRemindersPerDay = 3
        )
    }
    
    private fun getDeviceId(): String {
        return android.provider.Settings.Secure.getString(
            getApplication<Application>().contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )
    }
    
    fun formatNotificationType(type: NotificationType): String {
        return notificationRepository.formatNotificationType(type)
    }
    
    fun formatNotificationPriority(priority: NotificationPriority): String {
        return notificationRepository.formatNotificationPriority(priority)
    }
    
    fun getPriorityColor(priority: NotificationPriority): Int {
        return notificationRepository.getPriorityColor(priority)
    }
    
    fun formatTimestamp(timestamp: Long): String {
        val date = java.util.Date(timestamp)
        val formatter = java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault())
        return formatter.format(date)
    }
    
    fun getUnreadNotificationCount(): Int {
        val notifications = _notificationHistory.value ?: emptyList()
        return notifications.count { it.readAt == null }
    }
    
    fun getNotificationsByType(type: NotificationType): List<NotificationData> {
        val notifications = _notificationHistory.value ?: emptyList()
        return notifications.filter { it.type == type }
    }
    
    fun getNotificationsByPriority(priority: NotificationPriority): List<NotificationData> {
        val notifications = _notificationHistory.value ?: emptyList()
        return notifications.filter { it.priority == priority }
    }
    
    fun isNotificationEnabled(type: NotificationType): Boolean {
        val settings = _notificationSettings.value ?: return true
        
        return when (type) {
            NotificationType.EMI_REMINDER -> settings.emiRemindersEnabled
            NotificationType.EMI_OVERDUE -> settings.overdueAlertsEnabled
            NotificationType.DEVICE_LOCKED, NotificationType.DEVICE_UNLOCKED -> settings.deviceAlertsEnabled
            NotificationType.GEOFENCE_ALERT, NotificationType.LOCATION_ALERT -> settings.locationAlertsEnabled
            NotificationType.PROMOTIONAL -> settings.promotionalEnabled
            NotificationType.SYSTEM_UPDATE, NotificationType.FEATURE_UPDATE -> settings.systemUpdatesEnabled
            else -> true
        }
    }
}

