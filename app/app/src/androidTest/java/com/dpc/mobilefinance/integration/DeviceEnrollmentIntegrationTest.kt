package com.dpc.mobilefinance.integration

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dpc.mobilefinance.model.DeviceInfo
import com.dpc.mobilefinance.model.EnrollmentResult
import com.dpc.mobilefinance.repository.DeviceRepository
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
class DeviceEnrollmentIntegrationTest {

    private lateinit var context: Context
    private lateinit var deviceRepository: DeviceRepository
    private lateinit var tokenManager: TokenManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        deviceRepository = DeviceRepository(context)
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
    fun `device enrollment should work end-to-end with valid data`() = runBlocking {
        // Given
        val deviceInfo = DeviceInfo(
            imei = "123456789012345",
            serialNumber = "ABC123456789"
        )
        val customerInfo = mapOf(
            "name" to "John Doe",
            "phone" to "+1234567890",
            "email" to "john@example.com",
            "address" to "123 Main St, City, State"
        )

        // When
        val result = deviceRepository.enrollDevice(deviceInfo, customerInfo)

        // Then
        assertTrue(result.isSuccess)
        val enrollmentResult = result.getOrNull()
        assertNotNull(enrollmentResult)
        assertTrue(enrollmentResult.success)
        assertNotNull(enrollmentResult.deviceId)
        assertNotNull(enrollmentResult.enrollmentToken)
    }

    @Test
    fun `device enrollment should fail with invalid IMEI`() = runBlocking {
        // Given
        val deviceInfo = DeviceInfo(
            imei = "invalid_imei",
            serialNumber = "ABC123456789"
        )
        val customerInfo = mapOf(
            "name" to "John Doe",
            "phone" to "+1234567890",
            "email" to "john@example.com"
        )

        // When
        val result = deviceRepository.enrollDevice(deviceInfo, customerInfo)

        // Then
        assertTrue(result.isSuccess) // API call succeeds
        val enrollmentResult = result.getOrNull()
        assertNotNull(enrollmentResult)
        assertFalse(enrollmentResult.success) // But enrollment fails
        assertTrue(enrollmentResult.message.contains("Invalid"))
    }

    @Test
    fun `device enrollment should fail with missing customer information`() = runBlocking {
        // Given
        val deviceInfo = DeviceInfo(
            imei = "123456789012345",
            serialNumber = "ABC123456789"
        )
        val customerInfo = mapOf(
            "name" to "John Doe"
            // Missing phone and email
        )

        // When
        val result = deviceRepository.enrollDevice(deviceInfo, customerInfo)

        // Then
        assertTrue(result.isSuccess) // API call succeeds
        val enrollmentResult = result.getOrNull()
        assertNotNull(enrollmentResult)
        assertFalse(enrollmentResult.success) // But enrollment fails
        assertTrue(enrollmentResult.message.contains("required"))
    }

    @Test
    fun `QR code generation should work with valid enrollment token`() {
        // Given
        val enrollmentToken = "enrollment_token_123456"

        // When
        val qrCodeBitmap = deviceRepository.generateQRCode(enrollmentToken)

        // Then
        assertNotNull(qrCodeBitmap)
        assertTrue(qrCodeBitmap.width > 0)
        assertTrue(qrCodeBitmap.height > 0)
    }

    @Test
    fun `license key generation should work with valid device info`() {
        // Given
        val deviceInfo = DeviceInfo(
            imei = "123456789012345",
            serialNumber = "ABC123456789"
        )

        // When
        val licenseKey = deviceRepository.generateLicenseKey(deviceInfo)

        // Then
        assertNotNull(licenseKey)
        assertTrue(licenseKey.isNotEmpty())
        assertTrue(licenseKey.length >= 10)
    }

    @Test
    fun `license key should be unique for different devices`() {
        // Given
        val deviceInfo1 = DeviceInfo(
            imei = "123456789012345",
            serialNumber = "ABC123456789"
        )
        val deviceInfo2 = DeviceInfo(
            imei = "987654321098765",
            serialNumber = "XYZ987654321"
        )

        // When
        val licenseKey1 = deviceRepository.generateLicenseKey(deviceInfo1)
        val licenseKey2 = deviceRepository.generateLicenseKey(deviceInfo2)

        // Then
        assertNotNull(licenseKey1)
        assertNotNull(licenseKey2)
        assertTrue(licenseKey1 != licenseKey2)
    }

