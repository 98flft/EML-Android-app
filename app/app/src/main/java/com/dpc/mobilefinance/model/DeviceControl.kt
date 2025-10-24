package com.dpc.mobilefinance.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class DeviceControlCommand(
    val id: String,
    val deviceId: String,
    val command: DeviceCommand,
    val reason: String,
    val message: String? = null,
    val executedBy: String,
    val executedAt: Long = System.currentTimeMillis(),
    val status: CommandStatus = CommandStatus.PENDING,
    val retryCount: Int = 0,
    val maxRetries: Int = 3,
    val priority: CommandPriority = CommandPriority.NORMAL
) : Parcelable

enum class DeviceCommand {
    LOCK,
    UNLOCK,
    WIPE_DATA,
    RESET_PASSWORD,
    DISABLE_CAMERA,
    ENABLE_CAMERA,
    RESTRICT_APPS,
    ALLOW_APPS,
    SET_WALLPAPER,
    CLEAR_CACHE
}

enum class CommandStatus {
    PENDING,
    EXECUTING,
    COMPLETED,
    FAILED,
    CANCELLED,
    RETRYING
}

enum class CommandPriority {
    LOW,
    NORMAL,
    HIGH,
    CRITICAL
}

@Parcelize
data class LockScreenMessage(
    val title: String,
    val message: String,
    val contactInfo: String? = null,
    val paymentAmount: Double? = null,
    val dueDate: Long? = null,
    val showPaymentButton: Boolean = false,
    val backgroundColor: String = "#FF000000",
    val textColor: String = "#FFFFFFFF",
    val buttonColor: String = "#FF4CAF50"
) : Parcelable

@Parcelize
data class DeviceControlResponse(
    val commandId: String,
    val deviceId: String,
    val success: Boolean,
    val message: String? = null,
    val errorCode: String? = null,
    val executedAt: Long = System.currentTimeMillis(),
    val responseData: Map<String, Any>? = null
) : Parcelable

@Parcelize
data class DeviceStatus(
    val deviceId: String,
    val isLocked: Boolean,
    val lockReason: String? = null,
    val lockMessage: String? = null,
    val lockedAt: Long? = null,
    val lockedBy: String? = null,
    val batteryLevel: Int? = null,
    val isOnline: Boolean = true,
    val lastSeen: Long = System.currentTimeMillis(),
    val location: LocationData? = null,
    val appRestrictions: List<String> = emptyList(),
    val cameraEnabled: Boolean = true,
    val wallpaperSet: Boolean = false
) : Parcelable

@Parcelize
data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val timestamp: Long,
    val address: String? = null
) : Parcelable

@Parcelize
data class DeviceControlEvent(
    val eventId: String,
    val deviceId: String,
    val eventType: EventType,
    val command: DeviceCommand? = null,
    val reason: String,
    val timestamp: Long = System.currentTimeMillis(),
    val data: Map<String, Any>? = null
) : Parcelable

enum class EventType {
    DEVICE_LOCKED,
    DEVICE_UNLOCKED,
    PAYMENT_OVERDUE,
    PAYMENT_MADE,
    COMMAND_EXECUTED,
    COMMAND_FAILED,
    DEVICE_OFFLINE,
    DEVICE_ONLINE,
    LOCATION_UPDATED,
    BATTERY_LOW
}

