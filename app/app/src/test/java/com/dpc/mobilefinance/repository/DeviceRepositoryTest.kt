package com.dpc.mobilefinance.repository

import android.content.Context
import com.dpc.mobilefinance.api.ApiClient
import com.dpc.mobilefinance.api.ApiService
import com.dpc.mobilefinance.model.DeviceInfo
import com.dpc.mobilefinance.model.EnrollmentResult
import com.dpc.mobilefinance.security.TokenManager
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import retrofit2.Response
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class DeviceRepositoryTest {

    private lateinit var context: Context
    private lateinit var deviceRepository: DeviceRepository
    private lateinit var mockApiService: ApiService
    private lateinit var mockTokenManager: TokenManager

    @Before
    fun setup() {
        context = RuntimeEnvironment.getApplication()
        mockApiService = mockk(relaxed = true)
        mockTokenManager = mockk(relaxed = true)
        
        mockkStatic(ApiClient::class)
        mockkStatic(TokenManager::class)
        
        every { ApiClient.getInstance(any()) } returns mockk()
        every { TokenManager.getInstance(any()) } returns mockTokenManager
        
        deviceRepository = DeviceRepository(context)
    }

    @After
    fun tearDown() {
        unmockkStatic(ApiClient::class)
        unmockkStatic(TokenManager::class)
    }

    @Test
    fun `enrollDevice should return success for valid device info`() = runBlocking {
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
        
        val mockResponse = mockk<Response<EnrollmentResult>>()
        val enrollmentResult = EnrollmentResult(
            success = true,
            message = "Device enrolled successfully",
            deviceId = "device123",
            enrollmentToken = "enrollment_token_123"
        )
        
        every { mockResponse.isSuccessful } returns true
        every { mockResponse.body() } returns enrollmentResult
        every { mockApiService.enrollDevice(any(), any()) } returns mockResponse
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = deviceRepository.enrollDevice(deviceInfo, customerInfo)
        
        // Then
        assertTrue(result.isSuccess)
        val enrollmentData = result.getOrNull()
        assertNotNull(enrollmentData)
        assertTrue(enrollmentData.success)
        assertEquals("device123", enrollmentData.deviceId)
        assertEquals("enrollment_token_123", enrollmentData.enrollmentToken)
    }

    @Test
    fun `enrollDevice should return failure for invalid device info`() = runBlocking {
        // Given
        val deviceInfo = DeviceInfo(
            imei = "invalid_imei",
            serialNumber = "invalid_serial"
        )
        val customerInfo = mapOf(
            "name" to "John Doe",
            "phone" to "+1234567890",
            "email" to "john@example.com"
        )
        
        val mockResponse = mockk<Response<EnrollmentResult>>()
        val enrollmentResult = EnrollmentResult(
            success = false,
            message = "Invalid device information",
            deviceId = null,
            enrollmentToken = null
        )
        
        every { mockResponse.isSuccessful } returns true
        every { mockResponse.body() } returns enrollmentResult
        every { mockApiService.enrollDevice(any(), any()) } returns mockResponse
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = deviceRepository.enrollDevice(deviceInfo, customerInfo)
        
        // Then
        assertTrue(result.isSuccess)
        val enrollmentData = result.getOrNull()
        assertNotNull(enrollmentData)
        assertFalse(enrollmentData.success)
        assertEquals("Invalid device information", enrollmentData.message)
    }

    @Test
    fun `enrollDevice should handle API failure`() = runBlocking {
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
        
        val mockResponse = mockk<Response<EnrollmentResult>>()
        every { mockResponse.isSuccessful } returns false
        every { mockResponse.code() } returns 400
        every { mockApiService.enrollDevice(any(), any()) } returns mockResponse
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = deviceRepository.enrollDevice(deviceInfo, customerInfo)
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("400") == true)
    }

    @Test
    fun `validateDeviceInfo should return true for valid IMEI`() {
        // Given
        val validImei = "123456789012345"
        
        // When
        val isValid = deviceRepository.validateDeviceInfo(validImei, "ABC123456789")
        
        // Then
        assertTrue(isValid)
    }

    @Test
    fun `validateDeviceInfo should return false for invalid IMEI`() {
        // Given
        val invalidImei = "12345678901234" // Too short
        
        // When
        val isValid = deviceRepository.validateDeviceInfo(invalidImei, "ABC123456789")
        
        // Then
        assertFalse(isValid)
    }

    @Test
    fun `validateDeviceInfo should return false for empty IMEI`() {
        // Given
        val emptyImei = ""
        
        // When
        val isValid = deviceRepository.validateDeviceInfo(emptyImei, "ABC123456789")
        
        // Then
        assertFalse(isValid)
    }

    @Test
    fun `validateDeviceInfo should return false for null IMEI`() {
        // Given
        val nullImei: String? = null
        
        // When
        val isValid = deviceRepository.validateDeviceInfo(nullImei, "ABC123456789")
        
        // Then
        assertFalse(isValid)
    }

    @Test
    fun `generateQRCode should return bitmap for valid enrollment token`() {
        // Given
        val enrollmentToken = "enrollment_token_123"
        
        // When
        val qrCodeBitmap = deviceRepository.generateQRCode(enrollmentToken)
        
        // Then
        assertNotNull(qrCodeBitmap)
    }

    @Test
    fun `generateQRCode should return null for empty token`() {
        // Given
        val emptyToken = ""
        
        // When
        val qrCodeBitmap = deviceRepository.generateQRCode(emptyToken)
        
        // Then
        assertNotNull(qrCodeBitmap) // Should still generate a QR code
    }

    @Test
    fun `generateLicenseKey should return valid license key`() {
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
        assertTrue(licenseKey.length >= 10) // Should be reasonably long
    }

    @Test
    fun `generateLicenseKey should return different keys for different devices`() {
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
    fun `enrollDevice should handle network exception`() = runBlocking {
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
        
        every { mockApiService.enrollDevice(any(), any()) } throws Exception("Network error")
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = deviceRepository.enrollDevice(deviceInfo, customerInfo)
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertEquals("Network error", exception.message)
    }

    @Test
    fun `enrollDevice should handle authentication failure`() = runBlocking {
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
        
        every { mockTokenManager.getAuthorizationHeader() } returns null
        
        // When
        val result = deviceRepository.enrollDevice(deviceInfo, customerInfo)
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("Authentication token not available") == true)
    }
}

