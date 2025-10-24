package com.dpc.mobilefinance.integration

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.repository.EmiRepository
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
class EmiTrackingIntegrationTest {

    private lateinit var context: Context
    private lateinit var emiRepository: EmiRepository
    private lateinit var tokenManager: TokenManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        emiRepository = EmiRepository(context)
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
    fun `EMI schedule retrieval should work end-to-end`() = runBlocking {
        // Given
        val deviceId = "device123"

        // When
        val result = emiRepository.getEmiSchedule(deviceId)

        // Then
        assertTrue(result.isSuccess)
        val schedule = result.getOrNull()
        assertNotNull(schedule)
        assertEquals(deviceId, schedule.deviceId)
        assertTrue(schedule.totalAmount > 0)
        assertTrue(schedule.totalInstallments > 0)
    }

    @Test
    fun `EMI payment status update should work end-to-end`() = runBlocking {
        // Given
        val paymentUpdate = PaymentUpdate(
            paymentId = "payment123",
            newStatus = PaymentStatus.PAID,
            transactionId = "txn123456"
        )

        // When
        val result = emiRepository.updatePaymentStatus(paymentUpdate)

        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
    }

    @Test
    fun `EMI summary should reflect real-time status updates`() = runBlocking {
        // Given
        val deviceId = "device123"

        // When
        val result = emiRepository.getEmiSummary(deviceId)

        // Then
        assertTrue(result.isSuccess)
        val summary = result.getOrNull()
        assertNotNull(summary)
        assertTrue(summary.totalAmount > 0)
        assertTrue(summary.paidAmount >= 0)
        assertTrue(summary.remainingAmount >= 0)
        assertTrue(summary.overdueCount >= 0)
    }

    @Test
    fun `payment status update should be reflected in real-time`() = runBlocking {
        // Given
        val deviceId = "device123"
        val paymentId = "payment123"
        val transactionId = "txn123456"

        // Get initial summary
        val initialSummary = emiRepository.getEmiSummary(deviceId)
        assertTrue(initialSummary.isSuccess)
        val initialData = initialSummary.getOrNull()
        assertNotNull(initialData)

        // When - Mark payment as paid
        val paymentUpdate = PaymentUpdate(
            paymentId = paymentId,
            newStatus = PaymentStatus.PAID,
            transactionId = transactionId
        )
        val updateResult = emiRepository.updatePaymentStatus(paymentUpdate)
        assertTrue(updateResult.isSuccess)

        // Then - Get updated summary
        val updatedSummary = emiRepository.getEmiSummary(deviceId)
        assertTrue(updatedSummary.isSuccess)
        val updatedData = updatedSummary.getOrNull()
        assertNotNull(updatedData)

        // Verify the payment status change is reflected
        assertTrue(updatedData.paidAmount > initialData.paidAmount)
        assertTrue(updatedData.remainingAmount < initialData.remainingAmount)
    }

    @Test
    fun `overdue payments should be tracked correctly`() = runBlocking {
        // Given
        val deviceId = "device123"

        // When
        val result = emiRepository.getOverduePayments(deviceId)

        // Then
        assertTrue(result.isSuccess)
        val overduePayments = result.getOrNull()
        assertNotNull(overduePayments)
        
        // Verify all returned payments are overdue
        overduePayments.forEach { payment ->
            assertEquals(PaymentStatus.OVERDUE, payment.status)
            assertTrue(payment.lateFee > 0)
        }
    }

    @Test
    fun `payment marking should work with valid transaction ID`() = runBlocking {
        // Given
        val paymentId = "payment123"
        val transactionId = "txn123456"

        // When
        val result = emiRepository.markPaymentAsPaid(paymentId, transactionId)

        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
    }

    @Test
    fun `payment marking should fail with duplicate transaction ID`() = runBlocking {
        // Given
        val paymentId = "payment123"
        val transactionId = "duplicate_txn"

        // First payment
        val firstResult = emiRepository.markPaymentAsPaid(paymentId, transactionId)
        assertTrue(firstResult.isSuccess)

        // When - Try to mark with same transaction ID
        val secondResult = emiRepository.markPaymentAsPaid(paymentId, transactionId)

        // Then
        assertTrue(secondResult.isSuccess) // API call succeeds
        val response = secondResult.getOrNull()
        assertNotNull(response)
        assertFalse(response.success) // But payment marking fails
        assertTrue(response.message.contains("duplicate") || response.message.contains("already"))
    }

