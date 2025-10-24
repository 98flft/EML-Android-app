package com.dpc.mobilefinance.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.repository.EmiRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class EmiViewModel(application: Application) : AndroidViewModel(application) {
    
    private val emiRepository = EmiRepository()
    
    private val _emiSchedule = MutableLiveData<EmiSchedule?>()
    val emiSchedule: LiveData<EmiSchedule?> = _emiSchedule
    
    private val _emiPayments = MutableLiveData<List<EmiPayment>>()
    val emiPayments: LiveData<List<EmiPayment>> = _emiPayments
    
    private val _emiSummary = MutableLiveData<EmiSummary?>()
    val emiSummary: LiveData<EmiSummary?> = _emiSummary
    
    private val _overduePayments = MutableLiveData<List<EmiPayment>>()
    val overduePayments: LiveData<List<EmiPayment>> = _overduePayments
    
    private val _paymentReminders = MutableLiveData<List<PaymentReminder>>()
    val paymentReminders: LiveData<List<PaymentReminder>> = _paymentReminders
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage
    
    private val _paymentUpdateResult = MutableLiveData<PaymentUpdateResult>()
    val paymentUpdateResult: LiveData<PaymentUpdateResult> = _paymentUpdateResult
    
    private var currentDeviceId: String? = null
    
    fun loadEmiData(deviceId: String) {
        currentDeviceId = deviceId
        loadEmiSchedule(deviceId)
        loadEmiPayments(deviceId)
        loadEmiSummary(deviceId)
        loadOverduePayments(deviceId)
        loadPaymentReminders(deviceId)
    }
    
    private fun loadEmiSchedule(deviceId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = emiRepository.getEmiSchedule(deviceId)
                if (result.isSuccess) {
                    _emiSchedule.value = result.getOrNull()
                } else {
                    _errorMessage.value = "Failed to load EMI schedule: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading EMI schedule: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    private fun loadEmiPayments(deviceId: String) {
        viewModelScope.launch {
            try {
                val result = emiRepository.getEmiPayments(deviceId)
                if (result.isSuccess) {
                    _emiPayments.value = result.getOrNull() ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to load EMI payments: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading EMI payments: ${e.message}"
            }
        }
    }
    
    private fun loadEmiSummary(deviceId: String) {
        viewModelScope.launch {
            try {
                val result = emiRepository.getEmiSummary(deviceId)
                if (result.isSuccess) {
                    _emiSummary.value = result.getOrNull()
                } else {
                    _errorMessage.value = "Failed to load EMI summary: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading EMI summary: ${e.message}"
            }
        }
    }
    
    private fun loadOverduePayments(deviceId: String) {
        viewModelScope.launch {
            try {
                val result = emiRepository.getOverduePayments(deviceId)
                if (result.isSuccess) {
                    _overduePayments.value = result.getOrNull() ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to load overdue payments: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading overdue payments: ${e.message}"
            }
        }
    }
    
    private fun loadPaymentReminders(deviceId: String) {
        viewModelScope.launch {
            try {
                val result = emiRepository.getPaymentReminders(deviceId)
                if (result.isSuccess) {
                    _paymentReminders.value = result.getOrNull() ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to load payment reminders: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading payment reminders: ${e.message}"
            }
        }
    }
    
    fun markPaymentAsPaid(
        paymentId: String,
        amount: Double,
        paymentMethod: String,
        transactionId: String? = null,
        notes: String? = null
    ) {
        val deviceId = currentDeviceId ?: return
        
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = emiRepository.markPaymentAsPaid(
                    paymentId = paymentId,
                    deviceId = deviceId,
                    amount = amount,
                    paymentMethod = paymentMethod,
                    transactionId = transactionId,
                    notes = notes
                )
                
                if (result.isSuccess) {
                    _paymentUpdateResult.value = PaymentUpdateResult.Success("Payment marked as paid successfully")
                    // Refresh data after successful update
                    loadEmiData(deviceId)
                } else {
                    _paymentUpdateResult.value = PaymentUpdateResult.Error(
                        result.exceptionOrNull()?.message ?: "Failed to update payment status"
                    )
                }
            } catch (e: Exception) {
                _paymentUpdateResult.value = PaymentUpdateResult.Error("Error updating payment: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun markPaymentAsOverdue(paymentId: String) {
        val deviceId = currentDeviceId ?: return
        
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = emiRepository.markPaymentAsOverdue(paymentId, deviceId)
                
                if (result.isSuccess) {
                    _paymentUpdateResult.value = PaymentUpdateResult.Success("Payment marked as overdue")
                    // Refresh data after successful update
                    loadEmiData(deviceId)
                } else {
                    _paymentUpdateResult.value = PaymentUpdateResult.Error(
                        result.exceptionOrNull()?.message ?: "Failed to update payment status"
                    )
                }
            } catch (e: Exception) {
                _paymentUpdateResult.value = PaymentUpdateResult.Error("Error updating payment: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun syncPaymentData() {
        val deviceId = currentDeviceId ?: return
        
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val lastSyncTime = System.currentTimeMillis() - (24 * 60 * 60 * 1000) // 24 hours ago
                val result = emiRepository.syncPaymentData(deviceId, lastSyncTime)
                
                if (result.isSuccess) {
                    val syncResponse = result.getOrNull()
                    if (syncResponse?.success == true) {
                        _paymentUpdateResult.value = PaymentUpdateResult.Success("Payment data synced successfully")
                        // Refresh data after successful sync
                        loadEmiData(deviceId)
                    } else {
                        _paymentUpdateResult.value = PaymentUpdateResult.Error("Sync failed")
                    }
                } else {
                    _paymentUpdateResult.value = PaymentUpdateResult.Error(
                        result.exceptionOrNull()?.message ?: "Failed to sync payment data"
                    )
                }
            } catch (e: Exception) {
                _paymentUpdateResult.value = PaymentUpdateResult.Error("Error syncing data: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun sendPaymentReminder(paymentId: String, reminderType: ReminderType) {
        val deviceId = currentDeviceId ?: return
        
        viewModelScope.launch {
            try {
                val title = when (reminderType) {
                    ReminderType.DUE_SOON -> "Payment Due Soon"
                    ReminderType.DUE_TODAY -> "Payment Due Today"
                    ReminderType.OVERDUE -> "Payment Overdue"
                    ReminderType.SEVERE_OVERDUE -> "Payment Severely Overdue"
                }
                
                val message = when (reminderType) {
                    ReminderType.DUE_SOON -> "Your EMI payment is due in 3 days. Please make the payment to avoid late fees."
                    ReminderType.DUE_TODAY -> "Your EMI payment is due today. Please make the payment immediately."
                    ReminderType.OVERDUE -> "Your EMI payment is overdue. Please make the payment as soon as possible."
                    ReminderType.SEVERE_OVERDUE -> "Your EMI payment is severely overdue. Please contact us immediately."
                }
                
                val result = emiRepository.sendPaymentNotification(
                    deviceId = deviceId,
                    customerId = "", // TODO: Get from current user
                    type = "payment_reminder",
                    title = title,
                    message = message
                )
                
                if (result.isSuccess) {
                    _paymentUpdateResult.value = PaymentUpdateResult.Success("Payment reminder sent successfully")
                } else {
                    _paymentUpdateResult.value = PaymentUpdateResult.Error(
                        result.exceptionOrNull()?.message ?: "Failed to send reminder"
                    )
                }
            } catch (e: Exception) {
                _paymentUpdateResult.value = PaymentUpdateResult.Error("Error sending reminder: ${e.message}")
            }
        }
    }
    
    fun refreshData() {
        currentDeviceId?.let { deviceId ->
            loadEmiData(deviceId)
        }
    }
    
    fun clearError() {
        _errorMessage.value = null
        _paymentUpdateResult.value = null
    }
    
    fun getPaymentStatusColor(status: PaymentStatus): Int {
        return emiRepository.getPaymentStatusColor(status)
    }
    
    fun formatCurrency(amount: Double): String {
        return emiRepository.formatCurrency(amount)
    }
    
    fun formatDate(timestamp: Long): String {
        return emiRepository.formatDate(timestamp)
    }
    
    fun calculateOverdueDays(dueDate: Long): Int {
        return emiRepository.calculateOverdueDays(dueDate)
    }
}

sealed class PaymentUpdateResult {
    data class Success(val message: String) : PaymentUpdateResult()
    data class Error(val message: String) : PaymentUpdateResult()
}

