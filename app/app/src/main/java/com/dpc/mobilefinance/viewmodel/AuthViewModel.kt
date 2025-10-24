package com.dpc.mobilefinance.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.dpc.mobilefinance.model.*
import com.dpc.mobilefinance.repository.AuthRepository
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    
    private val authRepository = AuthRepository(application)
    
    private val _isLoggedIn = MutableLiveData<Boolean>()
    val isLoggedIn: LiveData<Boolean> = _isLoggedIn
    
    private val _userData = MutableLiveData<UserData?>()
    val userData: LiveData<UserData?> = _userData
    
    private val _tokenInfo = MutableLiveData<Map<String, Any>>()
    val tokenInfo: LiveData<Map<String, Any>> = _tokenInfo
    
    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading
    
    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage
    
    private val _loginResult = MutableLiveData<Result<AuthData>?>()
    val loginResult: LiveData<Result<AuthData>?> = _loginResult
    
    private val _logoutResult = MutableLiveData<Result<Boolean>?>()
    val logoutResult: LiveData<Result<Boolean>?> = _logoutResult
    
    private val _profileResult = MutableLiveData<Result<UserData>?>()
    val profileResult: LiveData<Result<UserData>?> = _profileResult
    
    private val _activeSessions = MutableLiveData<List<SessionInfo>>()
    val activeSessions: LiveData<List<SessionInfo>> = _activeSessions
    
    private val _registeredDevices = MutableLiveData<List<DeviceAuthInfo>>()
    val registeredDevices: LiveData<List<DeviceAuthInfo>> = _registeredDevices
    
    init {
        checkAuthStatus()
    }
    
    fun checkAuthStatus() {
        _isLoggedIn.value = authRepository.isLoggedIn()
        _tokenInfo.value = authRepository.getTokenInfo()
        
        if (_isLoggedIn.value == true) {
            loadProfile()
        }
    }
    
    fun login(username: String, password: String, rememberMe: Boolean = false) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = authRepository.login(username, password, rememberMe)
                _loginResult.value = result
                
                if (result.isSuccess) {
                    val authData = result.getOrNull()
                    if (authData != null) {
                        _isLoggedIn.value = true
                        _userData.value = authData.user
                        _tokenInfo.value = authRepository.getTokenInfo()
                        _errorMessage.value = "Login successful"
                    }
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Login failed"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Login error: ${e.message}"
                _loginResult.value = Result.failure(e)
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun logout(logoutAllDevices: Boolean = false) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = authRepository.logout(logoutAllDevices)
                _logoutResult.value = result
                
                if (result.isSuccess) {
                    _isLoggedIn.value = false
                    _userData.value = null
                    _tokenInfo.value = authRepository.getTokenInfo()
                    _errorMessage.value = "Logout successful"
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Logout failed"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Logout error: ${e.message}"
                _logoutResult.value = Result.failure(e)
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun refreshToken() {
        viewModelScope.launch {
            try {
                val result = authRepository.refreshToken()
                if (result.isSuccess) {
                    _tokenInfo.value = authRepository.getTokenInfo()
                    _errorMessage.value = "Token refreshed successfully"
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = "Token refresh failed: ${exception?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Token refresh error: ${e.message}"
            }
        }
    }
    
    fun changePassword(currentPassword: String, newPassword: String, confirmPassword: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = authRepository.changePassword(currentPassword, newPassword, confirmPassword)
                if (result.isSuccess) {
                    _errorMessage.value = "Password changed successfully"
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Password change failed"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Password change error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun forgotPassword(username: String, email: String? = null, phone: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = authRepository.forgotPassword(username, email, phone)
                if (result.isSuccess) {
                    val message = result.getOrNull()
                    _errorMessage.value = message ?: "Password reset instructions sent"
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Password reset failed"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Password reset error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun resetPassword(resetToken: String, newPassword: String, confirmPassword: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = authRepository.resetPassword(resetToken, newPassword, confirmPassword)
                if (result.isSuccess) {
                    _errorMessage.value = "Password reset successfully"
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Password reset failed"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Password reset error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun verifyAccount(verificationToken: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = authRepository.verifyAccount(verificationToken)
                if (result.isSuccess) {
                    _errorMessage.value = "Account verified successfully"
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Account verification failed"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Account verification error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadProfile() {
        viewModelScope.launch {
            try {
                val result = authRepository.getProfile()
                _profileResult.value = result
                
                if (result.isSuccess) {
                    _userData.value = result.getOrNull()
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = "Failed to load profile: ${exception?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Profile load error: ${e.message}"
                _profileResult.value = Result.failure(e)
            }
        }
    }
    
    fun updateProfile(
        firstName: String? = null,
        lastName: String? = null,
        email: String? = null,
        phone: String? = null,
        preferences: UserPreferences? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                val result = authRepository.updateProfile(firstName, lastName, email, phone, preferences)
                if (result.isSuccess) {
                    _userData.value = result.getOrNull()
                    _errorMessage.value = "Profile updated successfully"
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Profile update failed"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Profile update error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadActiveSessions() {
        viewModelScope.launch {
            try {
                val result = authRepository.getActiveSessions()
                if (result.isSuccess) {
                    _activeSessions.value = result.getOrNull() ?: emptyList()
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = "Failed to load active sessions: ${exception?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Active sessions load error: ${e.message}"
            }
        }
    }
    
    fun terminateSession(sessionId: String) {
        viewModelScope.launch {
            try {
                val result = authRepository.terminateSession(sessionId)
                if (result.isSuccess) {
                    _errorMessage.value = "Session terminated successfully"
                    loadActiveSessions() // Reload sessions
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Failed to terminate session"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Session termination error: ${e.message}"
            }
        }
    }
    
    fun terminateAllSessions() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = authRepository.terminateAllSessions()
                if (result.isSuccess) {
                    _errorMessage.value = "All sessions terminated successfully"
                    loadActiveSessions() // Reload sessions
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Failed to terminate all sessions"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Session termination error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadRegisteredDevices() {
        viewModelScope.launch {
            try {
                val result = authRepository.getRegisteredDevices()
                if (result.isSuccess) {
                    _registeredDevices.value = result.getOrNull() ?: emptyList()
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = "Failed to load registered devices: ${exception?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Registered devices load error: ${e.message}"
            }
        }
    }
    
    fun registerDevice(deviceName: String, fcmToken: String? = null, isTrusted: Boolean = false) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = authRepository.registerDevice(deviceName, fcmToken, isTrusted)
                if (result.isSuccess) {
                    _errorMessage.value = "Device registered successfully"
                    loadRegisteredDevices() // Reload devices
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Device registration failed"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Device registration error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun unregisterDevice(deviceId: String) {
        viewModelScope.launch {
            try {
                val result = authRepository.unregisterDevice(deviceId)
                if (result.isSuccess) {
                    _errorMessage.value = "Device unregistered successfully"
                    loadRegisteredDevices() // Reload devices
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Failed to unregister device"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Device unregistration error: ${e.message}"
            }
        }
    }
    
    fun trustDevice(deviceId: String, isTrusted: Boolean, reason: String? = null) {
        viewModelScope.launch {
            try {
                val result = authRepository.trustDevice(deviceId, isTrusted, reason)
                if (result.isSuccess) {
                    _errorMessage.value = "Device trust updated successfully"
                    loadRegisteredDevices() // Reload devices
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = exception?.message ?: "Failed to update device trust"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Device trust update error: ${e.message}"
            }
        }
    }
    
    fun validateToken() {
        viewModelScope.launch {
            try {
                val result = authRepository.validateToken()
                if (result.isSuccess) {
                    val validationData = result.getOrNull()
                    if (validationData != null) {
                        _errorMessage.value = "Token is valid"
                    }
                } else {
                    val exception = result.exceptionOrNull()
                    _errorMessage.value = "Token validation failed: ${exception?.message}"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Token validation error: ${e.message}"
            }
        }
    }
    
    fun clearError() {
        _errorMessage.value = null
        _loginResult.value = null
        _logoutResult.value = null
        _profileResult.value = null
    }
    
    fun refreshData() {
        checkAuthStatus()
        if (_isLoggedIn.value == true) {
            loadProfile()
            loadActiveSessions()
            loadRegisteredDevices()
        }
    }
    
    fun getUserId(): String? {
        return authRepository.getUserId()
    }
    
    fun getUserRole(): String? {
        return authRepository.getUserRole()
    }
    
    fun hasPermission(permission: String): Boolean {
        return authRepository.hasPermission(permission)
    }
    
    fun hasRole(role: String): Boolean {
        return authRepository.hasRole(role)
    }
    
    fun getDeviceInfo(): Map<String, String> {
        return authRepository.getDeviceInfo()
    }
    
    fun getNetworkInfo(): Map<String, String> {
        return authRepository.getNetworkInfo()
    }
    
    fun canRefreshToken(): Boolean {
        return authRepository.canRefreshToken()
    }
    
    fun shouldRefreshToken(): Boolean {
        return authRepository.shouldRefreshToken()
    }
    
    fun formatUserRole(role: UserRole): String {
        return when (role) {
            UserRole.SUPER_ADMIN -> "Super Admin"
            UserRole.ADMIN -> "Admin"
            UserRole.DISTRIBUTOR -> "Distributor"
            UserRole.AGENT -> "Agent"
            UserRole.CUSTOMER -> "Customer"
            UserRole.VIEWER -> "Viewer"
        }
    }
    
    fun formatUserStatus(status: UserStatus): String {
        return when (status) {
            UserStatus.ACTIVE -> "Active"
            UserStatus.INACTIVE -> "Inactive"
            UserStatus.SUSPENDED -> "Suspended"
            UserStatus.PENDING_VERIFICATION -> "Pending Verification"
            UserStatus.LOCKED -> "Locked"
        }
    }
    
    fun getStatusColor(status: UserStatus): Int {
        return when (status) {
            UserStatus.ACTIVE -> android.graphics.Color.parseColor("#4CAF50") // Green
            UserStatus.INACTIVE -> android.graphics.Color.parseColor("#9E9E9E") // Grey
            UserStatus.SUSPENDED -> android.graphics.Color.parseColor("#FF9800") // Orange
            UserStatus.PENDING_VERIFICATION -> android.graphics.Color.parseColor("#2196F3") // Blue
            UserStatus.LOCKED -> android.graphics.Color.parseColor("#F44336") // Red
        }
    }
    
    fun formatTimestamp(timestamp: Long): String {
        val date = java.util.Date(timestamp)
        val formatter = java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault())
        return formatter.format(date)
    }
}