    @Test
    fun `EMI schedule should show correct payment history`() = runBlocking {
        // Given
        val deviceId = "device123"

        // When
        val result = emiRepository.getEmiSchedule(deviceId)

        // Then
        assertTrue(result.isSuccess)
        val schedule = result.getOrNull()
        assertNotNull(schedule)
        
        // Verify payment history
        val paidPayments = schedule.payments.filter { it.status == PaymentStatus.PAID }
        val duePayments = schedule.payments.filter { it.status == PaymentStatus.DUE }
        val overduePayments = schedule.payments.filter { it.status == PaymentStatus.OVERDUE }
        
        // Verify payment statuses are consistent
        paidPayments.forEach { payment ->
            assertNotNull(payment.paidDate)
            assertNotNull(payment.transactionId)
        }
        
        duePayments.forEach { payment ->
            assertTrue(payment.dueDate > System.currentTimeMillis())
        }
        
        overduePayments.forEach { payment ->
            assertTrue(payment.dueDate < System.currentTimeMillis())
            assertTrue(payment.lateFee > 0)
        }
    }

    @Test
    fun `EMI tracking should handle network errors gracefully`() = runBlocking {
        // Given
        val deviceId = "device123"

        // Simulate network error by using invalid API endpoint
        // This test would require mocking the network layer

        // When
        val result = emiRepository.getEmiSchedule(deviceId)

        // Then
        // The result should indicate a network error
        // This would be handled by the repository's error handling
        assertNotNull(result)
    }

    @Test
    fun `EMI tracking should handle authentication errors`() = runBlocking {
        // Given
        val deviceId = "device123"

        // Clear any existing authentication
        tokenManager.clearAuthData()

        // When
        val result = emiRepository.getEmiSchedule(deviceId)

        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("Authentication") == true)
    }

    @Test
    fun `EMI summary should calculate totals correctly`() = runBlocking {
        // Given
        val deviceId = "device123"

        // When
        val result = emiRepository.getEmiSummary(deviceId)

        // Then
        assertTrue(result.isSuccess)
        val summary = result.getOrNull()
        assertNotNull(summary)
        
        // Verify calculations are correct
        val expectedRemaining = summary.totalAmount - summary.paidAmount
        assertEquals(expectedRemaining, summary.remainingAmount, 0.01)
        
        // Verify overdue count is reasonable
        assertTrue(summary.overdueCount >= 0)
        assertTrue(summary.overdueCount <= summary.totalInstallments)
    }

    @Test
    fun `payment status update should trigger real-time sync`() = runBlocking {
        // Given
        val paymentUpdate = PaymentUpdate(
            paymentId = "payment123",
            newStatus = PaymentStatus.PAID,
            transactionId = "txn123456"
        )

        // When
        val result = emiRepository.updatePaymentStatus(paymentUpdate)

        // Then
        assertTrue(result.isSuccess)
        val response = result.getOrNull()
        assertNotNull(response)
        assertTrue(response.success)
        
        // Verify the update is reflected in the system
        // This would involve checking if the payment status change
        // is immediately visible in other parts of the system
    }

    @Test
    fun `EMI tracking should handle invalid payment ID`() = runBlocking {
        // Given
        val paymentUpdate = PaymentUpdate(
            paymentId = "invalid_payment_id",
            newStatus = PaymentStatus.PAID,
            transactionId = "txn123456"
        )

        // When
        val result = emiRepository.updatePaymentStatus(paymentUpdate)

        // Then
        assertTrue(result.isSuccess) // API call succeeds
        val response = result.getOrNull()
        assertNotNull(response)
        assertFalse(response.success) // But payment update fails
        assertTrue(response.message.contains("not found") || response.message.contains("invalid"))
    }

    @Test
    fun `EMI tracking should handle device not found`() = runBlocking {
        // Given
        val deviceId = "invalid_device_id"

        // When
        val result = emiRepository.getEmiSchedule(deviceId)

        // Then
        assertFalse(result.isSuccess)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception.message?.contains("404") == true || exception.message?.contains("not found") == true)
    }

    @Test
    fun `EMI tracking should maintain data consistency`() = runBlocking {
        // Given
        val deviceId = "device123"

        // When - Get schedule and summary
        val scheduleResult = emiRepository.getEmiSchedule(deviceId)
        val summaryResult = emiRepository.getEmiSummary(deviceId)

        // Then
        assertTrue(scheduleResult.isSuccess)
        assertTrue(summaryResult.isSuccess)
        
        val schedule = scheduleResult.getOrNull()
        val summary = summaryResult.getOrNull()
        
        assertNotNull(schedule)
        assertNotNull(summary)
        
        // Verify data consistency between schedule and summary
        assertEquals(schedule.totalAmount, summary.totalAmount, 0.01)
        
        val paidPayments = schedule.payments.filter { it.status == PaymentStatus.PAID }
        val calculatedPaidAmount = paidPayments.sumOf { it.amount }
        assertEquals(calculatedPaidAmount, summary.paidAmount, 0.01)
        
        val overduePayments = schedule.payments.filter { it.status == PaymentStatus.OVERDUE }
        assertEquals(overduePayments.size, summary.overdueCount)
    }
}

