package com.dpc.mobilefinance.api

import com.dpc.mobilefinance.model.*
import retrofit2.Response
import retrofit2.http.*

interface EmiApiService {
    
    @GET("api/emi/schedule/{deviceId}")
    suspend fun getEmiSchedule(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<EmiSchedule>
    
    @GET("api/emi/payments/{deviceId}")
    suspend fun getEmiPayments(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("status") status: String? = null,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): Response<List<EmiPayment>>
    
    @GET("api/emi/summary/{deviceId}")
    suspend fun getEmiSummary(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<EmiSummary>
    
    @POST("api/emi/payments/{paymentId}/update")
    suspend fun updatePaymentStatus(
        @Header("Authorization") token: String,
        @Path("paymentId") paymentId: String,
        @Body paymentUpdate: PaymentUpdate
    ): Response<ApiResponse>
    
    @POST("api/emi/payments")
    suspend fun createPayment(
        @Header("Authorization") token: String,
        @Body payment: EmiPayment
    ): Response<EmiPayment>
    
    @GET("api/emi/reminders/{deviceId}")
    suspend fun getPaymentReminders(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("type") type: String? = null
    ): Response<List<PaymentReminder>>
    
    @POST("api/emi/reminders")
    suspend fun createPaymentReminder(
        @Header("Authorization") token: String,
        @Body reminder: PaymentReminder
    ): Response<PaymentReminder>
    
    @PUT("api/emi/reminders/{reminderId}")
    suspend fun updateReminderStatus(
        @Header("Authorization") token: String,
        @Path("reminderId") reminderId: String,
        @Body update: ReminderStatusUpdate
    ): Response<ApiResponse>
    
    @GET("api/emi/overdue/{deviceId}")
    suspend fun getOverduePayments(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<List<EmiPayment>>
    
    @POST("api/emi/notifications/send")
    suspend fun sendPaymentNotification(
        @Header("Authorization") token: String,
        @Body notification: PaymentNotification
    ): Response<ApiResponse>
    
    @GET("api/emi/analytics/{deviceId}")
    suspend fun getPaymentAnalytics(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("period") period: String = "monthly" // daily, weekly, monthly, yearly
    ): Response<PaymentAnalytics>
    
    @POST("api/emi/sync")
    suspend fun syncPaymentData(
        @Header("Authorization") token: String,
        @Body syncRequest: PaymentSyncRequest
    ): Response<PaymentSyncResponse>
}

data class ReminderStatusUpdate(
    val isSent: Boolean,
    val sentAt: Long? = null,
    val notes: String? = null
)

data class PaymentNotification(
    val deviceId: String,
    val customerId: String,
    val type: String, // payment_due, payment_overdue, payment_reminder
    val title: String,
    val message: String,
    val data: Map<String, Any>? = null
)

data class PaymentAnalytics(
    val deviceId: String,
    val period: String,
    val totalPayments: Int,
    val onTimePayments: Int,
    val latePayments: Int,
    val averageDelay: Double,
    val totalAmount: Double,
    val paidAmount: Double,
    val remainingAmount: Double,
    val paymentTrend: List<PaymentTrendData>,
    val monthlyBreakdown: List<MonthlyPaymentData>
)

data class PaymentTrendData(
    val date: Long,
    val amount: Double,
    val status: String,
    val delay: Int
)

data class MonthlyPaymentData(
    val month: String,
    val year: Int,
    val totalAmount: Double,
    val paidAmount: Double,
    val onTimePayments: Int,
    val latePayments: Int
)

data class PaymentSyncRequest(
    val deviceId: String,
    val lastSyncTime: Long,
    val localChanges: List<PaymentUpdate>
)

data class PaymentSyncResponse(
    val success: Boolean,
    val serverChanges: List<PaymentUpdate>,
    val conflicts: List<PaymentConflict>,
    val lastSyncTime: Long
)

data class PaymentConflict(
    val localUpdate: PaymentUpdate,
    val serverUpdate: PaymentUpdate,
    val conflictType: String
)

