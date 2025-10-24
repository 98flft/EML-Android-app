package com.dpc.mobilefinance.util

import com.dpc.mobilefinance.model.*
import java.util.*

object TestUtils {
    
    fun createTestDeviceInfo(): DeviceInfo {
        return DeviceInfo(
            imei = "123456789012345",
            serialNumber = "ABC123456789"
        )
    }
    
    fun createTestEmiPayment(id: String = "payment123", status: PaymentStatus = PaymentStatus.PAID): EmiPayment {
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
    
    fun createTestEmiSchedule(): EmiSchedule {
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
    
    fun createTestLocationData(): LocationData {
        return LocationData(
            latitude = 37.7749,
            longitude = -122.4194,
            accuracy = 10.0f,
            timestamp = System.currentTimeMillis(),
            provider = "gps",
            altitude = 0.0,
            speed = 0.0f,
            bearing = 0.0f
        )
    }
    
    fun createTestDeviceCommand(): DeviceCommand {
        return DeviceCommand(
            type = DeviceAction.LOCK,
            message = "Payment overdue",
            deviceId = "device123"
        )
    }
    
    fun createTestNotificationData(): NotificationData {
        return NotificationData(
            id = "notification123",
            title = "Test Notification",
            message = "This is a test notification",
            type = NotificationType.EMI_REMINDER,
            priority = NotificationPriority.HIGH
        )
    }
}

