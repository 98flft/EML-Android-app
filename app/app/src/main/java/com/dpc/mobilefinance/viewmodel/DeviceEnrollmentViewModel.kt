package com.dpc.mobilefinance.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.dpc.mobilefinance.model.DeviceInfo
import com.dpc.mobilefinance.model.CustomerInfo
import com.dpc.mobilefinance.model.EnrollmentResponse
import com.dpc.mobilefinance.repository.DeviceRepository
import com.dpc.mobilefinance.service.AndroidManagementService
import com.dpc.mobilefinance.ui.EnrollmentResult
import kotlinx.coroutines.launch

class DeviceEnrollmentViewModel(application: Application) : AndroidViewModel(application) {
    
    private val androidManagementService = AndroidManagementService(application)
    private val deviceRepository = DeviceRepository(androidManagementService)
    
    private val _enrollmentResult = MutableLiveData<EnrollmentResult>()
    val enrollmentResult: LiveData<EnrollmentResult> = _enrollmentResult
    
    private val _qrCodeBitmap = MutableLiveData<Bitmap>()
    val qrCodeBitmap: LiveData<Bitmap> = _qrCodeBitmap
    
    private val _licenseKey = MutableLiveData<String>()
    val licenseKey: LiveData<String> = _licenseKey
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage
    
    init {
        androidManagementService.initialize()
    }
    
    fun enrollDevice(
        imei: String, 
        serialNumber: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                // Create device info
                val deviceInfo = DeviceInfo(
                    imei = imei,
                    serialNumber = serialNumber
                )
                
                // Create customer info
                val customerInfo = CustomerInfo(
                    name = customerName,
                    phone = customerPhone,
                    email = customerEmail
                )
                
                // Validate device information
                val validationResult = deviceRepository.validateDeviceInfo(imei, serialNumber)
                if (validationResult.isFailure) {
                    _errorMessage.value = "Invalid device information: ${validationResult.exceptionOrNull()?.message}"
                    _enrollmentResult.value = EnrollmentResult.Error(validationResult.exceptionOrNull()?.message ?: "Validation failed")
                    return@launch
                }
                
                // Enroll device
                val enrollmentResult = deviceRepository.enrollDevice(deviceInfo, customerInfo)
                
                if (enrollmentResult.isSuccess) {
                    val response = enrollmentResult.getOrNull()
                    if (response?.success == true) {
                        _enrollmentResult.value = EnrollmentResult.Success
                    } else {
                        _errorMessage.value = response?.message ?: "Enrollment failed"
                        _enrollmentResult.value = EnrollmentResult.Error(response?.message ?: "Enrollment failed")
                    }
                } else {
                    val exception = enrollmentResult.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Unknown error"
                    _enrollmentResult.value = EnrollmentResult.Error(exception?.message ?: "Unknown error")
                }
                
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unknown error"
                _enrollmentResult.value = EnrollmentResult.Error(e.message ?: "Unknown error")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun generateQRCode(imei: String, serialNumber: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val deviceInfo = DeviceInfo(
                    imei = imei,
                    serialNumber = serialNumber
                )
                
                val qrResult = deviceRepository.generateQRCode(deviceInfo)
                
                if (qrResult.isSuccess) {
                    val qrBitmap = qrResult.getOrNull()
                    if (qrBitmap != null) {
                        _qrCodeBitmap.value = qrBitmap
                    } else {
                        _errorMessage.value = "Failed to generate QR code"
                    }
                } else {
                    val exception = qrResult.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "QR code generation failed"
                }
                
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unknown error"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun generateLicenseKey(imei: String, serialNumber: String, customerName: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val deviceInfo = DeviceInfo(
                    imei = imei,
                    serialNumber = serialNumber
                )
                
                val customerInfo = CustomerInfo(
                    name = customerName,
                    phone = "",
                    email = null
                )
                
                val licenseResult = deviceRepository.generateLicenseKey(deviceInfo, customerInfo)
                
                if (licenseResult.isSuccess) {
                    val licenseKey = licenseResult.getOrNull()
                    if (licenseKey != null) {
                        _licenseKey.value = licenseKey
                    } else {
                        _errorMessage.value = "Failed to generate license key"
                    }
                } else {
                    val exception = licenseResult.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "License key generation failed"
                }
                
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unknown error"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun clearError() {
        _errorMessage.value = null
    }
}
