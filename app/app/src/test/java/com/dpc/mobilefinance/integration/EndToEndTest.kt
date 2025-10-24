package com.dpc.mobilefinance.integration

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.repository.*
import com.dpc.mobilefinance.service.*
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
class EndToEndTest {

    private lateinit var context: Context
    private lateinit var deviceRepository: DeviceRepository
    private lateinit var emiRepository: EmiRepository
    private lateinit var locationRepository: LocationRepository
    private lateinit var notificationRepository: NotificationRepository
    private lateinit var syncRepository: SyncRepository
    private lateinit var deviceControlService: DeviceControlService
    private lateinit var locationTrackingService: LocationTrackingService
    private lateinit var tokenManager: TokenManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        deviceRepository = DeviceRepository(context)
        emiRepository = EmiRepository(context)
        locationRepository = LocationRepository(context)
        notificationRepository = NotificationRepository(context)
        syncRepository = SyncRepository(context)
        deviceControlService = DeviceControlService(context)
        locationTrackingService = LocationTrackingService()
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
    fun `complete device enrollment and EMI tracking workflow should work end-to-end`() = runBlocking {
        // Given
        val deviceInfo = DeviceInfo(
            imei = "123456789012345",
            serialNumber = "ABC123456789"
        )
        val customerInfo = mapOf(
            "name" to "John Doe",
            "phone" to "+1234567890",
            "email" to "john@example.com"
        )

        // Step 1: Device Enrollment
        val enrollmentResult = deviceRepository.enrollDevice(deviceInfo, customerInfo)
        assertTrue(enrollmentResult.isSuccess)
        val enrolledDevice = enrollmentResult.getOrNull()
        assertNotNull(enrolledDevice)
        assertTrue(enrolledDevice.success)

        // Step 2: EMI Schedule Retrieval
        val emiScheduleResult = emiRepository.getEmiSchedule(enrolledDevice.deviceId!!)
        assertTrue(emiScheduleResult.isSuccess)
        val emiSchedule = emiScheduleResult.getOrNull()
        assertNotNull(emiSchedule)

        // Step 3: EMI Payment Update
        val paymentUpdate = PaymentUpdate(
            paymentId = "payment123",
            newStatus = PaymentStatus.PAID,
            transactionId = "txn123456"
        )
        val paymentUpdateResult = emiRepository.updatePaymentStatus(paymentUpdate)
        assertTrue(paymentUpdateResult.isSuccess)

        // Step 4: EMI Summary Verification
        val emiSummaryResult = emiRepository.getEmiSummary(enrolledDevice.deviceId!!)
        assertTrue(emiSummaryResult.isSuccess)
        val emiSummary = emiSummaryResult.getOrNull()
        assertNotNull(emiSummary)

        // Step 5: Data Synchronization
        val syncResult = syncRepository.performFullSync()
        assertTrue(syncResult.isSuccess)

        // Verify end-to-end workflow completed successfully
        assertNotNull(enrolledDevice.deviceId)
        assertNotNull(enrolledDevice.enrollmentToken)
        assertTrue(emiSchedule.totalAmount > 0)
        assertTrue(emiSummary.totalAmount > 0)
    }

    @Test
    fun `device control and notification workflow should work end-to-end`() = runBlocking {
        // Given
        val deviceId = "device123"
        val lockCommand = DeviceCommand(
            type = DeviceAction.LOCK,
            message = "Payment overdue",
            deviceId = deviceId
        )

        // Step 1: Device Lock
        val lockResult = deviceControlService.executeDeviceCommand(lockCommand)
        assertNotNull(lockResult)

        // Step 2: Send Device Lock Notification
        val lockNotification = NotificationData(
            id = "notification123",
            title = "Device Locked",
            message = "Your device has been locked due to overdue payment.",
            type = NotificationType.DEVICE_LOCKED,
            priority = NotificationPriority.CRITICAL,
            data = mapOf(
                "deviceId" to deviceId,
                "lockReason" to "Payment overdue"
            )
        )
        val notificationResult = notificationRepository.sendNotification(lockNotification)
        assertTrue(notificationResult.isSuccess)

        // Step 3: Device Unlock
        val unlockCommand = DeviceCommand(
            type = DeviceAction.UNLOCK,
            message = "Payment made",
            deviceId = deviceId
        )
        val unlockResult = deviceControlService.executeDeviceCommand(unlockCommand)
        assertNotNull(unlockResult)

        // Step 4: Send Device Unlock Notification
        val unlockNotification = NotificationData(
            id = "notification124",
            title = "Device Unlocked",
            message = "Your device has been unlocked. Payment received successfully.",
            type = NotificationType.DEVICE_UNLOCKED,
            priority = NotificationPriority.HIGH,
            data = mapOf(
                "deviceId" to deviceId,
                "unlockReason" to "Payment received"
            )
        )
        val unlockNotificationResult = notificationRepository.sendNotification(unlockNotification)
        assertTrue(unlockNotificationResult.isSuccess)

        // Verify end-to-end workflow completed successfully
        assertNotNull(lockResult)
        assertNotNull(unlockResult)
    }

