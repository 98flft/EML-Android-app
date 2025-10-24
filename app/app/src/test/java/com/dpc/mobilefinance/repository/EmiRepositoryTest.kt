package com.dpc.mobilefinance.repository

import android.content.Context
import com.dpc.mobilefinance.api.ApiClient
import com.dpc.mobilefinance.api.EmiApiService
import com.dpc.mobilefinance.model.*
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
class EmiRepositoryTest {

    private lateinit var context: Context
    private lateinit var emiRepository: EmiRepository
    private lateinit var mockEmiApiService: EmiApiService
    private lateinit var mockTokenManager: TokenManager

    @Before
    fun setup() {
        context = RuntimeEnvironment.getApplication()
        mockEmiApiService = mockk(relaxed = true)
        mockTokenManager = mockk(relaxed = true)
        
        mockkStatic(ApiClient::class)
        mockkStatic(TokenManager::class)
        
        every { ApiClient.getInstance(any()) } returns mockk()
        every { TokenManager.getInstance(any()) } returns mockTokenManager
        
        emiRepository = EmiRepository(context)
    }

    @After
    fun tearDown() {
        unmockkStatic(ApiClient::class)
        unmockkStatic(TokenManager::class)
    }

    @Test
    fun `getEmiSchedule should return schedule for valid device`() = runBlocking {
        // Given
        val deviceId = "device123"
        val mockResponse = mockk<Response<EmiSchedule>>()
        val emiSchedule = createTestEmiSchedule()
        
        every { mockResponse.isSuccessful } returns true
        every { mockResponse.body() } returns emiSchedule
        every { mockEmiApiService.getEmiSchedule(any(), any()) } returns mockResponse
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = emiRepository.getEmiSchedule(deviceId)
        
        // Then
        assertTrue(result.isSuccess)
        val schedule = result.getOrNull()
        assertNotNull(schedule)
        assertEquals(deviceId, schedule.deviceId)
        assertEquals(12000.0, schedule.totalAmount)
        assertEquals(12, schedule.totalInstallments)
        assertEquals(3, schedule.payments.size)
    }

