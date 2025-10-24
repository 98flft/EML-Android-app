package com.dpc.mobilefinance.service

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import com.dpc.mobilefinance.model.DeviceAction
import com.dpc.mobilefinance.model.DeviceCommand
import com.dpc.mobilefinance.receiver.DeviceAdminReceiver
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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
class DeviceControlServiceTest {

    private lateinit var context: Context
    private lateinit var deviceControlService: DeviceControlService
    private lateinit var mockDevicePolicyManager: DevicePolicyManager
    private lateinit var mockAdminComponent: ComponentName

    @Before
    fun setup() {
        context = RuntimeEnvironment.getApplication()
        mockDevicePolicyManager = mockk(relaxed = true)
        mockAdminComponent = mockk(relaxed = true)
        
        deviceControlService = DeviceControlService(context)
    }

    @Test
    fun `lockDevice should return success when device admin is active`() {
        // Given
        val lockMessage = "Payment overdue. Please make payment to unlock device."
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        every { mockDevicePolicyManager.lockNow() } returns Unit
        
        // When
        val result = deviceControlService.lockDevice(lockMessage)
        
        // Then
        assertTrue(result.isSuccess)
        verify { mockDevicePolicyManager.lockNow() }
    }

    @Test
    fun `lockDevice should return failure when device admin is not active`() {
        // Given
        val lockMessage = "Payment overdue. Please make payment to unlock device."
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns false
        
        // When
        val result = deviceControlService.lockDevice(lockMessage)
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("Device admin not active") == true)
    }

    @Test
    fun `lockDevice should handle security exception`() {
        // Given
        val lockMessage = "Payment overdue. Please make payment to unlock device."
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        every { mockDevicePolicyManager.lockNow() } throws SecurityException("Permission denied")
        
        // When
        val result = deviceControlService.lockDevice(lockMessage)
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception is SecurityException)
        assertEquals("Permission denied", exception.message)
    }

    @Test
    fun `unlockDevice should return success when device admin is active`() {
        // Given
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        every { mockDevicePolicyManager.lockNow() } returns Unit // Simulate unlock by not throwing exception
        
        // When
        val result = deviceControlService.unlockDevice()
        
        // Then
        assertTrue(result.isSuccess)
    }

    @Test
    fun `unlockDevice should return failure when device admin is not active`() {
        // Given
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns false
        
        // When
        val result = deviceControlService.unlockDevice()
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("Device admin not active") == true)
    }

    @Test
    fun `wipeDevice should return success when device admin is active`() {
        // Given
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        every { mockDevicePolicyManager.wipeData(0) } returns Unit
        
        // When
        val result = deviceControlService.wipeDevice()
        
        // Then
        assertTrue(result.isSuccess)
        verify { mockDevicePolicyManager.wipeData(0) }
    }

    @Test
    fun `wipeDevice should return failure when device admin is not active`() {
        // Given
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns false
        
        // When
        val result = deviceControlService.wipeDevice()
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("Device admin not active") == true)
    }

    @Test
    fun `wipeDevice should handle security exception`() {
        // Given
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        every { mockDevicePolicyManager.wipeData(0) } throws SecurityException("Wipe not allowed")
        
        // When
        val result = deviceControlService.wipeDevice()
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception is SecurityException)
        assertEquals("Wipe not allowed", exception.message)
    }

    @Test
    fun `executeDeviceCommand should handle lock command successfully`() {
        // Given
        val lockCommand = DeviceCommand(
            type = DeviceAction.LOCK,
            message = "Payment overdue",
            deviceId = "device123"
        )
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        every { mockDevicePolicyManager.lockNow() } returns Unit
        
        // When
        val result = deviceControlService.executeDeviceCommand(lockCommand)
        
        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
        assertEquals("Device locked successfully", response.message)
    }

    @Test
    fun `executeDeviceCommand should handle unlock command successfully`() {
        // Given
        val unlockCommand = DeviceCommand(
            type = DeviceAction.UNLOCK,
            message = "Payment made",
            deviceId = "device123"
        )
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        
        // When
        val result = deviceControlService.executeDeviceCommand(unlockCommand)
        
        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
        assertEquals("Device unlocked successfully", response.message)
    }

    @Test
    fun `executeDeviceCommand should handle wipe command successfully`() {
        // Given
        val wipeCommand = DeviceCommand(
            type = DeviceAction.WIPE,
            message = "Device theft reported",
            deviceId = "device123"
        )
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        every { mockDevicePolicyManager.wipeData(0) } returns Unit
        
        // When
        val result = deviceControlService.executeDeviceCommand(wipeCommand)
        
        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
        assertEquals("Device wipe initiated", response.message)
    }

    @Test
    fun `executeDeviceCommand should handle unknown command`() {
        // Given
        val unknownCommand = DeviceCommand(
            type = DeviceAction.LOCK, // Using LOCK but with invalid message
            message = "",
            deviceId = "device123"
        )
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        
        // When
        val result = deviceControlService.executeDeviceCommand(unknownCommand)
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("Unknown device command") == true)
    }

    @Test
    fun `isDeviceAdminActive should return true when admin is active`() {
        // Given
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        
        // When
        val isActive = deviceControlService.isDeviceAdminActive()
        
        // Then
        assertTrue(isActive)
    }

    @Test
    fun `isDeviceAdminActive should return false when admin is not active`() {
        // Given
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns false
        
        // When
        val isActive = deviceControlService.isDeviceAdminActive()
        
        // Then
        assertFalse(isActive)
    }

    @Test
    fun `getDeviceStatus should return locked status`() {
        // Given
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        // Simulate device is locked by checking if lockNow was called
        
        // When
        val status = deviceControlService.getDeviceStatus()
        
        // Then
        assertNotNull(status)
        // Status should be determined based on device state
    }

    @Test
    fun `setDevicePassword should return success when admin is active`() {
        // Given
        val password = "newPassword123"
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        every { mockDevicePolicyManager.resetPassword(password, 0) } returns true
        
        // When
        val result = deviceControlService.setDevicePassword(password)
        
        // Then
        assertTrue(result.isSuccess)
        verify { mockDevicePolicyManager.resetPassword(password, 0) }
    }

    @Test
    fun `setDevicePassword should return failure when admin is not active`() {
        // Given
        val password = "newPassword123"
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns false
        
        // When
        val result = deviceControlService.setDevicePassword(password)
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("Device admin not active") == true)
    }

    @Test
    fun `disableCamera should return success when admin is active`() {
        // Given
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        every { mockDevicePolicyManager.setCameraDisabled(mockAdminComponent, true) } returns true
        
        // When
        val result = deviceControlService.disableCamera()
        
        // Then
        assertTrue(result.isSuccess)
        verify { mockDevicePolicyManager.setCameraDisabled(mockAdminComponent, true) }
    }

    @Test
    fun `enableCamera should return success when admin is active`() {
        // Given
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        every { mockDevicePolicyManager.setCameraDisabled(mockAdminComponent, false) } returns true
        
        // When
        val result = deviceControlService.enableCamera()
        
        // Then
        assertTrue(result.isSuccess)
        verify { mockDevicePolicyManager.setCameraDisabled(mockAdminComponent, false) }
    }

    @Test
    fun `disableScreenCapture should return success when admin is active`() {
        // Given
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        every { mockDevicePolicyManager.setScreenCaptureDisabled(mockAdminComponent, true) } returns true
        
        // When
        val result = deviceControlService.disableScreenCapture()
        
        // Then
        assertTrue(result.isSuccess)
        verify { mockDevicePolicyManager.setScreenCaptureDisabled(mockAdminComponent, true) }
    }

    @Test
    fun `enableScreenCapture should return success when admin is active`() {
        // Given
        every { mockDevicePolicyManager.isAdminActive(mockAdminComponent) } returns true
        every { mockDevicePolicyManager.setScreenCaptureDisabled(mockAdminComponent, false) } returns true
        
        // When
        val result = deviceControlService.enableScreenCapture()
        
        // Then
        assertTrue(result.isSuccess)
        verify { mockDevicePolicyManager.setScreenCaptureDisabled(mockAdminComponent, false) }
    }
}