    @Test
    fun `location tracking and geofencing workflow should work end-to-end`() = runBlocking {
        // Given
        val deviceId = "device123"
        val locationData = LocationData(
            latitude = 37.7749,
            longitude = -122.4194,
            accuracy = 10.0f,
            timestamp = System.currentTimeMillis(),
            provider = "gps"
        )

        // Step 1: Send Location Update
        val locationUpdateResult = locationRepository.sendLocationUpdate(locationData)
        assertTrue(locationUpdateResult.isSuccess)

        // Step 2: Create Geofence
        val geofenceData = GeofenceData(
            id = "geofence123",
            latitude = 37.7749,
            longitude = -122.4194,
            radius = 100.0f,
            type = GeofenceType.CIRCULAR,
            name = "Home",
            description = "Home location geofence"
        )
        val geofenceResult = locationRepository.createGeofence(geofenceData)
        assertTrue(geofenceResult.isSuccess)

        // Step 3: Simulate Geofence Violation
        val geofenceEvent = GeofenceEvent(
            geofenceId = "geofence123",
            eventType = GeofenceEventType.EXIT,
            timestamp = System.currentTimeMillis(),
            location = LocationData(
                latitude = 37.7849, // Outside the geofence
                longitude = -122.4294,
                accuracy = 10.0f,
                timestamp = System.currentTimeMillis(),
                provider = "gps"
            )
        )
        val geofenceEventResult = locationRepository.sendGeofenceEvent(geofenceEvent)
        assertTrue(geofenceEventResult.isSuccess)

        // Step 4: Send Geofence Alert Notification
        val geofenceAlert = NotificationData(
            id = "notification125",
            title = "Geofence Violation",
            message = "Device has left the allowed area.",
            type = NotificationType.GEOFENCE_VIOLATION,
            priority = NotificationPriority.HIGH,
            data = mapOf(
                "deviceId" to deviceId,
                "geofenceId" to "geofence123",
                "violationType" to "EXIT"
            )
        )
        val geofenceAlertResult = notificationRepository.sendNotification(geofenceAlert)
        assertTrue(geofenceAlertResult.isSuccess)

        // Verify end-to-end workflow completed successfully
        assertNotNull(locationUpdateResult.getOrNull())
        assertNotNull(geofenceResult.getOrNull())
        assertNotNull(geofenceEventResult.getOrNull())
        assertNotNull(geofenceAlertResult.getOrNull())
    }

    @Test
    fun `EMI payment and notification workflow should work end-to-end`() = runBlocking {
        // Given
        val deviceId = "device123"
        val paymentId = "payment123"
        val transactionId = "txn123456"

        // Step 1: Send EMI Reminder Notification
        val emiReminder = NotificationData(
            id = "notification126",
            title = "EMI Payment Reminder",
            message = "Your EMI payment of ₹1000 is due tomorrow.",
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.HIGH,
            data = mapOf(
                "paymentId" to paymentId,
                "amount" to "1000",
                "dueDate" to "2024-01-15"
            )
        )
        val reminderResult = notificationRepository.sendNotification(emiReminder)
        assertTrue(reminderResult.isSuccess)

        // Step 2: Mark Payment as Paid
        val paymentUpdate = PaymentUpdate(
            paymentId = paymentId,
            newStatus = PaymentStatus.PAID,
            transactionId = transactionId
        )
        val paymentResult = emiRepository.updatePaymentStatus(paymentUpdate)
        assertTrue(paymentResult.isSuccess)

        // Step 3: Send Payment Confirmation Notification
        val paymentConfirmation = NotificationData(
            id = "notification127",
            title = "Payment Confirmed",
            message = "Your EMI payment of ₹1000 has been received successfully.",
            type = NotificationType.PAYMENT_CONFIRMED,
            priority = NotificationPriority.HIGH,
            data = mapOf(
                "paymentId" to paymentId,
                "amount" to "1000",
                "transactionId" to transactionId
            )
        )
        val confirmationResult = notificationRepository.sendNotification(paymentConfirmation)
        assertTrue(confirmationResult.isSuccess)

        // Step 4: Sync Payment Status
        val syncResult = syncRepository.syncEmiPayment()
        assertTrue(syncResult.isSuccess)

        // Verify end-to-end workflow completed successfully
        assertNotNull(reminderResult.getOrNull())
        assertNotNull(paymentResult.getOrNull())
        assertNotNull(confirmationResult.getOrNull())
        assertNotNull(syncResult.getOrNull())
    }

