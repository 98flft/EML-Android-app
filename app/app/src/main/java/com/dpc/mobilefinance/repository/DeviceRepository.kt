package com.dpc.mobilefinance.repository

import com.dpc.mobilefinance.api.ApiClient
import com.dpc.mobilefinance.api.ApiService
import com.dpc.mobilefinance.model.DeviceInfo
import com.dpc.mobilefinance.model.EnrollmentResponse
import com.dpc.mobilefinance.model.CustomerInfo
import com.dpc.mobilefinance.service.AndroidManagementService
import com.dpc.mobilefinance.util.QRCodeGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response

class DeviceRepository(
    private val androidManagementService: AndroidManagementService
) {
    
    private val apiService: ApiService = ApiClient.apiService
    
    suspend fun enrollDevice(
        deviceInfo: DeviceInfo,
        customerInfo: CustomerInfo
    ): Result<EnrollmentResponse> = withContext(Dispatchers.IO) {
        try {
            // Step 1: Authenticate with Android Management API
            val authResult = androidManagementService.authenticateWithGoogle()
            if (authResult == null) {
                return@withContext Result.failure(Exception("Failed to authenticate with Google"))
            }
            
            // Step 2: Setup Android Management service
            val setupSuccess = androidManagementService.setupAndroidManagement(authResult.idToken ?: "")
            if (!setupSuccess) {
                return@withContext Result.failure(Exception("Failed to setup Android Management service"))
            }
            
            // Step 3: Create enrollment using Android Management API
            val enrollmentResult = androidManagementService.enrollDevice(deviceInfo)
            if (!enrollmentResult.success) {
                return@withContext Result.failure(Exception(enrollmentResult.message ?: "Enrollment failed"))
            }
            
            // Step 4: Send device information to backend API
            val updatedDeviceInfo = deviceInfo.copy(
                customerName = customerInfo.name,
                customerPhone = customerInfo.phone,
                customerEmail = customerInfo.email,
                enrollmentToken = enrollmentResult.enrollmentToken
            )
            
            val apiResponse = apiService.enrollDevice("Bearer ${authResult.idToken}", updatedDeviceInfo)
            
            if (apiResponse.isSuccessful) {
                val response = apiResponse.body()
                if (response?.success == true) {
                    Result.success(response)
                } else {
                    Result.failure(Exception(response?.message ?: "API enrollment failed"))
                }
            } else {
                Result.failure(Exception("API call failed: ${apiResponse.code()}"))
            }
            
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun generateQRCode(
        deviceInfo: DeviceInfo,
        enrollmentToken: String? = null
    ): Result<android.graphics.Bitmap> = withContext(Dispatchers.IO) {
        try {
            val qrBitmap = QRCodeGenerator.generateEnrollmentQRCode(
                deviceInfo.imei,
                deviceInfo.serialNumber,
                enrollmentToken
            )
            
            if (qrBitmap != null) {
                Result.success(qrBitmap)
            } else {
                Result.failure(Exception("Failed to generate QR code"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun generateLicenseKey(
        deviceInfo: DeviceInfo,
        customerInfo: CustomerInfo
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val licenseKey = QRCodeGenerator.generateLicenseKey(
                deviceInfo.imei,
                deviceInfo.serialNumber,
                customerInfo.name
            )
            Result.success(licenseKey)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun validateDeviceInfo(
        imei: String,
        serialNumber: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            // Basic validation
            val isValidImei = validateIMEI(imei)
            val isValidSerial = validateSerialNumber(serialNumber)
            
            if (isValidImei && isValidSerial) {
                Result.success(true)
            } else {
                Result.failure(Exception("Invalid device information"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun validateIMEI(imei: String): Boolean {
        // IMEI should be 15 digits
        if (imei.length != 15) return false
        
        // Check if all characters are digits
        if (!imei.all { it.isDigit() }) return false
        
        // Luhn algorithm validation for IMEI
        return validateLuhnAlgorithm(imei)
    }
    
    private fun validateSerialNumber(serialNumber: String): Boolean {
        // Serial number should not be empty and should be reasonable length
        return serialNumber.isNotBlank() && serialNumber.length in 5..20
    }
    
    private fun validateLuhnAlgorithm(imei: String): Boolean {
        var sum = 0
        var alternate = false
        
        // Process digits from right to left
        for (i in imei.length - 1 downTo 0) {
            var digit = imei[i].digitToInt()
            
            if (alternate) {
                digit *= 2
                if (digit > 9) {
                    digit = digit / 10 + digit % 10
                }
            }
            
            sum += digit
            alternate = !alternate
        }
        
        return sum % 10 == 0
    }
    
    suspend fun getDeviceStatus(deviceId: String): Result<com.dpc.mobilefinance.api.DeviceStatusResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getDeviceStatus("Bearer token", deviceId)
            if (response.isSuccessful) {
                val deviceStatus = response.body()
                if (deviceStatus != null) {
                    Result.success(deviceStatus)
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
    
    suspend fun lockDevice(deviceId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.lockDevice("Bearer token", deviceId)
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
    
    suspend fun unlockDevice(deviceId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.unlockDevice("Bearer token", deviceId)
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
}