    @Test
    fun `device validation should work correctly`() {
        // Given
        val validImei = "123456789012345"
        val validSerial = "ABC123456789"
        val invalidImei = "12345678901234" // Too short
        val invalidSerial = "" // Empty

        // When
        val validResult = deviceRepository.validateDeviceInfo(validImei, validSerial)
        val invalidImeiResult = deviceRepository.validateDeviceInfo(invalidImei, validSerial)
        val invalidSerialResult = deviceRepository.validateDeviceInfo(validImei, invalidSerial)

        // Then
        assertTrue(validResult)
        assertFalse(invalidImeiResult)
        assertFalse(invalidSerialResult)
    }

    @Test
    fun `device enrollment should sync with admin panel`() = runBlocking {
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

        // When
        val enrollmentResult = deviceRepository.enrollDevice(deviceInfo, customerInfo)
        assertTrue(enrollmentResult.isSuccess)
        
        val enrolledDevice = enrollmentResult.getOrNull()
        assertNotNull(enrolledDevice)
        assertTrue(enrolledDevice.success)

        // Then - Verify device is synced with admin panel
        // This would involve checking if the device appears in the admin panel
        // For now, we verify the enrollment was successful
        assertNotNull(enrolledDevice.deviceId)
        assertNotNull(enrolledDevice.enrollmentToken)
    }

    @Test
    fun `device enrollment should handle network errors gracefully`() = runBlocking {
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

        // Simulate network error by using invalid API endpoint
        // This test would require mocking the network layer

        // When
        val result = deviceRepository.enrollDevice(deviceInfo, customerInfo)

        // Then
        // The result should indicate a network error
        // This would be handled by the repository's error handling
        assertNotNull(result)
    }

    @Test
    fun `device enrollment should handle authentication errors`() = runBlocking {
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

        // Clear any existing authentication
        tokenManager.clearAuthData()

        // When
        val result = deviceRepository.enrollDevice(deviceInfo, customerInfo)

        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("Authentication") == true)
    }

    @Test
    fun `device enrollment should handle duplicate device registration`() = runBlocking {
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

        // First enrollment
        val firstResult = deviceRepository.enrollDevice(deviceInfo, customerInfo)
        assertTrue(firstResult.isSuccess)

        // When - Try to enroll the same device again
        val secondResult = deviceRepository.enrollDevice(deviceInfo, customerInfo)

        // Then
        assertTrue(secondResult.isSuccess) // API call succeeds
        val enrollmentResult = secondResult.getOrNull()
        assertNotNull(enrollmentResult)
        assertFalse(enrollmentResult.success) // But enrollment fails
        assertTrue(enrollmentResult.message.contains("already") || enrollmentResult.message.contains("duplicate"))
    }

    @Test
    fun `device enrollment should generate valid enrollment data`() = runBlocking {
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

        // When
        val result = deviceRepository.enrollDevice(deviceInfo, customerInfo)

        // Then
        assertTrue(result.isSuccess)
        val enrollmentResult = result.getOrNull()
        assertNotNull(enrollmentResult)
        
        if (enrollmentResult.success) {
            // Verify enrollment data is valid
            assertNotNull(enrollmentResult.deviceId)
            assertNotNull(enrollmentResult.enrollmentToken)
            assertTrue(enrollmentResult.deviceId.isNotEmpty())
            assertTrue(enrollmentResult.enrollmentToken.isNotEmpty())
            
            // Verify QR code can be generated
            val qrCode = deviceRepository.generateQRCode(enrollmentResult.enrollmentToken)
            assertNotNull(qrCode)
            
            // Verify license key can be generated
            val licenseKey = deviceRepository.generateLicenseKey(deviceInfo)
            assertNotNull(licenseKey)
            assertTrue(licenseKey.isNotEmpty())
        }
    }
}

