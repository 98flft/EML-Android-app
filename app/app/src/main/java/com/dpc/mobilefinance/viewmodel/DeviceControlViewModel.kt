package com.dpc.mobilefinance.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.repository.DeviceControlRepository
import com.dpc.mobilefinance.service.DeviceControlService
import kotlinx.coroutines.launch

class DeviceControlViewModel(application: Application) : AndroidViewModel(application) {
    
    private val deviceControlService = DeviceControlService(application)
    private val deviceControlRepository = DeviceControlRepository(deviceControlService)
    
    private val _deviceStatus = MutableLiveData<DeviceStatus>()
    val deviceStatus: LiveData<DeviceStatus> = _deviceStatus
    
    private val _isDeviceAdminActive = MutableLiveData<Boolean>()
    val isDeviceAdminActive: LiveData<Boolean> = _isDeviceAdminActive
    
    private val _pendingCommands = MutableLiveData<List<DeviceControlCommand>>()
    val pendingCommands: LiveData<List<DeviceControlCommand>> = _pendingCommands
    
    private val _deviceEvents = MutableLiveData<List<DeviceControlEvent>>()
    val deviceEvents: LiveData<List<DeviceControlEvent>> = _deviceEvents
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage
    
    private val _commandResult = MutableLiveData<CommandResult>()
    val commandResult: LiveData<CommandResult> = _commandResult
    
    init {
        loadDeviceStatus()
        checkDeviceAdminStatus()
    }
    
    fun loadDeviceStatus() {
        _deviceStatus.value = deviceControlRepository.getDeviceStatus()
    }
    
    fun checkDeviceAdminStatus() {
        _isDeviceAdminActive.value = deviceControlRepository.isDeviceAdminActive()
    }
    
    fun loadPendingCommands() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = deviceControlRepository.getPendingCommands()
                if (result.isSuccess) {
                    _pendingCommands.value = result.getOrNull() ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to load pending commands: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading pending commands: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadDeviceEvents(limit: Int = 50, offset: Int = 0) {
        viewModelScope.launch {
            try {
                val result = deviceControlRepository.getDeviceEvents(limit, offset)
                if (result.isSuccess) {
                    _deviceEvents.value = result.getOrNull() ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to load device events: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading device events: ${e.message}"
            }
        }
    }
    
    fun lockDevice(reason: String, message: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val lockScreenMessage = LockScreenMessage(
                    title = "Device Locked",
                    message = message ?: "Your device has been locked. Please contact support for assistance.",
                    contactInfo = "Contact Support: +91-XXXX-XXXX",
                    showPaymentButton = false,
                    backgroundColor = "#FF000000",
                    textColor = "#FFFFFFFF",
                    buttonColor = "#FF4CAF50"
                )
                
                val result = deviceControlRepository.lockDevice(reason, message, lockScreenMessage)
                
                if (result.isSuccess) {
                    val response = result.getOrNull()
                    _commandResult.value = CommandResult.Success("Device locked successfully")
                    loadDeviceStatus() // Refresh status
                } else {
                    val exception = result.exceptionOrNull()
                    _commandResult.value = CommandResult.Error(exception?.message ?: "Failed to lock device")
                }
            } catch (e: Exception) {
                _commandResult.value = CommandResult.Error("Error locking device: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun unlockDevice() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = deviceControlRepository.unlockDevice()
                
                if (result.isSuccess) {
                    _commandResult.value = CommandResult.Success("Device unlock requested")
                    loadDeviceStatus() // Refresh status
                } else {
                    val exception = result.exceptionOrNull()
                    _commandResult.value = CommandResult.Error(exception?.message ?: "Failed to unlock device")
                }
            } catch (e: Exception) {
                _commandResult.value = CommandResult.Error("Error unlocking device: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun wipeDevice(reason: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = deviceControlRepository.wipeDevice(reason)
                
                if (result.isSuccess) {
                    _commandResult.value = CommandResult.Success("Device wipe initiated")
                    loadDeviceStatus() // Refresh status
                } else {
                    val exception = result.exceptionOrNull()
                    _commandResult.value = CommandResult.Error(exception?.message ?: "Failed to wipe device")
                }
            } catch (e: Exception) {
                _commandResult.value = CommandResult.Error("Error wiping device: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun lockDeviceForOverduePayment(
        paymentAmount: Double,
        dueDate: Long,
        customerName: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = deviceControlRepository.lockDeviceForOverduePayment(
                    paymentAmount = paymentAmount,
                    dueDate = dueDate,
                    customerName = customerName
                )
                
                if (result.isSuccess) {
                    _commandResult.value = CommandResult.Success("Device locked due to overdue payment")
                    loadDeviceStatus() // Refresh status
                } else {
                    val exception = result.exceptionOrNull()
                    _commandResult.value = CommandResult.Error(exception?.message ?: "Failed to lock device for overdue payment")
                }
            } catch (e: Exception) {
                _commandResult.value = CommandResult.Error("Error locking device for overdue payment: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun unlockDeviceForPaymentMade(
        paymentAmount: Double,
        customerName: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = deviceControlRepository.unlockDeviceForPaymentMade(
                    paymentAmount = paymentAmount,
                    customerName = customerName
                )
                
                if (result.isSuccess) {
                    _commandResult.value = CommandResult.Success("Device unlocked - payment received")
                    loadDeviceStatus() // Refresh status
                } else {
                    val exception = result.exceptionOrNull()
                    _commandResult.value = CommandResult.Error(exception?.message ?: "Failed to unlock device after payment")
                }
            } catch (e: Exception) {
                _commandResult.value = CommandResult.Error("Error unlocking device after payment: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun syncDeviceStatus() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = deviceControlRepository.updateDeviceStatus()
                if (result.isSuccess) {
                    _commandResult.value = CommandResult.Success("Device status synced successfully")
                    loadDeviceStatus() // Refresh local status
                } else {
                    _errorMessage.value = "Failed to sync device status: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error syncing device status: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun refreshData() {
        loadDeviceStatus()
        checkDeviceAdminStatus()
        loadPendingCommands()
        loadDeviceEvents()
    }
    
    fun clearError() {
        _errorMessage.value = null
        _commandResult.value = null
    }
    
    fun getStatusColor(status: String): Int {
        return when (status.lowercase()) {
            "locked" -> android.graphics.Color.parseColor("#F44336") // Red
            "unlocked" -> android.graphics.Color.parseColor("#4CAF50") // Green
            "offline" -> android.graphics.Color.parseColor("#FF9800") // Orange
            else -> android.graphics.Color.parseColor("#9E9E9E") // Grey
        }
    }
    
    fun formatTimestamp(timestamp: Long): String {
        val date = java.util.Date(timestamp)
        val formatter = java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault())
        return formatter.format(date)
    }
}

sealed class CommandResult {
    data class Success(val message: String) : CommandResult()
    data class Error(val message: String) : CommandResult()
}