    @Test
    fun `data synchronization workflow should work end-to-end`() = runBlocking {
        // Given
        val deviceId = "device123"

        // Step 1: Sync Device Status
        val deviceStatusResult = syncRepository.syncDeviceStatus()
        assertTrue(deviceStatusResult.isSuccess)

        // Step 2: Sync EMI Payment
        val emiPaymentResult = syncRepository.syncEmiPayment()
        assertTrue(emiPaymentResult.isSuccess)

        // Step 3: Sync Location
        val locationResult = syncRepository.syncLocation()
        assertTrue(locationResult.isSuccess)

        // Step 4: Perform Full Sync
        val fullSyncResult = syncRepository.performFullSync()
        assertTrue(fullSyncResult.isSuccess)

        // Step 5: Get Sync Statistics
        val startDate = System.currentTimeMillis() - (24 * 60 * 60 * 1000L) // 24 hours ago
        val endDate = System.currentTimeMillis()
        val statisticsResult = syncRepository.getSyncStatistics(startDate, endDate)
        assertTrue(statisticsResult.isSuccess)

        // Step 6: Get Sync Health
        val healthResult = syncRepository.getSyncHealth()
        assertTrue(healthResult.isSuccess)

        // Verify end-to-end workflow completed successfully
        assertNotNull(deviceStatusResult.getOrNull())
        assertNotNull(emiPaymentResult.getOrNull())
        assertNotNull(locationResult.getOrNull())
        assertNotNull(fullSyncResult.getOrNull())
        assertNotNull(statisticsResult.getOrNull())
        assertNotNull(healthResult.getOrNull())
    }

    @Test
    fun `error handling and recovery workflow should work end-to-end`() = runBlocking {
        // Given
        val invalidDeviceInfo = DeviceInfo(
            imei = "invalid_imei",
            serialNumber = "invalid_serial"
        )
        val customerInfo = mapOf(
            "name" to "John Doe",
            "phone" to "+1234567890",
            "email" to "john@example.com"
        )

        // Step 1: Attempt Invalid Device Enrollment
        val enrollmentResult = deviceRepository.enrollDevice(invalidDeviceInfo, customerInfo)
        assertTrue(enrollmentResult.isSuccess) // API call succeeds
        val enrolledDevice = enrollmentResult.getOrNull()
        assertNotNull(enrolledDevice)
        assertFalse(enrolledDevice.success) // But enrollment fails

        // Step 2: Attempt Invalid Payment Update
        val invalidPaymentUpdate = PaymentUpdate(
            paymentId = "invalid_payment",
            newStatus = PaymentStatus.PAID,
            transactionId = "txn123456"
        )
        val paymentResult = emiRepository.updatePaymentStatus(invalidPaymentUpdate)
        assertTrue(paymentResult.isSuccess) // API call succeeds
        val paymentResponse = paymentResult.getOrNull()
        assertNotNull(paymentResponse)
        assertFalse(paymentResponse.success) // But payment update fails

        // Step 3: Attempt Invalid Location Update
        val invalidLocationData = LocationData(
            latitude = 999.0, // Invalid latitude
            longitude = 999.0, // Invalid longitude
            accuracy = 10.0f,
            timestamp = System.currentTimeMillis(),
            provider = "gps"
        )
        val locationResult = locationRepository.sendLocationUpdate(invalidLocationData)
        assertTrue(locationResult.isSuccess) // API call succeeds
        val locationResponse = locationResult.getOrNull()
        assertNotNull(locationResponse)
        assertFalse(locationResponse.success) // But location update fails

        // Step 4: Attempt Invalid Notification
        val invalidNotification = NotificationData(
            id = "", // Invalid empty ID
            title = "", // Invalid empty title
            message = "", // Invalid empty message
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.NORMAL
        )
        val notificationResult = notificationRepository.sendNotification(invalidNotification)
        assertTrue(notificationResult.isSuccess) // API call succeeds
        val notificationResponse = notificationResult.getOrNull()
        assertNotNull(notificationResponse)
        assertFalse(notificationResponse.success) // But notification sending fails

        // Verify error handling workflow completed successfully
        assertNotNull(enrolledDevice)
        assertNotNull(paymentResponse)
        assertNotNull(locationResponse)
        assertNotNull(notificationResponse)
    }
}