    @Test
    fun `getEmiSchedule should handle API failure`() = runBlocking {
        // Given
        val deviceId = "device123"
        val mockResponse = mockk<Response<EmiSchedule>>()
        
        every { mockResponse.isSuccessful } returns false
        every { mockResponse.code() } returns 404
        every { mockEmiApiService.getEmiSchedule(any(), any()) } returns mockResponse
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = emiRepository.getEmiSchedule(deviceId)
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("404") == true)
    }

    @Test
    fun `updatePaymentStatus should return success for valid payment`() = runBlocking {
        // Given
        val paymentUpdate = PaymentUpdate(
            paymentId = "payment123",
            newStatus = PaymentStatus.PAID,
            transactionId = "txn123"
        )
        val mockResponse = mockk<Response<ApiResponse>>()
        val apiResponse = ApiResponse(
            success = true,
            message = "Payment status updated successfully"
        )
        
        every { mockResponse.isSuccessful } returns true
        every { mockResponse.body() } returns apiResponse
        every { mockEmiApiService.updatePaymentStatus(any(), any()) } returns mockResponse
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = emiRepository.updatePaymentStatus(paymentUpdate)
        
        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
        assertEquals("Payment status updated successfully", response.message)
    }

    @Test
    fun `updatePaymentStatus should handle invalid payment ID`() = runBlocking {
        // Given
        val paymentUpdate = PaymentUpdate(
            paymentId = "invalid_payment",
            newStatus = PaymentStatus.PAID,
            transactionId = "txn123"
        )
        val mockResponse = mockk<Response<ApiResponse>>()
        val apiResponse = ApiResponse(
            success = false,
            message = "Payment not found"
        )
        
        every { mockResponse.isSuccessful } returns true
        every { mockResponse.body() } returns apiResponse
        every { mockEmiApiService.updatePaymentStatus(any(), any()) } returns mockResponse
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = emiRepository.updatePaymentStatus(paymentUpdate)
        
        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertFalse(response.success)
        assertEquals("Payment not found", response.message)
    }

    @Test
    fun `getEmiSummary should return summary for valid device`() = runBlocking {
        // Given
        val deviceId = "device123"
        val mockResponse = mockk<Response<EmiSummary>>()
        val emiSummary = EmiSummary(
            totalAmount = 12000.0,
            paidAmount = 3000.0,
            remainingAmount = 9000.0,
            overdueCount = 1,
            nextDueDate = System.currentTimeMillis() + 86400000L
        )
        
        every { mockResponse.isSuccessful } returns true
        every { mockResponse.body() } returns emiSummary
        every { mockEmiApiService.getEmiSummary(any(), any()) } returns mockResponse
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = emiRepository.getEmiSummary(deviceId)
        
        // Then
        assertTrue(result.isSuccess)
        val summary = result.getOrNull()
        assertNotNull(summary)
        assertEquals(12000.0, summary.totalAmount)
        assertEquals(3000.0, summary.paidAmount)
        assertEquals(9000.0, summary.remainingAmount)
        assertEquals(1, summary.overdueCount)
    }

    @Test
    fun `getEmiSummary should handle device not found`() = runBlocking {
        // Given
        val deviceId = "invalid_device"
        val mockResponse = mockk<Response<EmiSummary>>()
        
        every { mockResponse.isSuccessful } returns false
        every { mockResponse.code() } returns 404
        every { mockEmiApiService.getEmiSummary(any(), any()) } returns mockResponse
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = emiRepository.getEmiSummary(deviceId)
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("404") == true)
    }

    @Test
    fun `markPaymentAsPaid should return success for valid payment`() = runBlocking {
        // Given
        val paymentId = "payment123"
        val transactionId = "txn123"
        val mockResponse = mockk<Response<ApiResponse>>()
        val apiResponse = ApiResponse(
            success = true,
            message = "Payment marked as paid"
        )
        
        every { mockResponse.isSuccessful } returns true
        every { mockResponse.body() } returns apiResponse
        every { mockEmiApiService.markPaymentAsPaid(any(), any(), any()) } returns mockResponse
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = emiRepository.markPaymentAsPaid(paymentId, transactionId)
        
        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
        assertEquals("Payment marked as paid", response.message)
    }

    @Test
    fun `markPaymentAsPaid should handle duplicate transaction`() = runBlocking {
        // Given
        val paymentId = "payment123"
        val transactionId = "duplicate_txn"
        val mockResponse = mockk<Response<ApiResponse>>()
        val apiResponse = ApiResponse(
            success = false,
            message = "Transaction already exists"
        )
        
        every { mockResponse.isSuccessful } returns true
        every { mockResponse.body() } returns apiResponse
        every { mockEmiApiService.markPaymentAsPaid(any(), any(), any()) } returns mockResponse
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = emiRepository.markPaymentAsPaid(paymentId, transactionId)
        
        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertFalse(response.success)
        assertEquals("Transaction already exists", response.message)
    }

    @Test
    fun `getOverduePayments should return overdue payments`() = runBlocking {
        // Given
        val deviceId = "device123"
        val mockResponse = mockk<Response<List<EmiPayment>>>()
        val overduePayments = listOf(
            createTestEmiPayment("payment1", PaymentStatus.OVERDUE),
            createTestEmiPayment("payment2", PaymentStatus.OVERDUE)
        )
        
        every { mockResponse.isSuccessful } returns true
        every { mockResponse.body() } returns overduePayments
        every { mockEmiApiService.getOverduePayments(any(), any()) } returns mockResponse
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = emiRepository.getOverduePayments(deviceId)
        
        // Then
        assertTrue(result.isSuccess)
        val payments = result.getOrNull()
        assertNotNull(payments)
        assertEquals(2, payments.size)
        assertTrue(payments.all { it.status == PaymentStatus.OVERDUE })
    }

    @Test
    fun `getOverduePayments should return empty list when no overdue payments`() = runBlocking {
        // Given
        val deviceId = "device123"
        val mockResponse = mockk<Response<List<EmiPayment>>>()
        val emptyList = emptyList<EmiPayment>()
        
        every { mockResponse.isSuccessful } returns true
        every { mockResponse.body() } returns emptyList
        every { mockEmiApiService.getOverduePayments(any(), any()) } returns mockResponse
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = emiRepository.getOverduePayments(deviceId)
        
        // Then
        assertTrue(result.isSuccess)
        val payments = result.getOrNull()
        assertNotNull(payments)
        assertTrue(payments.isEmpty())
    }

    @Test
    fun `getEmiSchedule should handle network exception`() = runBlocking {
        // Given
        val deviceId = "device123"
        
        every { mockEmiApiService.getEmiSchedule(any(), any()) } throws Exception("Network error")
        every { mockTokenManager.getAuthorizationHeader() } returns "Bearer test_token"
        
        // When
        val result = emiRepository.getEmiSchedule(deviceId)
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertEquals("Network error", exception.message)
    }

    @Test
    fun `updatePaymentStatus should handle authentication failure`() = runBlocking {
        // Given
        val paymentUpdate = PaymentUpdate(
            paymentId = "payment123",
            newStatus = PaymentStatus.PAID,
            transactionId = "txn123"
        )
        
        every { mockTokenManager.getAuthorizationHeader() } returns null
        
        // When
        val result = emiRepository.updatePaymentStatus(paymentUpdate)
        
        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("Authentication token not available") == true)
    }

    private fun createTestEmiSchedule(): EmiSchedule {
        return EmiSchedule(
            deviceId = "device123",
            totalAmount = 12000.0,
            totalInstallments = 12,
            payments = listOf(
                createTestEmiPayment("payment1", PaymentStatus.PAID),
                createTestEmiPayment("payment2", PaymentStatus.PAID),
                createTestEmiPayment("payment3", PaymentStatus.DUE)
            )
        )
    }

    private fun createTestEmiPayment(id: String, status: PaymentStatus): EmiPayment {
        return EmiPayment(
            id = id,
            amount = 1000.0,
            dueDate = System.currentTimeMillis() + 86400000L,
            status = status,
            paidDate = if (status == PaymentStatus.PAID) System.currentTimeMillis() else null,
            transactionId = if (status == PaymentStatus.PAID) "txn_$id" else null,
            lateFee = if (status == PaymentStatus.OVERDUE) 50.0 else 0.0
        )
    }
}

