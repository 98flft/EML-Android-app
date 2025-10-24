package com.dpc.mobilefinance.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.util.Date

@Parcelize
data class EmiPayment(
    val id: String,
    val deviceId: String,
    val customerId: String,
    val amount: Double,
    val dueDate: Long,
    val paidDate: Long? = null,
    val status: PaymentStatus,
    val installmentNumber: Int,
    val totalInstallments: Int,
    val principalAmount: Double,
    val interestAmount: Double,
    val lateFee: Double = 0.0,
    val overdueDays: Int = 0,
    val paymentMethod: String? = null,
    val transactionId: String? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable

enum class PaymentStatus {
    PENDING,
    PAID,
    OVERDUE,
    PARTIAL,
    CANCELLED,
    REFUNDED
}

@Parcelize
data class EmiSchedule(
    val deviceId: String,
    val customerId: String,
    val totalAmount: Double,
    val totalInstallments: Int,
    val monthlyAmount: Double,
    val interestRate: Double,
    val startDate: Long,
    val endDate: Long,
    val payments: List<EmiPayment>,
    val currentInstallment: Int,
    val totalPaid: Double,
    val totalRemaining: Double,
    val nextDueDate: Long?,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class PaymentUpdate(
    val paymentId: String,
    val deviceId: String,
    val status: PaymentStatus,
    val paidDate: Long? = null,
    val amount: Double? = null,
    val paymentMethod: String? = null,
    val transactionId: String? = null,
    val notes: String? = null,
    val updatedBy: String,
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class PaymentReminder(
    val id: String,
    val deviceId: String,
    val customerId: String,
    val paymentId: String,
    val dueDate: Long,
    val amount: Double,
    val reminderType: ReminderType,
    val sentAt: Long? = null,
    val isSent: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

enum class ReminderType {
    DUE_SOON,      // 3 days before due date
    DUE_TODAY,     // On due date
    OVERDUE,       // After due date
    SEVERE_OVERDUE // 7+ days overdue
}

@Parcelize
data class EmiSummary(
    val deviceId: String,
    val customerId: String,
    val totalAmount: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
    val totalInstallments: Int,
    val paidInstallments: Int,
    val remainingInstallments: Int,
    val nextDueDate: Long?,
    val overdueAmount: Double,
    val overdueInstallments: Int,
    val lastPaymentDate: Long?,
    val averagePaymentDelay: Int, // in days
    val creditScore: Int? = null
) : Parcelable

