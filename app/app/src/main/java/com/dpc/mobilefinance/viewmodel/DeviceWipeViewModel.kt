package com.dpc.mobilefinance.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.repository.DeviceWipeRepository
import com.dpc.mobilefinance.service.DeviceWipeService
import kotlinx.coroutines.launch

class DeviceWipeViewModel(application: Application) : AndroidViewModel(application) {
    
    private val deviceWipeService = DeviceWipeService(application)
    private val deviceWipeRepository = DeviceWipeRepository(deviceWipeService)
    
    private val _pendingWipeCommands = MutableLiveData<List<DeviceWipeCommand>>()
    val pendingWipeCommands: LiveData<List<DeviceWipeCommand>> = _pendingWipeCommands
    
    private val _wipeHistory = MutableLiveData<List<WipeResult>>()
    val wipeHistory: LiveData<List<WipeResult>> = _wipeHistory
    
    private val _safetyCheck = MutableLiveData<WipeSafetyCheck>()
    val safetyCheck: LiveData<WipeSafetyCheck> = _safetyCheck
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage
    
    private val _wipeResult = MutableLiveData<WipeResult>()
    val wipeResult: LiveData<WipeResult> = _wipeResult
    
    private val _confirmationRequired = MutableLiveData<DeviceWipeCommand?>()
    val confirmationRequired: LiveData<DeviceWipeCommand?> = _confirmationRequired
    
    init {
        loadPendingWipeCommands()
        loadWipeHistory()
        performSafetyCheck()
    }
    
