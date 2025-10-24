package com.dpc.mobilefinance.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class DeviceSyncData(
    val deviceId: String,
    val imei: String,
    val serialNumber: String,
    val deviceModel: String,
    val osVersion: String,
    val appVersion: String,
    val status: DeviceStatus,
    val isLocked: Boolean,
    val lockReason: String? = null,
    val lastSeen: Long = System.currentTimeMillis(),
    val location: LocationData? = null,
    val batteryLevel: Int? = null,
    val networkType: String? = null,
    val isOnline: Boolean = true,
    val fcmToken: String? = null,
    val deviceInfo: Map<String, String> = emptyMap(),
    val syncTimestamp: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class EmiSyncData(
    val deviceId: String,
    val emiSchedule: EmiSchedule,
    val paymentStatus: PaymentStatus,
    val lastPaymentDate: Long? = null,
    val nextDueDate: Long? = null,
    val overdueAmount: Double = 0.0,
    val lateFee: Double = 0.0,
    val totalPaid: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val isOverdue: Boolean = false,
    val overdueDays: Int = 0,
    val syncTimestamp: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class DeviceActionSyncData(
    val deviceId: String,
    val actionType: DeviceAction,
    val actionData: Map<String, String> = emptyMap(),
    val timestamp: Long = System.currentTimeMillis(),
    val status: ActionStatus,
    val errorMessage: String? = null,
    val retryCount: Int = 0,
    val maxRetries: Int = 3,
    val syncTimestamp: Long = System.currentTimeMillis()
) : Parcelable

enum class ActionStatus {
    PENDING,               // Action pending to be sent
    SENT,                  // Action sent to backend
    CONFIRMED,             // Action confirmed by backend
    FAILED,                // Action failed
    RETRYING,              // Action retrying
    CANCELLED              // Action cancelled
}

@Parcelize
data class SyncRequest(
    val deviceId: String,
    val syncType: SyncType,
    val data: Map<String, Any> = emptyMap(),
    val timestamp: Long = System.currentTimeMillis(),
    val requestId: String = generateRequestId()
) : Parcelable

enum class SyncType {
    DEVICE_STATUS,         // Device status sync
    EMI_PAYMENT,           // EMI payment sync
    DEVICE_ACTION,         // Device action sync
    LOCATION_UPDATE,       // Location update sync
    NOTIFICATION_STATUS,   // Notification status sync
    FULL_SYNC,             // Full data sync
    INCREMENTAL_SYNC       // Incremental sync
}

@Parcelize
data class SyncResponse(
    val success: Boolean,
    val message: String,
    val data: SyncData? = null,
    val error: String? = null,
    val syncTimestamp: Long = System.currentTimeMillis(),
    val nextSyncTime: Long? = null
) : Parcelable

@Parcelize
data class SyncData(
    val deviceData: DeviceSyncData? = null,
    val emiData: EmiSyncData? = null,
    val pendingActions: List<DeviceActionSyncData> = emptyList(),
    val notifications: List<NotificationData> = emptyList(),
    val configUpdates: Map<String, Any> = emptyMap(),
    val syncVersion: String = "1.0"
) : Parcelable

@Parcelize
data class SyncConfig(
    val deviceId: String,
    val syncInterval: Long = 300000L, // 5 minutes default
    val locationSyncInterval: Long = 60000L, // 1 minute for location
    val emiSyncInterval: Long = 600000L, // 10 minutes for EMI
    val maxRetries: Int = 3,
    val retryDelay: Long = 30000L, // 30 seconds
    val enableOfflineSync: Boolean = true,
    val enableRealTimeSync: Boolean = true,
    val enableLocationSync: Boolean = true,
    val enableEmiSync: Boolean = true,
    val enableNotificationSync: Boolean = true,
    val lastSyncTime: Long = 0L,
    val nextSyncTime: Long = 0L,
    val syncVersion: String = "1.0"
) : Parcelable

@Parcelize
data class OfflineSyncData(
    val deviceId: String,
    val syncType: SyncType,
    val data: String, // JSON string of the data
    val timestamp: Long = System.currentTimeMillis(),
    val retryCount: Int = 0,
    val maxRetries: Int = 3,
    val priority: SyncPriority = SyncPriority.NORMAL
) : Parcelable

enum class SyncPriority {
    LOW,                   // Low priority sync
    NORMAL,                // Normal priority sync
    HIGH,                  // High priority sync
    URGENT,                // Urgent sync
    CRITICAL               // Critical sync
}

@Parcelize
data class SyncConflict(
    val deviceId: String,
    val conflictType: ConflictType,
    val localData: String,
    val remoteData: String,
    val timestamp: Long = System.currentTimeMillis(),
    val resolution: ConflictResolution? = null
) : Parcelable

enum class ConflictType {
    DEVICE_STATUS,         // Device status conflict
    EMI_PAYMENT,           // EMI payment conflict
    LOCATION_DATA,         // Location data conflict
    DEVICE_ACTION,         // Device action conflict
    NOTIFICATION_STATUS    // Notification status conflict
}

enum class ConflictResolution {
    USE_LOCAL,             // Use local data
    USE_REMOTE,            // Use remote data
    MERGE,                 // Merge data
    MANUAL                 // Manual resolution required
}

@Parcelize
data class SyncStatistics(
    val deviceId: String,
    val totalSyncs: Int = 0,
    val successfulSyncs: Int = 0,
    val failedSyncs: Int = 0,
    val lastSyncTime: Long = 0L,
    val averageSyncTime: Long = 0L,
    val totalDataTransferred: Long = 0L,
    val syncTypes: Map<SyncType, Int> = emptyMap(),
    val errorTypes: Map<String, Int> = emptyMap(),
    val networkTypes: Map<String, Int> = emptyMap(),
    val batteryUsage: Double = 0.0,
    val dataUsage: Long = 0L
) : Parcelable

@Parcelize
data class SyncHealth(
    val deviceId: String,
    val isHealthy: Boolean,
    val lastSuccessfulSync: Long,
    val consecutiveFailures: Int,
    val healthScore: Double, // 0.0 to 1.0
    val issues: List<String> = emptyList(),
    val recommendations: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class RealTimeUpdate(
    val deviceId: String,
    val updateType: UpdateType,
    val data: Map<String, Any>,
    val timestamp: Long = System.currentTimeMillis(),
    val priority: UpdatePriority = UpdatePriority.NORMAL
) : Parcelable

enum class UpdateType {
    DEVICE_LOCKED,         // Device locked
    DEVICE_UNLOCKED,       // Device unlocked
    DEVICE_WIPED,          // Device wiped
    EMI_PAID,              // EMI payment made
    EMI_OVERDUE,           // EMI payment overdue
    LOCATION_CHANGED,      // Location changed
    GEOFENCE_VIOLATION,    // Geofence violation
    NOTIFICATION_SENT,     // Notification sent
    NOTIFICATION_READ,     // Notification read
    DEVICE_STATUS_CHANGED, // Device status changed
    CONFIG_UPDATED         // Configuration updated
}

enum class UpdatePriority {
    LOW,                   // Low priority update
    NORMAL,                // Normal priority update
    HIGH,                  // High priority update
    URGENT,                // Urgent update
    CRITICAL               // Critical update
}

@Parcelize
data class SyncEvent(
    val deviceId: String,
    val eventType: SyncEventType,
    val description: String,
    val data: Map<String, Any> = emptyMap(),
    val timestamp: Long = System.currentTimeMillis(),
    val severity: EventSeverity = EventSeverity.INFO
) : Parcelable

enum class SyncEventType {
    SYNC_STARTED,          // Sync started
    SYNC_COMPLETED,        // Sync completed
    SYNC_FAILED,           // Sync failed
    CONFLICT_DETECTED,     // Conflict detected
    CONFLICT_RESOLVED,     // Conflict resolved
    OFFLINE_DATA_QUEUED,   // Offline data queued
    OFFLINE_DATA_SYNCED,   // Offline data synced
    REAL_TIME_UPDATE,      // Real-time update
    CONFIG_CHANGED,        // Configuration changed
    NETWORK_CHANGED,       // Network changed
    BATTERY_LOW,           // Battery low
    STORAGE_LOW            // Storage low
}

enum class EventSeverity {
    INFO,                  // Informational
    WARNING,               // Warning
    ERROR,                 // Error
    CRITICAL               // Critical
}

private fun generateRequestId(): String {
    return "sync_${System.currentTimeMillis()}_${(1000..9999).random()}"
}

