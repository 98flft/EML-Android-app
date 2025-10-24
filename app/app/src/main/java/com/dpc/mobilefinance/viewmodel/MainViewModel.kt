package com.dpc.mobilefinance.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class MainViewModel : ViewModel() {
    
    private val _isDeviceAdminActive = MutableLiveData<Boolean>()
    val isDeviceAdminActive: LiveData<Boolean> = _isDeviceAdminActive
    
    private val _emiPaymentStatus = MutableLiveData<String>()
    val emiPaymentStatus: LiveData<String> = _emiPaymentStatus
    
    private val _deviceStatus = MutableLiveData<String>()
    val deviceStatus: LiveData<String> = _deviceStatus
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage
    
    init {
        // Initialize with default values
        _isDeviceAdminActive.value = false
        _emiPaymentStatus.value = "Unknown"
        _deviceStatus.value = "Unknown"
        _isLoading.value = false
    }
    
    fun updateDeviceAdminStatus(isActive: Boolean) {
        _isDeviceAdminActive.value = isActive
    }
    
    fun updateEmiPaymentStatus(status: String) {
        _emiPaymentStatus.value = status
    }
    
    fun updateDeviceStatus(status: String) {
        _deviceStatus.value = status
    }
    
    fun setLoading(loading: Boolean) {
        _isLoading.value = loading
    }
    
    fun setError(message: String) {
        _errorMessage.value = message
    }
    
    fun clearError() {
        _errorMessage.value = null
    }
}