    fun loadPendingWipeCommands() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = deviceWipeRepository.getPendingWipeCommands()
                if (result.isSuccess) {
                    val commands = result.getOrNull() ?: emptyList()
                    _pendingWipeCommands.value = commands
                    
                    // Check if any command requires confirmation
                    val confirmationCommand = commands.find { it.status == WipeStatus.CONFIRMATION_REQUIRED }
                    _confirmationRequired.value = confirmationCommand
                } else {
                    _errorMessage.value = "Failed to load pending wipe commands: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading pending wipe commands: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadWipeHistory(limit: Int = 50, offset: Int = 0) {
        viewModelScope.launch {
            try {
                val result = deviceWipeRepository.getWipeHistory(limit, offset)
                if (result.isSuccess) {
                    _wipeHistory.value = result.getOrNull() ?: emptyList()
                } else {
                    _errorMessage.value = "Failed to load wipe history: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error loading wipe history: ${e.message}"
            }
        }
    }
    
    fun performSafetyCheck() {
        viewModelScope.launch {
            try {
                val result = deviceWipeRepository.getSafetyCheck()
                if (result.isSuccess) {
                    _safetyCheck.value = result.getOrNull()
                } else {
                    // Fallback to local safety check
                    _safetyCheck.value = deviceWipeRepository.performLocalSafetyCheck()
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error performing safety check: ${e.message}"
                // Fallback to local safety check
                _safetyCheck.value = deviceWipeRepository.performLocalSafetyCheck()
            }
        }
    }
    
    fun initiateWipe(
        wipeType: WipeType,
        reason: WipeReason,
        initiatedBy: String,
        customMessage: String? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = deviceWipeRepository.initiateWipe(
                    wipeType = wipeType,
                    reason = reason,
                    initiatedBy = initiatedBy,
                    customMessage = customMessage
                )
                
                if (result.isSuccess) {
                    val command = result.getOrNull()
                    if (command != null) {
                        _confirmationRequired.value = command
                        _errorMessage.value = "Wipe command initiated. Confirmation required."
                    }
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Failed to initiate wipe command"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error initiating wipe: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun confirmWipeCommand(
        commandId: String,
        confirmationCode: String,
        confirmedBy: String,
        additionalNotes: String? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = deviceWipeRepository.confirmWipeCommand(
                    commandId = commandId,
                    confirmationCode = confirmationCode,
                    confirmedBy = confirmedBy,
                    additionalNotes = additionalNotes
                )
                
                if (result.isSuccess) {
                    _errorMessage.value = "Wipe command confirmed. Execution will begin shortly."
                    // Clear confirmation requirement
                    _confirmationRequired.value = null
                    // Reload pending commands
                    loadPendingWipeCommands()
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Failed to confirm wipe command"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error confirming wipe: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun executeWipeCommand(
        wipeCommand: DeviceWipeCommand,
        confirmationCode: String? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = deviceWipeRepository.executeWipeCommand(wipeCommand, confirmationCode)
                
                if (result.isSuccess) {
                    val wipeResult = result.getOrNull()
                    if (wipeResult != null) {
                        _wipeResult.value = wipeResult
                        
                        if (wipeResult.status == WipeStatus.COMPLETED) {
                            _errorMessage.value = "Device wipe completed successfully"
                        } else if (wipeResult.status == WipeStatus.FAILED) {
                            _errorMessage.value = "Device wipe failed: ${wipeResult.errorDetails}"
                        }
                        
                        // Reload data
                        loadPendingWipeCommands()
                        loadWipeHistory()
                    }
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Failed to execute wipe command"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error executing wipe: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun sendEmergencyWipeRequest(
        reason: WipeReason,
        emergencyCode: String,
        contactInfo: String,
        location: String? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = deviceWipeRepository.sendEmergencyWipeRequest(
                    reason = reason,
                    emergencyCode = emergencyCode,
                    contactInfo = contactInfo,
                    location = location
                )
                
                if (result.isSuccess) {
                    _errorMessage.value = "Emergency wipe request sent successfully"
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Failed to send emergency wipe request"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error sending emergency wipe request: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun cancelWipeCommand(
        commandId: String,
        reason: String,
        cancelledBy: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = deviceWipeRepository.cancelWipeCommand(
                    commandId = commandId,
                    reason = reason,
                    cancelledBy = cancelledBy
                )
                
                if (result.isSuccess) {
                    _errorMessage.value = "Wipe command cancelled successfully"
                    // Clear confirmation requirement
                    _confirmationRequired.value = null
                    // Reload pending commands
                    loadPendingWipeCommands()
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Failed to cancel wipe command"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error cancelling wipe: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun refreshData() {
        loadPendingWipeCommands()
        loadWipeHistory()
        performSafetyCheck()
    }
    
    fun clearError() {
        _errorMessage.value = null
        _wipeResult.value = null
    }
    
    fun clearConfirmationRequirement() {
        _confirmationRequired.value = null
    }
    
    fun isDeviceAdminActive(): Boolean {
        return deviceWipeRepository.isDeviceAdminActive()
    }
    
    fun getDeviceId(): String {
        return deviceWipeRepository.getDeviceId()
    }
    
    fun generateConfirmationCode(): String {
        return deviceWipeRepository.generateConfirmationCode()
    }
    
    fun formatWipeType(wipeType: WipeType): String {
        return deviceWipeRepository.formatWipeType(wipeType)
    }
    
    fun formatWipeReason(reason: WipeReason): String {
        return deviceWipeRepository.formatWipeReason(reason)
    }
    
    fun formatWipeStatus(status: WipeStatus): String {
        return deviceWipeRepository.formatWipeStatus(status)
    }
    
    fun getStatusColor(status: WipeStatus): Int {
        return when (status) {
            WipeStatus.COMPLETED -> android.graphics.Color.parseColor("#4CAF50") // Green
            WipeStatus.FAILED -> android.graphics.Color.parseColor("#F44336") // Red
            WipeStatus.IN_PROGRESS -> android.graphics.Color.parseColor("#FF9800") // Orange
            WipeStatus.PENDING -> android.graphics.Color.parseColor("#2196F3") // Blue
            WipeStatus.CONFIRMATION_REQUIRED -> android.graphics.Color.parseColor("#9C27B0") // Purple
            WipeStatus.CANCELLED -> android.graphics.Color.parseColor("#9E9E9E") // Grey
            else -> android.graphics.Color.parseColor("#9E9E9E") // Grey
        }
    }
    
    fun formatTimestamp(timestamp: Long): String {
        val date = java.util.Date(timestamp)
        val formatter = java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault())
        return formatter.format(date)
    }
}

