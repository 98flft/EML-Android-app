package com.dpc.mobilefinance.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dpc.mobilefinance.R
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.ui.MainActivity
import com.dpc.mobilefinance.ui.EmiPaymentActivity
import com.dpc.mobilefinance.ui.LockScreenActivity
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.*
import org.json.JSONObject

class DPCFirebaseMessagingService : FirebaseMessagingService() {
    
    companion object {
        private const val TAG = "DPCFirebaseMessaging"
        private const val CHANNEL_ID_HIGH_PRIORITY = "high_priority_notifications"
        private const val CHANNEL_ID_NORMAL_PRIORITY = "normal_priority_notifications"
        private const val CHANNEL_ID_EMI_REMINDERS = "emi_reminders"
        private const val CHANNEL_ID_DEVICE_ALERTS = "device_alerts"
        private const val CHANNEL_ID_LOCATION_ALERTS = "location_alerts"
        private const val CHANNEL_ID_EMERGENCY = "emergency_notifications"
        
        private const val NOTIFICATION_ID_EMI_REMINDER = 1001
        private const val NOTIFICATION_ID_EMI_OVERDUE = 1002
        private const val NOTIFICATION_ID_DEVICE_LOCKED = 1003
        private const val NOTIFICATION_ID_GEOFENCE_ALERT = 1004
        private const val NOTIFICATION_ID_EMERGENCY = 1005
        private const val NOTIFICATION_ID_CUSTOM = 1006
    }
    
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }
    
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        
        Log.d(TAG, "From: ${remoteMessage.from}")
        Log.d(TAG, "Message data payload: ${remoteMessage.data}")
        Log.d(TAG, "Message notification payload: ${remoteMessage.notification}")
        
        // Handle data payload
        if (remoteMessage.data.isNotEmpty()) {
            handleDataMessage(remoteMessage.data)
        }
        
        // Handle notification payload
        remoteMessage.notification?.let { notification ->
            handleNotificationMessage(notification, remoteMessage.data)
        }
    }
    
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed token: $token")
        
        // Send token to backend
        serviceScope.launch {
            sendTokenToServer(token)
        }
    }
    
    private fun handleDataMessage(data: Map<String, String>) {
        try {
            val notificationType = data["type"] ?: return
            val notificationData = parseNotificationData(data)
            
            when (NotificationType.valueOf(notificationType)) {
                NotificationType.EMI_REMINDER -> {
                    showEmiReminderNotification(notificationData)
                }
                NotificationType.EMI_OVERDUE -> {
                    showEmiOverdueNotification(notificationData)
                }
                NotificationType.DEVICE_LOCKED -> {
                    showDeviceLockedNotification(notificationData)
                }
                NotificationType.DEVICE_UNLOCKED -> {
                    showDeviceUnlockedNotification(notificationData)
                }
                NotificationType.GEOFENCE_ALERT -> {
                    showGeofenceAlertNotification(notificationData)
                }
                NotificationType.LOCATION_ALERT -> {
                    showLocationAlertNotification(notificationData)
                }
                NotificationType.EMERGENCY_ALERT -> {
                    showEmergencyNotification(notificationData)
                }
                NotificationType.CUSTOM_MESSAGE -> {
                    showCustomNotification(notificationData)
                }
                else -> {
                    showGenericNotification(notificationData)
                }
            }
            
            // Track notification delivery
            serviceScope.launch {
                trackNotificationDelivery(notificationData)
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error handling data message: ${e.message}")
        }
    }
    
    private fun handleNotificationMessage(
        notification: RemoteMessage.Notification,
        data: Map<String, String>
    ) {
        val notificationData = NotificationData(
            id = data["id"] ?: System.currentTimeMillis().toString(),
            title = notification.title ?: "Notification",
            message = notification.body ?: "",
            type = NotificationType.valueOf(data["type"] ?: "CUSTOM_MESSAGE"),
            priority = NotificationPriority.valueOf(data["priority"] ?: "NORMAL"),
            category = NotificationCategory.valueOf(data["category"] ?: "CUSTOM"),
            deviceId = data["deviceId"] ?: "",
            emiPaymentId = data["emiPaymentId"],
            actionRequired = data["actionRequired"]?.toBoolean() ?: false,
            actionUrl = data["actionUrl"],
            actionButtonText = data["actionButtonText"],
            showOnLockScreen = data["showOnLockScreen"]?.toBoolean() ?: true
        )
        
        showGenericNotification(notificationData)
    }
    
    private fun parseNotificationData(data: Map<String, String>): NotificationData {
        return NotificationData(
            id = data["id"] ?: System.currentTimeMillis().toString(),
            title = data["title"] ?: "Notification",
            message = data["message"] ?: "",
            type = NotificationType.valueOf(data["type"] ?: "CUSTOM_MESSAGE"),
            priority = NotificationPriority.valueOf(data["priority"] ?: "NORMAL"),
            category = NotificationCategory.valueOf(data["category"] ?: "CUSTOM"),
            deviceId = data["deviceId"] ?: "",
            userId = data["userId"],
            emiPaymentId = data["emiPaymentId"],
            actionRequired = data["actionRequired"]?.toBoolean() ?: false,
            actionUrl = data["actionUrl"],
            actionButtonText = data["actionButtonText"],
            imageUrl = data["imageUrl"],
            soundEnabled = data["soundEnabled"]?.toBoolean() ?: true,
            vibrationEnabled = data["vibrationEnabled"]?.toBoolean() ?: true,
            ledEnabled = data["ledEnabled"]?.toBoolean() ?: true,
            showOnLockScreen = data["showOnLockScreen"]?.toBoolean() ?: true,
            autoCancel = data["autoCancel"]?.toBoolean() ?: true,
            scheduledTime = data["scheduledTime"]?.toLongOrNull(),
            expiresAt = data["expiresAt"]?.toLongOrNull(),
            metadata = data.filterKeys { it.startsWith("meta_") }
        )
    }
    
    private fun showEmiReminderNotification(notificationData: NotificationData) {
        val intent = Intent(this, EmiPaymentActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("emiPaymentId", notificationData.emiPaymentId)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(this, CHANNEL_ID_EMI_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(notificationData.title)
            .setContentText(notificationData.message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setVibrate(longArrayOf(0, 300, 200, 300))
            .setLights(0xFF00FF00.toInt(), 1000, 1000)
            .addAction(
                R.drawable.ic_payment,
                "View Payment",
                pendingIntent
            )
            .build()
        
        NotificationManagerCompat.from(this).notify(
            NOTIFICATION_ID_EMI_REMINDER,
            notification
        )
    }
    
    private fun showEmiOverdueNotification(notificationData: NotificationData) {
        val intent = Intent(this, EmiPaymentActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("emiPaymentId", notificationData.emiPaymentId)
            putExtra("overdue", true)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(this, CHANNEL_ID_HIGH_PRIORITY)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle(notificationData.title)
            .setContentText(notificationData.message)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
            .setVibrate(longArrayOf(0, 500, 200, 500, 200, 500))
            .setLights(0xFFFF0000.toInt(), 1000, 1000)
            .setOngoing(true)
            .addAction(
                R.drawable.ic_payment,
                "Pay Now",
                pendingIntent
            )
            .build()
        
        NotificationManagerCompat.from(this).notify(
            NOTIFICATION_ID_EMI_OVERDUE,
            notification
        )
    }
    
    private fun showDeviceLockedNotification(notificationData: NotificationData) {
        val intent = Intent(this, LockScreenActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("lockReason", "EMI Overdue")
            putExtra("message", notificationData.message)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(this, CHANNEL_ID_DEVICE_ALERTS)
            .setSmallIcon(R.drawable.ic_lock)
            .setContentTitle(notificationData.title)
            .setContentText(notificationData.message)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setAutoCancel(false)
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
            .setVibrate(longArrayOf(0, 1000, 500, 1000))
            .setLights(0xFFFF0000.toInt(), 1000, 1000)
            .setOngoing(true)
            .setFullScreenIntent(pendingIntent, true)
            .build()
        
        NotificationManagerCompat.from(this).notify(
            NOTIFICATION_ID_DEVICE_LOCKED,
            notification
        )
    }
    
    private fun showDeviceUnlockedNotification(notificationData: NotificationData) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(this, CHANNEL_ID_DEVICE_ALERTS)
            .setSmallIcon(R.drawable.ic_unlock)
            .setContentTitle(notificationData.title)
            .setContentText(notificationData.message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setVibrate(longArrayOf(0, 300, 200, 300))
            .setLights(0xFF00FF00.toInt(), 1000, 1000)
            .build()
        
        NotificationManagerCompat.from(this).notify(
            NOTIFICATION_ID_DEVICE_LOCKED + 1,
            notification
        )
    }
    
    private fun showGeofenceAlertNotification(notificationData: NotificationData) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("showLocation", true)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(this, CHANNEL_ID_LOCATION_ALERTS)
            .setSmallIcon(R.drawable.ic_location)
            .setContentTitle(notificationData.title)
            .setContentText(notificationData.message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setVibrate(longArrayOf(0, 300, 200, 300))
            .setLights(0xFFFFA500.toInt(), 1000, 1000)
            .addAction(
                R.drawable.ic_location,
                "View Location",
                pendingIntent
            )
            .build()
        
        NotificationManagerCompat.from(this).notify(
            NOTIFICATION_ID_GEOFENCE_ALERT,
            notification
        )
    }
    
    private fun showLocationAlertNotification(notificationData: NotificationData) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("showLocation", true)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(this, CHANNEL_ID_LOCATION_ALERTS)
            .setSmallIcon(R.drawable.ic_location)
            .setContentTitle(notificationData.title)
            .setContentText(notificationData.message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        
        NotificationManagerCompat.from(this).notify(
            System.currentTimeMillis().toInt(),
            notification
        )
    }
    
    private fun showEmergencyNotification(notificationData: NotificationData) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("emergency", true)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(this, CHANNEL_ID_EMERGENCY)
            .setSmallIcon(R.drawable.ic_emergency)
            .setContentTitle(notificationData.title)
            .setContentText(notificationData.message)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setAutoCancel(false)
            .setShowWhen(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
            .setVibrate(longArrayOf(0, 1000, 500, 1000, 500, 1000))
            .setLights(0xFFFF0000.toInt(), 1000, 1000)
            .setOngoing(true)
            .setFullScreenIntent(pendingIntent, true)
            .build()
        
        NotificationManagerCompat.from(this).notify(
            NOTIFICATION_ID_EMERGENCY,
            notification
        )
    }
    
    private fun showCustomNotification(notificationData: NotificationData) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("customNotification", true)
            putExtra("notificationId", notificationData.id)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val channelId = when (notificationData.priority) {
            NotificationPriority.EMERGENCY, NotificationPriority.URGENT -> CHANNEL_ID_HIGH_PRIORITY
            NotificationPriority.HIGH -> CHANNEL_ID_NORMAL_PRIORITY
            else -> CHANNEL_ID_NORMAL_PRIORITY
        }
        
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(notificationData.title)
            .setContentText(notificationData.message)
            .setPriority(getNotificationPriority(notificationData.priority))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(pendingIntent)
            .setAutoCancel(notificationData.autoCancel)
            .setShowWhen(true)
            .setVisibility(if (notificationData.showOnLockScreen) NotificationCompat.VISIBILITY_PUBLIC else NotificationCompat.VISIBILITY_PRIVATE)
            .apply {
                if (notificationData.soundEnabled) {
                    setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
                }
                if (notificationData.vibrationEnabled) {
                    setVibrate(longArrayOf(0, 300, 200, 300))
                }
                if (notificationData.ledEnabled) {
                    setLights(0xFF00FF00.toInt(), 1000, 1000)
                }
            }
            .build()
        
        NotificationManagerCompat.from(this).notify(
            NOTIFICATION_ID_CUSTOM,
            notification
        )
    }
    
    private fun showGenericNotification(notificationData: NotificationData) {
        showCustomNotification(notificationData)
    }
    
    private fun getNotificationPriority(priority: NotificationPriority): Int {
        return when (priority) {
            NotificationPriority.EMERGENCY -> NotificationCompat.PRIORITY_MAX
            NotificationPriority.URGENT -> NotificationCompat.PRIORITY_HIGH
            NotificationPriority.HIGH -> NotificationCompat.PRIORITY_HIGH
            NotificationPriority.NORMAL -> NotificationCompat.PRIORITY_DEFAULT
            NotificationPriority.LOW -> NotificationCompat.PRIORITY_LOW
        }
    }
    
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            
            // High Priority Channel
            val highPriorityChannel = NotificationChannel(
                CHANNEL_ID_HIGH_PRIORITY,
                "High Priority Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Urgent notifications requiring immediate attention"
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }
            
            // Normal Priority Channel
            val normalPriorityChannel = NotificationChannel(
                CHANNEL_ID_NORMAL_PRIORITY,
                "Normal Priority Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Regular notifications"
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }
            
            // EMI Reminders Channel
            val emiRemindersChannel = NotificationChannel(
                CHANNEL_ID_EMI_REMINDERS,
                "EMI Payment Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "EMI payment reminders and notifications"
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }
            
            // Device Alerts Channel
            val deviceAlertsChannel = NotificationChannel(
                CHANNEL_ID_DEVICE_ALERTS,
                "Device Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Device lock/unlock and security alerts"
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }
            
            // Location Alerts Channel
            val locationAlertsChannel = NotificationChannel(
                CHANNEL_ID_LOCATION_ALERTS,
                "Location Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Location and geofence alerts"
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
            }
            
            // Emergency Channel
            val emergencyChannel = NotificationChannel(
                CHANNEL_ID_EMERGENCY,
                "Emergency Notifications",
                NotificationManager.IMPORTANCE_MAX
            ).apply {
                description = "Emergency and critical notifications"
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
                setBypassDnd(true)
            }
            
            notificationManager.createNotificationChannels(
                listOf(
                    highPriorityChannel,
                    normalPriorityChannel,
                    emiRemindersChannel,
                    deviceAlertsChannel,
                    locationAlertsChannel,
                    emergencyChannel
                )
            )
        }
    }
    
    private suspend fun sendTokenToServer(token: String) {
        try {
            // TODO: Implement API call to send FCM token to backend
            Log.d(TAG, "Sending FCM token to server: $token")
            
            // Example API call:
            // val apiService = ApiClient.apiService
            // val deviceId = getDeviceId()
            // val tokenRequest = FCMTokenRequest(deviceId = deviceId, token = token)
            // apiService.updateFCMToken("Bearer $authToken", tokenRequest)
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send FCM token to server: ${e.message}")
        }
    }
    
    private suspend fun trackNotificationDelivery(notificationData: NotificationData) {
        try {
            // TODO: Implement API call to track notification delivery
            Log.d(TAG, "Tracking notification delivery: ${notificationData.id}")
            
            // Example API call:
            // val apiService = ApiClient.apiService
            // val deliveryData = NotificationDeliveryData(
            //     notificationId = notificationData.id,
            //     deviceId = notificationData.deviceId,
            //     status = NotificationStatus.DELIVERED,
            //     timestamp = System.currentTimeMillis()
            // )
            // apiService.trackNotificationDelivery("Bearer $authToken", deliveryData)
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to track notification delivery: ${e.message}")
        }
    }
    
    private fun getDeviceId(): String {
        return android.provider.Settings.Secure.getString(
            contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )
    }
    
    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}

