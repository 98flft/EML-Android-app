package com.dpc.mobilefinance.service

import android.app.NotificationManager
import android.content.Context
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.repository.NotificationRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class NotificationServiceTest {

    private lateinit var context: Context
    private lateinit var notificationService: DPCFirebaseMessagingService
    private lateinit var mockNotificationRepository: NotificationRepository
    private lateinit var mockNotificationManager: NotificationManager

    @Before
    fun setup() {
        context = RuntimeEnvironment.getApplication()
        mockNotificationRepository = mockk(relaxed = true)
        mockNotificationManager = mockk(relaxed = true)
        notificationService = DPCFirebaseMessagingService()
    }

    @Test
    fun `sendEmiReminderNotification should create notification successfully`() = runBlocking {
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

        every { mockNotificationRepository.sendNotification(any()) } returns Result.success(
            ApiResponse(success = true, message = "Notification sent")
        )

        // When
        val result = notificationService.sendEmiReminderNotification(emiReminder)

        // Then
        assertTrue(result.isSuccess)
        verify { mockNotificationRepository.sendNotification(emiReminder) }
    }

    @Test
    fun `sendOverdueAlertNotification should create notification successfully`() = runBlocking {
        // Given
        val overdueAlert = NotificationData(
            id = "notification124",
            title = "EMI Payment Overdue",
            message = "Your EMI payment of ₹1000 is overdue. Please pay immediately.",
            type = NotificationType.EMI_OVERDUE,
            priority = NotificationPriority.URGENT,
            data = mapOf(
                "paymentId" to "payment124",
                "amount" to "1000",
                "overdueDays" to "3"
            )
        )

        every { mockNotificationRepository.sendNotification(any()) } returns Result.success(
            ApiResponse(success = true, message = "Notification sent")
        )

        // When
        val result = notificationService.sendOverdueAlertNotification(overdueAlert)

        // Then
        assertTrue(result.isSuccess)
        verify { mockNotificationRepository.sendNotification(overdueAlert) }
    }

    @Test
    fun `sendDeviceLockNotification should create notification successfully`() = runBlocking {
        // Given
        val deviceLockNotification = NotificationData(
            id = "notification125",
            title = "Device Locked",
            message = "Your device has been locked due to overdue payment.",
            type = NotificationType.DEVICE_LOCKED,
            priority = NotificationPriority.CRITICAL,
            data = mapOf(
                "deviceId" to "device123",
                "lockReason" to "Payment overdue"
            )
        )

        every { mockNotificationRepository.sendNotification(any()) } returns Result.success(
            ApiResponse(success = true, message = "Notification sent")
        )

        // When
        val result = notificationService.sendDeviceLockNotification(deviceLockNotification)

        // Then
        assertTrue(result.isSuccess)
        verify { mockNotificationRepository.sendNotification(deviceLockNotification) }
    }

    @Test
    fun `sendDeviceUnlockNotification should create notification successfully`() = runBlocking {
        // Given
        val deviceUnlockNotification = NotificationData(
            id = "notification126",
            title = "Device Unlocked",
            message = "Your device has been unlocked. Payment received successfully.",
            type = NotificationType.DEVICE_UNLOCKED,
            priority = NotificationPriority.HIGH,
            data = mapOf(
                "deviceId" to "device123",
                "unlockReason" to "Payment received"
            )
        )

        every { mockNotificationRepository.sendNotification(any()) } returns Result.success(
            ApiResponse(success = true, message = "Notification sent")
        )

        // When
        val result = notificationService.sendDeviceUnlockNotification(deviceUnlockNotification)

        // Then
        assertTrue(result.isSuccess)
        verify { mockNotificationRepository.sendNotification(deviceUnlockNotification) }
    }

    @Test
    fun `sendGeofenceAlertNotification should create notification successfully`() = runBlocking {
        // Given
        val geofenceAlert = NotificationData(
            id = "notification127",
            title = "Geofence Violation",
            message = "Device has left the allowed area.",
            type = NotificationType.GEOFENCE_VIOLATION,
            priority = NotificationPriority.HIGH,
            data = mapOf(
                "deviceId" to "device123",
                "geofenceId" to "geofence123",
                "violationType" to "EXIT"
            )
        )

        every { mockNotificationRepository.sendNotification(any()) } returns Result.success(
            ApiResponse(success = true, message = "Notification sent")
        )

        // When
        val result = notificationService.sendGeofenceAlertNotification(geofenceAlert)

        // Then
        assertTrue(result.isSuccess)
        verify { mockNotificationRepository.sendNotification(geofenceAlert) }
    }

    @Test
    fun `sendEmergencyNotification should create notification successfully`() = runBlocking {
        // Given
        val emergencyNotification = NotificationData(
            id = "notification128",
            title = "Emergency Alert",
            message = "Emergency situation detected. Immediate action required.",
            type = NotificationType.EMERGENCY,
            priority = NotificationPriority.CRITICAL,
            data = mapOf(
                "deviceId" to "device123",
                "emergencyType" to "THEFT",
                "location" to "37.7749,-122.4194"
            )
        )

        every { mockNotificationRepository.sendNotification(any()) } returns Result.success(
            ApiResponse(success = true, message = "Notification sent")
        )

        // When
        val result = notificationService.sendEmergencyNotification(emergencyNotification)

        // Then
        assertTrue(result.isSuccess)
        verify { mockNotificationRepository.sendNotification(emergencyNotification) }
    }

    @Test
    fun `sendCustomNotification should create notification successfully`() = runBlocking {
        // Given
        val customNotification = NotificationData(
            id = "notification129",
            title = "Custom Notification",
            message = "This is a custom notification from Admin Panel",
            type = NotificationType.CUSTOM,
            priority = NotificationPriority.NORMAL,
            data = mapOf(
                "deviceId" to "device123",
                "sender" to "admin",
                "category" to "general"
            )
        )

        every { mockNotificationRepository.sendNotification(any()) } returns Result.success(
            ApiResponse(success = true, message = "Notification sent")
        )

        // When
        val result = notificationService.sendCustomNotification(customNotification)

        // Then
        assertTrue(result.isSuccess)
        verify { mockNotificationRepository.sendNotification(customNotification) }
    }

    @Test
    fun `sendNotification should handle repository failure`() = runBlocking {
        // Given
        val notification = NotificationData(
            id = "notification130",
            title = "Test Notification",
            message = "This is a test notification",
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.NORMAL
        )

        every { mockNotificationRepository.sendNotification(any()) } returns Result.failure(
            Exception("Repository error")
        )

        // When
        val result = notificationService.sendEmiReminderNotification(notification)

        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertEquals("Repository error", exception.message)
    }

    @Test
    fun `sendNotification should handle invalid notification data`() = runBlocking {
        // Given
        val invalidNotification = NotificationData(
            id = "", // Invalid empty ID
            title = "", // Invalid empty title
            message = "", // Invalid empty message
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.NORMAL
        )

        every { mockNotificationRepository.sendNotification(any()) } returns Result.success(
            ApiResponse(success = false, message = "Invalid notification data")
        )

        // When
        val result = notificationService.sendEmiReminderNotification(invalidNotification)

        // Then
        assertTrue(result.isSuccess) // Repository call succeeds
        val response = result.getOrNull()
        assertNotNull(response)
        assertFalse(response.success) // But notification sending fails
        assertEquals("Invalid notification data", response.message)
    }

    @Test
    fun `sendNotification should handle network errors`() = runBlocking {
        // Given
        val notification = NotificationData(
            id = "notification131",
            title = "Test Notification",
            message = "This is a test notification",
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.NORMAL
        )

        every { mockNotificationRepository.sendNotification(any()) } returns Result.failure(
            Exception("Network error")
        )

        // When
        val result = notificationService.sendEmiReminderNotification(notification)

        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertEquals("Network error", exception.message)
    }

    @Test
    fun `sendNotification should handle authentication errors`() = runBlocking {
        // Given
        val notification = NotificationData(
            id = "notification132",
            title = "Test Notification",
            message = "This is a test notification",
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.NORMAL
        )

        every { mockNotificationRepository.sendNotification(any()) } returns Result.failure(
            Exception("Authentication token not available")
        )

        // When
        val result = notificationService.sendEmiReminderNotification(notification)

        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertEquals("Authentication token not available", exception.message)
    }
}

