package com.dpc.mobilefinance.repository

import android.content.Context
import com.dpc.mobilefinance.api.ApiClient
import com.dpc.mobilefinance.api.AuthApiService
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.security.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AuthRepository(private val context: Context) {
    
    private val apiClient = ApiClient.getInstance(context)
    private val authApiService: AuthApiService = apiClient.authApiService
    private val tokenManager = TokenManager.getInstance(context)
    
    suspend fun login(
        username: String,
        password: String,
        rememberMe: Boolean = false
    ): Result<AuthData> = withContext(Dispatchers.IO) {
        try {
            val deviceId = tokenManager.getDeviceId()
            val deviceModel = tokenManager.getDeviceModel()
            val osVersion = tokenManager.getOSVersion()
            val appVersion = tokenManager.getAppVersion()
            
            val loginRequest = LoginRequest(
                username = username,
                password = password,
                deviceId = deviceId,
                deviceModel = deviceModel,
                osVersion = osVersion,
                appVersion = appVersion,
                fcmToken = null, // Will be set separately
                rememberMe = rememberMe
            )
            
            val response = authApiService.login(loginRequest)
            
            if (response.isSuccessful) {
                val loginResponse = response.body()
                if (loginResponse?.success == true && loginResponse.data != null) {
                    // Save auth data
                    val saveResult = tokenManager.saveAuthData(loginResponse.data)
                    if (saveResult.isSuccess) {
                        tokenManager.setRememberMe(rememberMe)
                        Result.success(loginResponse.data)
                    } else {
                        Result.failure(saveResult.exceptionOrNull() ?: Exception("Failed to save auth data"))
                    }
                } else {
                    Result.failure(Exception(loginResponse?.error ?: "Login failed"))
                }
            } else {
                Result.failure(Exception("Login failed with code: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun refreshToken(): Result<TokenData> = withContext(Dispatchers.IO) {
        try {
            val refreshToken = tokenManager.getRefreshToken()
            val deviceId = tokenManager.getDeviceId()
            
            if (refreshToken != null) {
                val refreshRequest = RefreshTokenRequest(
                    refreshToken = refreshToken,
                    deviceId = deviceId
                )
                
                val response = authApiService.refreshToken(refreshRequest)
                
                if (response.isSuccessful) {
                    val refreshResponse = response.body()
                    if (refreshResponse?.success == true && refreshResponse.data != null) {
                        // Save new token data
                        val saveResult = tokenManager.saveTokenData(refreshResponse.data)
                        if (saveResult.isSuccess) {
                            Result.success(refreshResponse.data)
                        } else {
                            Result.failure(saveResult.exceptionOrNull() ?: Exception("Failed to save refreshed token"))
                        }
                    } else {
                        Result.failure(Exception(refreshResponse?.error ?: "Token refresh failed"))
                    }
                } else {
                    Result.failure(Exception("Token refresh failed with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("No refresh token available"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun logout(logoutAllDevices: Boolean = false): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val deviceId = tokenManager.getDeviceId()
                val logoutRequest = LogoutRequest(
                    deviceId = deviceId,
                    logoutAllDevices = logoutAllDevices
                )
                
                val response = authApiService.logout(token, logoutRequest)
                
                if (response.isSuccessful) {
                    val logoutResponse = response.body()
                    if (logoutResponse?.success == true) {
                        // Clear local auth data
                        val clearResult = tokenManager.clearAuthData()
                        if (clearResult.isSuccess) {
                            Result.success(true)
                        } else {
                            Result.failure(clearResult.exceptionOrNull() ?: Exception("Failed to clear local auth data"))
                        }
                    } else {
                        Result.failure(Exception(logoutResponse?.error ?: "Logout failed"))
                    }
                } else {
                    Result.failure(Exception("Logout failed with code: ${response.code()}"))
                }
            } else {
                // No token, just clear local data
                val clearResult = tokenManager.clearAuthData()
                if (clearResult.isSuccess) {
                    Result.success(true)
                } else {
                    Result.failure(clearResult.exceptionOrNull() ?: Exception("Failed to clear local auth data"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val changePasswordRequest = ChangePasswordRequest(
                    currentPassword = currentPassword,
                    newPassword = newPassword,
                    confirmPassword = confirmPassword
                )
                
                val response = authApiService.changePassword(token, changePasswordRequest)
                
                if (response.isSuccessful) {
                    val changePasswordResponse = response.body()
                    if (changePasswordResponse?.success == true) {
                        Result.success(true)
                    } else {
                        Result.failure(Exception(changePasswordResponse?.error ?: "Password change failed"))
                    }
                } else {
                    Result.failure(Exception("Password change failed with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun forgotPassword(
        username: String,
        email: String? = null,
        phone: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val forgotPasswordRequest = ForgotPasswordRequest(
                username = username,
                email = email,
                phone = phone
            )
            
            val response = authApiService.forgotPassword(forgotPasswordRequest)
            
            if (response.isSuccessful) {
                val forgotPasswordResponse = response.body()
                if (forgotPasswordResponse?.success == true) {
                    Result.success(forgotPasswordResponse.message)
                } else {
                    Result.failure(Exception(forgotPasswordResponse?.error ?: "Forgot password failed"))
                }
            } else {
                Result.failure(Exception("Forgot password failed with code: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun resetPassword(
        resetToken: String,
        newPassword: String,
        confirmPassword: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val resetPasswordRequest = ResetPasswordRequest(
                resetToken = resetToken,
                newPassword = newPassword,
                confirmPassword = confirmPassword
            )
            
            val response = authApiService.resetPassword(resetPasswordRequest)
            
            if (response.isSuccessful) {
                val resetPasswordResponse = response.body()
                if (resetPasswordResponse?.success == true) {
                    Result.success(true)
                } else {
                    Result.failure(Exception(resetPasswordResponse?.error ?: "Password reset failed"))
                }
            } else {
                Result.failure(Exception("Password reset failed with code: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun verifyAccount(verificationToken: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val deviceId = tokenManager.getDeviceId()
            val verifyAccountRequest = VerifyAccountRequest(
                verificationToken = verificationToken,
                deviceId = deviceId
            )
            
            val response = authApiService.verifyAccount(verifyAccountRequest)
            
            if (response.isSuccessful) {
                val verifyAccountResponse = response.body()
                if (verifyAccountResponse?.success == true) {
                    Result.success(true)
                } else {
                    Result.failure(Exception(verifyAccountResponse?.error ?: "Account verification failed"))
                }
            } else {
                Result.failure(Exception("Account verification failed with code: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getProfile(): Result<UserData> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val response = authApiService.getProfile(token)
                
                if (response.isSuccessful) {
                    val profileResponse = response.body()
                    if (profileResponse?.success == true && profileResponse.data != null) {
                        Result.success(profileResponse.data)
                    } else {
                        Result.failure(Exception(profileResponse?.error ?: "Failed to get profile"))
                    }
                } else {
                    Result.failure(Exception("Failed to get profile with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateProfile(
        firstName: String? = null,
        lastName: String? = null,
        email: String? = null,
        phone: String? = null,
        preferences: UserPreferences? = null
    ): Result<UserData> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val updateProfileRequest = UpdateProfileRequest(
                    firstName = firstName,
                    lastName = lastName,
                    email = email,
                    phone = phone,
                    preferences = preferences
                )
                
                val response = authApiService.updateProfile(token, updateProfileRequest)
                
                if (response.isSuccessful) {
                    val updateProfileResponse = response.body()
                    if (updateProfileResponse?.success == true && updateProfileResponse.data != null) {
                        Result.success(updateProfileResponse.data)
                    } else {
                        Result.failure(Exception(updateProfileResponse?.error ?: "Profile update failed"))
                    }
                } else {
                    Result.failure(Exception("Profile update failed with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getActiveSessions(): Result<List<SessionInfo>> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val response = authApiService.getActiveSessions(token)
                
                if (response.isSuccessful) {
                    val sessions = response.body()
                    if (sessions != null) {
                        Result.success(sessions)
                    } else {
                        Result.failure(Exception("Failed to get active sessions"))
                    }
                } else {
                    Result.failure(Exception("Failed to get active sessions with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun terminateSession(sessionId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val response = authApiService.terminateSession(token, sessionId)
                
                if (response.isSuccessful) {
                    val result = response.body()
                    if (result?.success == true) {
                        Result.success(true)
                    } else {
                        Result.failure(Exception("Failed to terminate session"))
                    }
                } else {
                    Result.failure(Exception("Failed to terminate session with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun terminateAllSessions(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val response = authApiService.terminateAllSessions(token)
                
                if (response.isSuccessful) {
                    val result = response.body()
                    if (result?.success == true) {
                        Result.success(true)
                    } else {
                        Result.failure(Exception("Failed to terminate all sessions"))
                    }
                } else {
                    Result.failure(Exception("Failed to terminate all sessions with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun registerDevice(
        deviceName: String,
        fcmToken: String? = null,
        isTrusted: Boolean = false
    ): Result<DeviceAuthInfo> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val deviceId = tokenManager.getDeviceId()
                val deviceModel = tokenManager.getDeviceModel()
                val osVersion = tokenManager.getOSVersion()
                val appVersion = tokenManager.getAppVersion()
                
                val deviceRequest = DeviceRegistrationRequest(
                    deviceId = deviceId,
                    deviceName = deviceName,
                    deviceModel = deviceModel,
                    osVersion = osVersion,
                    appVersion = appVersion,
                    fcmToken = fcmToken,
                    isTrusted = isTrusted
                )
                
                val response = authApiService.registerDevice(token, deviceRequest)
                
                if (response.isSuccessful) {
                    val deviceResponse = response.body()
                    if (deviceResponse?.success == true && deviceResponse.data != null) {
                        Result.success(deviceResponse.data)
                    } else {
                        Result.failure(Exception(deviceResponse?.error ?: "Device registration failed"))
                    }
                } else {
                    Result.failure(Exception("Device registration failed with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getRegisteredDevices(): Result<List<DeviceAuthInfo>> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val response = authApiService.getRegisteredDevices(token)
                
                if (response.isSuccessful) {
                    val devices = response.body()
                    if (devices != null) {
                        Result.success(devices)
                    } else {
                        Result.failure(Exception("Failed to get registered devices"))
                    }
                } else {
                    Result.failure(Exception("Failed to get registered devices with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun unregisterDevice(deviceId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val response = authApiService.unregisterDevice(token, deviceId)
                
                if (response.isSuccessful) {
                    val result = response.body()
                    if (result?.success == true) {
                        Result.success(true)
                    } else {
                        Result.failure(Exception("Failed to unregister device"))
                    }
                } else {
                    Result.failure(Exception("Failed to unregister device with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun trustDevice(deviceId: String, isTrusted: Boolean, reason: String? = null): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val trustRequest = DeviceTrustRequest(
                    deviceId = deviceId,
                    isTrusted = isTrusted,
                    trustReason = reason
                )
                
                val response = authApiService.trustDevice(token, trustRequest)
                
                if (response.isSuccessful) {
                    val result = response.body()
                    if (result?.success == true) {
                        Result.success(true)
                    } else {
                        Result.failure(Exception("Failed to update device trust"))
                    }
                } else {
                    Result.failure(Exception("Failed to update device trust with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun validateToken(): Result<TokenValidationData> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val response = authApiService.validateToken(token)
                
                if (response.isSuccessful) {
                    val validationResponse = response.body()
                    if (validationResponse?.success == true && validationResponse.data != null) {
                        Result.success(validationResponse.data)
                    } else {
                        Result.failure(Exception(validationResponse?.error ?: "Token validation failed"))
                    }
                } else {
                    Result.failure(Exception("Token validation failed with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getPermissions(): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val response = authApiService.getPermissions(token)
                
                if (response.isSuccessful) {
                    val permissions = response.body()
                    if (permissions != null) {
                        Result.success(permissions)
                    } else {
                        Result.failure(Exception("Failed to get permissions"))
                    }
                } else {
                    Result.failure(Exception("Failed to get permissions with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getRoles(): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val token = tokenManager.getAuthorizationHeader()
            if (token != null) {
                val response = authApiService.getRoles(token)
                
                if (response.isSuccessful) {
                    val roles = response.body()
                    if (roles != null) {
                        Result.success(roles)
                    } else {
                        Result.failure(Exception("Failed to get roles"))
                    }
                } else {
                    Result.failure(Exception("Failed to get roles with code: ${response.code()}"))
                }
            } else {
                Result.failure(Exception("Not authenticated"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun isLoggedIn(): Boolean {
        return tokenManager.isLoggedIn()
    }
    
    fun canRefreshToken(): Boolean {
        return tokenManager.canRefreshToken()
    }
    
    fun shouldRefreshToken(): Boolean {
        return tokenManager.shouldRefreshToken()
    }
    
    fun getTokenInfo(): Map<String, Any> {
        return tokenManager.getTokenInfo()
    }
    
    fun getUserId(): String? {
        return tokenManager.getUserId()
    }
    
    fun getUserRole(): String? {
        return tokenManager.getUserRole()
    }
    
    fun hasPermission(permission: String): Boolean {
        return tokenManager.hasPermission(permission)
    }
    
    fun hasRole(role: String): Boolean {
        return tokenManager.hasRole(role)
    }
    
    fun getDeviceInfo(): Map<String, String> {
        return tokenManager.getDeviceInfo()
    }
    
    fun getNetworkInfo(): Map<String, String> {
        return apiClient.getNetworkInfo()
    }
}

