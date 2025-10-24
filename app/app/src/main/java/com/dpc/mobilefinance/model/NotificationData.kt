package com.dpc.mobilefinance.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class NotificationData(
    val id: String,
    val title: String,
    val message: String,
    val type: NotificationType,
    val priority: NotificationPriority,
    val category: NotificationCategory,
    val deviceId: String,
    val userId: String? = null,
    val emiPaymentId: String? = null,
    val actionRequired: Boolean = false,
    val actionUrl: String? = null,
    val actionButtonText: String? = null,
    val imageUrl: String? = null,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val ledEnabled: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val autoCancel: Boolean = true,
    val scheduledTime: Long? = null,
    val expiresAt: Long? = null,
    val metadata: Map<String, String>? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val sentAt: Long? = null,
    val deliveredAt: Long? = null,
    val readAt: Long? = null,
    val clickedAt: Long? = null
) : Parcelable

enum class NotificationType {
    EMI_REMINDER,           // EMI payment reminder
    EMI_OVERDUE,           // EMI payment overdue
    EMI_PAID,              // EMI payment confirmed
    DEVICE_LOCKED,         // Device locked due to overdue payment
    DEVICE_UNLOCKED,       // Device unlocked after payment
    GEOFENCE_ALERT,        // Geofence violation alert
    LOCATION_ALERT,        // Location-based alert
    EMERGENCY_ALERT,       // Emergency notification
    SYSTEM_UPDATE,         // System update notification
    CUSTOM_MESSAGE,        // Custom message from admin
    PROMOTIONAL,           // Promotional notification
    SECURITY_ALERT,        // Security-related alert
    MAINTENANCE,           // Maintenance notification
    FEATURE_UPDATE         // New feature announcement
}

enum class NotificationPriority {
    LOW,                   // Low priority notification
    NORMAL,                // Normal priority notification
    HIGH,                  // High priority notification
    URGENT,                // Urgent notification
    EMERGENCY              // Emergency notification
}

enum class NotificationCategory {
    PAYMENT,               // Payment-related notifications
    DEVICE,                // Device management notifications
    LOCATION,              // Location-based notifications
    SECURITY,              // Security notifications
    SYSTEM,                // System notifications
    PROMOTIONAL,           // Promotional notifications
    EMERGENCY,             // Emergency notifications
    CUSTOM                 // Custom notifications
}

@Parcelize
data class NotificationSettings(
    val deviceId: String,
    val emiRemindersEnabled: Boolean = true,
    val overdueAlertsEnabled: Boolean = true,
    val deviceAlertsEnabled: Boolean = true,
    val locationAlertsEnabled: Boolean = true,
    val promotionalEnabled: Boolean = false,
    val systemUpdatesEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val ledEnabled: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStart: String = "22:00",
    val quietHoursEnd: String = "08:00",
    val reminderFrequency: ReminderFrequency = ReminderFrequency.DAILY,
    val maxRemindersPerDay: Int = 3,
    val lastUpdated: Long = System.currentTimeMillis()
) : Parcelable

enum class ReminderFrequency {
    IMMEDIATE,             // Send immediately
    HOURLY,                // Send every hour
    DAILY,                 // Send daily
    WEEKLY,                // Send weekly
    CUSTOM                 // Custom frequency
}

@Parcelize
data class NotificationTemplate(
    val id: String,
    val name: String,
    val type: NotificationType,
    val titleTemplate: String,
    val messageTemplate: String,
    val priority: NotificationPriority,
    val category: NotificationCategory,
    val actionRequired: Boolean = false,
    val actionButtonText: String? = null,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val variables: List<String> = emptyList(),
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class NotificationHistory(
    val id: String,
    val notificationId: String,
    val deviceId: String,
    val status: NotificationStatus,
    val timestamp: Long = System.currentTimeMillis(),
    val errorMessage: String? = null,
    val retryCount: Int = 0
) : Parcelable

enum class NotificationStatus {
    PENDING,               // Notification pending to be sent
    SENT,                  // Notification sent successfully
    DELIVERED,             // Notification delivered to device
    READ,                  // Notification read by user
    CLICKED,               // Notification clicked by user
    FAILED,                // Notification failed to send
    EXPIRED,               // Notification expired
    CANCELLED              // Notification cancelled
}

@Parcelize
data class NotificationAction(
    val id: String,
    val notificationId: String,
    val actionType: NotificationActionType,
    val actionData: Map<String, String>? = null,
    val timestamp: Long = System.currentTimeMillis()
) : Parcelable

enum class NotificationActionType {
    VIEW_PAYMENT,          // View EMI payment details
    MAKE_PAYMENT,          // Make EMI payment
    UNLOCK_DEVICE,         // Unlock device
    VIEW_LOCATION,         // View device location
    ACKNOWLEDGE,           // Acknowledge notification
    DISMISS,               // Dismiss notification
    CUSTOM                 // Custom action
}

@Parcelize
data class NotificationCampaign(
    val id: String,
    val name: String,
    val description: String,
    val targetDevices: List<String>,
    val templateId: String,
    val scheduledTime: Long? = null,
    val isRecurring: Boolean = false,
    val recurringPattern: String? = null,
    val status: CampaignStatus = CampaignStatus.DRAFT,
    val createdBy: String,
    val createdAt: Long = System.currentTimeMillis(),
    val sentAt: Long? = null,
    val completedAt: Long? = null
) : Parcelable

enum class CampaignStatus {
    DRAFT,                 // Campaign in draft
    SCHEDULED,             // Campaign scheduled
    SENDING,               // Campaign being sent
    SENT,                  // Campaign sent
    COMPLETED,             // Campaign completed
    FAILED,                // Campaign failed
    CANCELLED              // Campaign cancelled
}

@Parcelize
data class NotificationAnalytics(
    val campaignId: String,
    val totalSent: Int = 0,
    val totalDelivered: Int = 0,
    val totalRead: Int = 0,
    val totalClicked: Int = 0,
    val totalFailed: Int = 0,
    val deliveryRate: Double = 0.0,
    val readRate: Double = 0.0,
    val clickRate: Double = 0.0,
    val averageDeliveryTime: Long = 0L,
    val deviceBreakdown: Map<String, Int> = emptyMap(),
    val timeBreakdown: Map<String, Int> = emptyMap()
) : Parcelable

