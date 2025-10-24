package com.dpc.mobilefinance.repository

import com.dpc.mobilefinance.api.ApiClient
import com.dpc.mobilefinance.api.EmiApiService
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.security.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.*

class EmiRepository {
    
    private val emiApiService: EmiApiService = ApiClient.apiService as EmiApiService
    
    suspend fun getEmiSchedule(deviceId: String): Result<EmiSchedule> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = emiApiService.getEmiSchedule("Bearer $token", deviceId)
            
            if (response.isSuccessful) {
                val schedule = response.body()
                if (schedule != null) {
                    Result.success(schedule)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()} - ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getEmiPayments(
        deviceId: String,
        status: PaymentStatus? = null,
        limit: Int = 50,
        offset: Int = 0
    ): Result<List<EmiPayment>> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = emiApiService.getEmiPayments(
                "Bearer $token",
                deviceId,
                status?.name,
                limit,
                offset
            )
            
            if (response.isSuccessful) {
                val payments = response.body()
                if (payments != null) {
                    Result.success(payments)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getEmiSummary(deviceId: String): Result<EmiSummary> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = emiApiService.getEmiSummary("Bearer $token", deviceId)
            
            if (response.isSuccessful) {
                val summary = response.body()
                if (summary != null) {
                    Result.success(summary)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updatePaymentStatus(paymentUpdate: PaymentUpdate): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = emiApiService.updatePaymentStatus(
                "Bearer $token",
                paymentUpdate.paymentId,
                paymentUpdate
            )
            
            if (response.isSuccessful) {
                val result = response.body()
                Result.success(result?.success == true)
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun markPaymentAsPaid(
        paymentId: String,
        deviceId: String,
        amount: Double,
        paymentMethod: String,
        transactionId: String? = null,
        notes: String? = null
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val paymentUpdate = PaymentUpdate(
                paymentId = paymentId,
                deviceId = deviceId,
                status = PaymentStatus.PAID,
                paidDate = System.currentTimeMillis(),
                amount = amount,
                paymentMethod = paymentMethod,
                transactionId = transactionId,
                notes = notes,
                updatedBy = "mobile_app"
            )
            
            updatePaymentStatus(paymentUpdate)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun markPaymentAsOverdue(paymentId: String, deviceId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val paymentUpdate = PaymentUpdate(
                paymentId = paymentId,
                deviceId = deviceId,
                status = PaymentStatus.OVERDUE,
                updatedBy = "mobile_app"
            )
            
            updatePaymentStatus(paymentUpdate)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getOverduePayments(deviceId: String): Result<List<EmiPayment>> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = emiApiService.getOverduePayments("Bearer $token", deviceId)
            
            if (response.isSuccessful) {
                val payments = response.body()
                if (payments != null) {
                    Result.success(payments)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getPaymentReminders(deviceId: String): Result<List<PaymentReminder>> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val response = emiApiService.getPaymentReminders("Bearer $token", deviceId)
            
            if (response.isSuccessful) {
                val reminders = response.body()
                if (reminders != null) {
                    Result.success(reminders)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun syncPaymentData(deviceId: String, lastSyncTime: Long): Result<PaymentSyncResponse> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val syncRequest = PaymentSyncRequest(
                deviceId = deviceId,
                lastSyncTime = lastSyncTime,
                localChanges = emptyList() // TODO: Get local changes from local database
            )
            
            val response = emiApiService.syncPaymentData("Bearer $token", syncRequest)
            
            if (response.isSuccessful) {
                val syncResponse = response.body()
                if (syncResponse != null) {
                    Result.success(syncResponse)
                } else {
                    Result.failure(Exception("Empty response"))
                }
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun sendPaymentNotification(
        deviceId: String,
        customerId: String,
        type: String,
        title: String,
        message: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = TokenManager.getAccessToken()
            if (token.isNullOrEmpty()) {
                return@withContext Result.failure(Exception("Authentication token not available"))
            }
            
            val notification = PaymentNotification(
                deviceId = deviceId,
                customerId = customerId,
                type = type,
                title = title,
                message = message
            )
            
            val response = emiApiService.sendPaymentNotification("Bearer $token", notification)
            
            if (response.isSuccessful) {
                val result = response.body()
                Result.success(result?.success == true)
            } else {
                Result.failure(Exception("API call failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun calculateOverdueDays(dueDate: Long): Int {
        val currentTime = System.currentTimeMillis()
        val overdueTime = currentTime - dueDate
        return (overdueTime / (24 * 60 * 60 * 1000)).toInt()
    }
    
    fun getPaymentStatusColor(status: PaymentStatus): Int {
        return when (status) {
            PaymentStatus.PAID -> android.graphics.Color.parseColor("#4CAF50") // Green
            PaymentStatus.OVERDUE -> android.graphics.Color.parseColor("#F44336") // Red
            PaymentStatus.PENDING -> android.graphics.Color.parseColor("#FF9800") // Orange
            PaymentStatus.PARTIAL -> android.graphics.Color.parseColor("#2196F3") // Blue
            PaymentStatus.CANCELLED -> android.graphics.Color.parseColor("#9E9E9E") // Grey
            PaymentStatus.REFUNDED -> android.graphics.Color.parseColor("#9C27B0") // Purple
        }
    }
    
    fun formatCurrency(amount: Double): String {
        return String.format(Locale.getDefault(), "₹%.2f", amount)
    }
    
    fun formatDate(timestamp: Long): String {
        val date = Date(timestamp)
        val formatter = java.text.SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return formatter.format(date)
    }
}

