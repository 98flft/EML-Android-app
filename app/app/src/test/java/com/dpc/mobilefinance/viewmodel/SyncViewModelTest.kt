package com.dpc.mobilefinance.viewmodel

import android.app.Application
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.repository.SyncRepository
import io.mockk.every
import io.mockk.mockk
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
class SyncViewModelTest {

    private lateinit var application: Application
    private lateinit var syncViewModel: SyncViewModel
    private lateinit var mockSyncRepository: SyncRepository

    @Before
    fun setup() {
        application = RuntimeEnvironment.getApplication()
        mockSyncRepository = mockk(relaxed = true)
        syncViewModel = SyncViewModel(application)
    }

    @Test
    fun `performFullSync should update lastSyncTime on success`() = runBlocking {
        // Given
        val mockResponse = SyncResponse(
            success = true,
            message = "Full sync completed",
            syncTimestamp = System.currentTimeMillis()
        )
        every { mockSyncRepository.performFullSync() } returns Result.success(mockResponse)

        // When
        syncViewModel.performFullSync()

        // Then
        // Verify that lastSyncTime is updated
        assertNotNull(syncViewModel.lastSyncTime.value)
    }

    @Test
    fun `performIncrementalSync should update lastSyncTime on success`() = runBlocking {
        // Given
        val mockResponse = SyncResponse(
            success = true,
            message = "Incremental sync completed",
            syncTimestamp = System.currentTimeMillis()
        )
        every { mockSyncRepository.performIncrementalSync(any()) } returns Result.success(mockResponse)

        // When
        syncViewModel.performIncrementalSync()

        // Then
        // Verify that lastSyncTime is updated
        assertNotNull(syncViewModel.lastSyncTime.value)
    }

    @Test
    fun `syncDeviceStatus should handle success`() = runBlocking {
        // Given
        val mockResponse = SyncResponse(
            success = true,
            message = "Device status synced",
            syncTimestamp = System.currentTimeMillis()
        )
        every { mockSyncRepository.syncDeviceStatus() } returns Result.success(mockResponse)

        // When
        syncViewModel.syncDeviceStatus()

        // Then
        // Verify success handling
        assertNotNull(syncViewModel.lastSyncTime.value)
    }

    @Test
    fun `syncEmiPayment should handle success`() = runBlocking {
        // Given
        val mockResponse = SyncResponse(
            success = true,
            message = "EMI payment synced",
            syncTimestamp = System.currentTimeMillis()
        )
        every { mockSyncRepository.syncEmiPayment() } returns Result.success(mockResponse)

        // When
        syncViewModel.syncEmiPayment()

        // Then
        // Verify success handling
        assertNotNull(syncViewModel.lastSyncTime.value)
    }

    @Test
    fun `syncLocation should handle success`() = runBlocking {
        // Given
        val mockResponse = SyncResponse(
            success = true,
            message = "Location synced",
            syncTimestamp = System.currentTimeMillis()
        )
        every { mockSyncRepository.syncLocation() } returns Result.success(mockResponse)

        // When
        syncViewModel.syncLocation()

        // Then
        // Verify success handling
        assertNotNull(syncViewModel.lastSyncTime.value)
    }

    @Test
    fun `formatSyncType should return correct string`() {
        // When
        val deviceStatus = syncViewModel.formatSyncType(SyncType.DEVICE_STATUS)
        val emiPayment = syncViewModel.formatSyncType(SyncType.EMI_PAYMENT)
        val fullSync = syncViewModel.formatSyncType(SyncType.FULL_SYNC)

        // Then
        assertEquals("Device Status", deviceStatus)
        assertEquals("EMI Payment", emiPayment)
        assertEquals("Full Sync", fullSync)
    }

    @Test
    fun `formatActionStatus should return correct string`() {
        // When
        val pending = syncViewModel.formatActionStatus(ActionStatus.PENDING)
        val confirmed = syncViewModel.formatActionStatus(ActionStatus.CONFIRMED)
        val failed = syncViewModel.formatActionStatus(ActionStatus.FAILED)

        // Then
        assertEquals("Pending", pending)
        assertEquals("Confirmed", confirmed)
        assertEquals("Failed", failed)
    }

    @Test
    fun `formatUpdateType should return correct string`() {
        // When
        val deviceLocked = syncViewModel.formatUpdateType(UpdateType.DEVICE_LOCKED)
        val emiPaid = syncViewModel.formatUpdateType(UpdateType.EMI_PAID)
        val locationChanged = syncViewModel.formatUpdateType(UpdateType.LOCATION_CHANGED)

        // Then
        assertEquals("Device Locked", deviceLocked)
        assertEquals("EMI Paid", emiPaid)
        assertEquals("Location Changed", locationChanged)
    }

    @Test
    fun `formatTimestamp should return formatted string`() {
        // Given
        val timestamp = System.currentTimeMillis()

        // When
        val formatted = syncViewModel.formatTimestamp(timestamp)

        // Then
        assertNotNull(formatted)
        assertTrue(formatted.isNotEmpty())
    }

    @Test
    fun `formatDuration should return formatted string`() {
        // Given
        val duration = 3661000L // 1 hour, 1 minute, 1 second

        // When
        val formatted = syncViewModel.formatDuration(duration)

        // Then
        assertNotNull(formatted)
        assertTrue(formatted.contains("h"))
    }

    @Test
    fun `getActionStatusColor should return correct color`() {
        // When
        val pendingColor = syncViewModel.getActionStatusColor(ActionStatus.PENDING)
        val confirmedColor = syncViewModel.getActionStatusColor(ActionStatus.CONFIRMED)
        val failedColor = syncViewModel.getActionStatusColor(ActionStatus.FAILED)

        // Then
        assertNotNull(pendingColor)
        assertNotNull(confirmedColor)
        assertNotNull(failedColor)
        assertTrue(pendingColor != confirmedColor)
        assertTrue(confirmedColor != failedColor)
    }

    @Test
    fun `getUpdatePriorityColor should return correct color`() {
        // When
        val lowColor = syncViewModel.getUpdatePriorityColor(UpdatePriority.LOW)
        val highColor = syncViewModel.getUpdatePriorityColor(UpdatePriority.HIGH)
        val criticalColor = syncViewModel.getUpdatePriorityColor(UpdatePriority.CRITICAL)

        // Then
        assertNotNull(lowColor)
        assertNotNull(highColor)
        assertNotNull(criticalColor)
        assertTrue(lowColor != highColor)
        assertTrue(highColor != criticalColor)
    }

    @Test
    fun `getSyncHealthColor should return correct color for healthy status`() {
        // Given
        val healthySync = SyncHealth(
            deviceId = "device123",
            isHealthy = true,
            lastSuccessfulSync = System.currentTimeMillis(),
            consecutiveFailures = 0,
            healthScore = 0.9
        )

        // When
        val color = syncViewModel.getSyncHealthColor(healthySync)

        // Then
        assertNotNull(color)
    }

    @Test
    fun `getSyncHealthText should return correct text for healthy status`() {
        // Given
        val healthySync = SyncHealth(
            deviceId = "device123",
            isHealthy = true,
            lastSuccessfulSync = System.currentTimeMillis(),
            consecutiveFailures = 0,
            healthScore = 0.9
        )

        // When
        val text = syncViewModel.getSyncHealthText(healthySync)

        // Then
        assertEquals("Healthy", text)
    }

    @Test
    fun `clearError should clear error message`() {
        // Given
        syncViewModel.clearError()

        // When
        val errorMessage = syncViewModel.errorMessage.value

        // Then
        assertNotNull(errorMessage)
    }
}

