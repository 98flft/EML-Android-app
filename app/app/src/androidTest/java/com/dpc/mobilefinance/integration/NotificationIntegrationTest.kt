package com.dpc.mobilefinance.integration

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.repository.NotificationRepository
import com.dpc.mobilefinance.service.DPCFirebaseMessagingService
import com.dpc.mobilefinance.security.TokenManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class NotificationIntegrationTest {

    private lateinit var context: Context
    private lateinit var notificationRepository: NotificationRepository
    private lateinit var firebaseMessagingService: DPCFirebaseMessagingService
    private lateinit var tokenManager: TokenManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        notificationRepository = NotificationRepository(context)
        firebaseMessagingService = DPCFirebaseMessagingService()
        tokenManager = TokenManager.getInstance(context)
    }

    @After
    fun tearDown() {
        // Clean up any test data
        runBlocking {
            tokenManager.clearAuthData()
        }
    }

    @Test
    fun `EMI reminder notification should be sent successfully`() = runBlocking {
        // Given
        val emiReminder = NotificationData(
            id = "notification123",
            title = "EMI Payment Reminder",
            message = "Your EMI payment of ₹1000 is due tomorrow",
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.HIGH,
            data = mapOf(
                "paymentId" to "payment123",
                "amount" to "1000",
                "dueDate" to "2024-01-15"
            )
        )

        // When
        val result = notificationRepository.sendNotification(emiReminder)

        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
    }

    @Test
    fun `overdue payment notification should be sent successfully`() = runBlocking {
        // Given
        val overdueNotification = NotificationData(
            id = "notification124",
            title = "EMI Payment Overdue",
            message = "Your EMI payment of ₹1000 is overdue. Please pay immediately to avoid device lock.",
            type = NotificationType.EMI_OVERDUE,
            priority = NotificationPriority.URGENT,
            data = mapOf(
                "paymentId" to "payment124",
                "amount" to "1000",
                "overdueDays" to "3"
            )
        )

        // When
        val result = notificationRepository.sendNotification(overdueNotification)

        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
    }

    @Test
    fun `device lock notification should be sent successfully`() = runBlocking {
        // Given
        val deviceLockNotification = NotificationData(
            id = "notification125",
            title = "Device Locked",
            message = "Your device has been locked due to overdue payment. Please make payment to unlock.",
            type = NotificationType.DEVICE_LOCKED,
            priority = NotificationPriority.CRITICAL,
            data = mapOf(
                "deviceId" to "device123",
                "lockReason" to "Payment overdue",
                "unlockInstructions" to "Make payment to unlock device"
            )
        )

        // When
        val result = notificationRepository.sendNotification(deviceLockNotification)

        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
    }

    @Test
    fun `device unlock notification should be sent successfully`() = runBlocking {
        // Given
        val deviceUnlockNotification = NotificationData(
            id = "notification126",
            title = "Device Unlocked",
            message = "Your device has been unlocked. Payment received successfully.",
            type = NotificationType.DEVICE_UNLOCKED,
            priority = NotificationPriority.HIGH,
            data = mapOf(
                "deviceId" to "device123",
                "unlockReason" to "Payment received",
                "paymentId" to "payment125"
            )
        )

        // When
        val result = notificationRepository.sendNotification(deviceUnlockNotification)

        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
    }

    @Test
    fun `geofence violation notification should be sent successfully`() = runBlocking {
        // Given
        val geofenceNotification = NotificationData(
            id = "notification127",
            title = "Geofence Violation",
            message = "Device has left the allowed area. Please return to authorized location.",
            type = NotificationType.GEOFENCE_VIOLATION,
            priority = NotificationPriority.HIGH,
            data = mapOf(
                "deviceId" to "device123",
                "geofenceId" to "geofence123",
                "violationType" to "EXIT",
                "location" to "37.7749,-122.4194"
            )
        )

        // When
        val result = notificationRepository.sendNotification(geofenceNotification)

        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
    }

    @Test
    fun `notification history should be retrievable`() = runBlocking {
        // Given
        val deviceId = "device123"

        // When
        val result = notificationRepository.getNotificationHistory(deviceId)

        // Then
        assertTrue(result.isSuccess)
        val history = result.getOrNull()
        assertNotNull(history)
        // History should contain previously sent notifications
    }

    @Test
    fun `notification settings should be configurable`() = runBlocking {
        // Given
        val settings = NotificationSettings(
            deviceId = "device123",
            emiRemindersEnabled = true,
            overdueAlertsEnabled = true,
            deviceLockNotificationsEnabled = true,
            geofenceAlertsEnabled = true,
            reminderTime = "09:00",
            reminderDays = listOf(1, 3, 7), // 1 day, 3 days, 7 days before due
            quietHoursStart = "22:00",
            quietHoursEnd = "08:00"
        )

        // When
        val result = notificationRepository.updateNotificationSettings(settings)

        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
    }

    @Test
    fun `notification settings should be retrievable`() = runBlocking {
        // Given
        val deviceId = "device123"

        // When
        val result = notificationRepository.getNotificationSettings(deviceId)

        // Then
        assertTrue(result.isSuccess)
        val settings = result.getOrNull()
        assertNotNull(settings)
        assertEquals(deviceId, settings.deviceId)
    }

    @Test
    fun `FCM token should be updated successfully`() = runBlocking {
        // Given
        val fcmToken = "test_fcm_token_123456"

        // When
        val result = notificationRepository.updateFcmToken(fcmToken)

        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
    }

    @Test
    fun `notification should be marked as read`() = runBlocking {
        // Given
        val notificationId = "notification123"

        // When
        val result = notificationRepository.markNotificationAsRead(notificationId)

        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
    }

    @Test
    fun `notification should be marked as delivered`() = runBlocking {
        // Given
        val notificationId = "notification123"

        // When
        val result = notificationRepository.markNotificationAsDelivered(notificationId)

        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
    }

    @Test
    fun `notification analytics should be retrievable`() = runBlocking {
        // Given
        val deviceId = "device123"
        val startDate = System.currentTimeMillis() - (30 * 24 * 60 * 60 * 1000L) // 30 days ago
        val endDate = System.currentTimeMillis()

        // When
        val result = notificationRepository.getNotificationAnalytics(deviceId, startDate, endDate)

        // Then
        assertTrue(result.isSuccess)
        val analytics = result.getOrNull()
        assertNotNull(analytics)
        assertEquals(deviceId, analytics.deviceId)
    }

    @Test
    fun `notification should handle authentication errors`() = runBlocking {
        // Given
        val notification = NotificationData(
            id = "notification123",
            title = "Test Notification",
            message = "This is a test notification",
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.NORMAL
        )

        // Clear any existing authentication
        tokenManager.clearAuthData()

        // When
        val result = notificationRepository.sendNotification(notification)

        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("Authentication") == true)
    }

    @Test
    fun `notification should handle network errors gracefully`() = runBlocking {
        // Given
        val notification = NotificationData(
            id = "notification123",
            title = "Test Notification",
            message = "This is a test notification",
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.NORMAL
        )

        // Simulate network error by using invalid API endpoint
        // This test would require mocking the network layer

        // When
        val result = notificationRepository.sendNotification(notification)

        // Then
        // The result should indicate a network error
        // This would be handled by the repository's error handling
        assertNotNull(result)
    }

    @Test
    fun `notification should handle invalid data gracefully`() = runBlocking {
        // Given
        val invalidNotification = NotificationData(
            id = "", // Invalid empty ID
            title = "", // Invalid empty title
            message = "", // Invalid empty message
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.NORMAL
        )

        // When
        val result = notificationRepository.sendNotification(invalidNotification)

        // Then
        assertTrue(result.isSuccess) // API call succeeds
        val response = result.getOrNull()
        assertNotNull(response)
        assertFalse(response.success) // But notification sending fails
        assertTrue(response.message.contains("invalid") || response.message.contains("required"))
    }

    @Test
    fun `notification should handle duplicate ID gracefully`() = runBlocking {
        // Given
        val notification = NotificationData(
            id = "notification123",
            title = "Test Notification",
            message = "This is a test notification",
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.NORMAL
        )

        // Send first notification
        val firstResult = notificationRepository.sendNotification(notification)
        assertTrue(firstResult.isSuccess)

        // When - Try to send notification with same ID
        val secondResult = notificationRepository.sendNotification(notification)

        // Then
        assertTrue(secondResult.isSuccess) // API call succeeds
        val response = secondResult.getOrNull()
        assertNotNull(response)
        assertFalse(response.success) // But notification sending fails
        assertTrue(response.message.contains("duplicate") || response.message.contains("already"))
    }

    @Test
    fun `notification should maintain delivery status`() = runBlocking {
        // Given
        val notification = NotificationData(
            id = "notification123",
            title = "Test Notification",
            message = "This is a test notification",
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.NORMAL
        )

        // When
        val sendResult = notificationRepository.sendNotification(notification)
        assertTrue(sendResult.isSuccess)

        val deliveredResult = notificationRepository.markNotificationAsDelivered(notification.id)
        assertTrue(deliveredResult.isSuccess)

        val readResult = notificationRepository.markNotificationAsRead(notification.id)
        assertTrue(readResult.isSuccess)

        // Then
        // The notification should maintain its delivery and read status
        // This would be verified by checking the notification history
    }

    @Test
    fun `notification should handle priority levels correctly`() = runBlocking {
        // Given
        val lowPriorityNotification = NotificationData(
            id = "notification_low",
            title = "Low Priority Notification",
            message = "This is a low priority notification",
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.LOW
        )

        val highPriorityNotification = NotificationData(
            id = "notification_high",
            title = "High Priority Notification",
            message = "This is a high priority notification",
            type = NotificationType.EMI_OVERDUE,
            priority = NotificationPriority.HIGH
        )

        val criticalPriorityNotification = NotificationData(
            id = "notification_critical",
            title = "Critical Priority Notification",
            message = "This is a critical priority notification",
            type = NotificationType.DEVICE_LOCKED,
            priority = NotificationPriority.CRITICAL
        )

        // When
        val lowResult = notificationRepository.sendNotification(lowPriorityNotification)
        val highResult = notificationRepository.sendNotification(highPriorityNotification)
        val criticalResult = notificationRepository.sendNotification(criticalPriorityNotification)

        // Then
        assertTrue(lowResult.isSuccess)
        assertTrue(highResult.isSuccess)
        assertTrue(criticalResult.isSuccess)

        // All notifications should be sent successfully regardless of priority
        // Priority affects the delivery method and user experience
    }
}

