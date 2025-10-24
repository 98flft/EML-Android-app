package com.dpc.mobilefinance.api

import com.dpc.mobilefinance.model.*
import retrofit2.Response
import retrofit2.http.*

interface AuthApiService {
    
    @POST("api/auth/login")
    suspend fun login(
        @Body loginRequest: LoginRequest
    ): Response<LoginResponse>
    
    @POST("api/auth/refresh")
    suspend fun refreshToken(
        @Body refreshRequest: RefreshTokenRequest
    ): Response<RefreshTokenResponse>
    
    @POST("api/auth/logout")
    suspend fun logout(
        @Header("Authorization") token: String,
        @Body logoutRequest: LogoutRequest
    ): Response<LogoutResponse>
    
    @POST("api/auth/change-password")
    suspend fun changePassword(
        @Header("Authorization") token: String,
        @Body changePasswordRequest: ChangePasswordRequest
    ): Response<ChangePasswordResponse>
    
    @POST("api/auth/forgot-password")
    suspend fun forgotPassword(
        @Body forgotPasswordRequest: ForgotPasswordRequest
    ): Response<ForgotPasswordResponse>
    
    @POST("api/auth/reset-password")
    suspend fun resetPassword(
        @Body resetPasswordRequest: ResetPasswordRequest
    ): Response<ResetPasswordResponse>
    
    @POST("api/auth/verify-account")
    suspend fun verifyAccount(
        @Body verifyAccountRequest: VerifyAccountRequest
    ): Response<VerifyAccountResponse>
    
    @GET("api/auth/profile")
    suspend fun getProfile(
        @Header("Authorization") token: String
    ): Response<ProfileResponse>
    
    @PUT("api/auth/profile")
    suspend fun updateProfile(
        @Header("Authorization") token: String,
        @Body updateProfileRequest: UpdateProfileRequest
    ): Response<UpdateProfileResponse>
    
    @GET("api/auth/sessions")
    suspend fun getActiveSessions(
        @Header("Authorization") token: String
    ): Response<List<SessionInfo>>
    
    @DELETE("api/auth/sessions/{sessionId}")
    suspend fun terminateSession(
        @Header("Authorization") token: String,
        @Path("sessionId") sessionId: String
    ): Response<ApiResponse>
    
    @DELETE("api/auth/sessions/all")
    suspend fun terminateAllSessions(
        @Header("Authorization") token: String
    ): Response<ApiResponse>
    
    @POST("api/auth/biometric")
    suspend fun authenticateWithBiometric(
        @Body biometricRequest: BiometricAuthRequest
    ): Response<BiometricAuthResponse>
    
    @POST("api/auth/register-device")
    suspend fun registerDevice(
        @Header("Authorization") token: String,
        @Body deviceRequest: DeviceRegistrationRequest
    ): Response<DeviceRegistrationResponse>
    
    @GET("api/auth/devices")
    suspend fun getRegisteredDevices(
        @Header("Authorization") token: String
    ): Response<List<DeviceAuthInfo>>
    
    @DELETE("api/auth/devices/{deviceId}")
    suspend fun unregisterDevice(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String
    ): Response<ApiResponse>
    
    @POST("api/auth/trust-device")
    suspend fun trustDevice(
        @Header("Authorization") token: String,
        @Body trustRequest: DeviceTrustRequest
    ): Response<ApiResponse>
    
    @GET("api/auth/permissions")
    suspend fun getPermissions(
        @Header("Authorization") token: String
    ): Response<List<String>>
    
    @GET("api/auth/roles")
    suspend fun getRoles(
        @Header("Authorization") token: String
    ): Response<List<String>>
    
    @POST("api/auth/validate-token")
    suspend fun validateToken(
        @Header("Authorization") token: String
    ): Response<TokenValidationResponse>
    
    @GET("api/auth/security-events")
    suspend fun getSecurityEvents(
        @Header("Authorization") token: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): Response<List<SecurityEvent>>
    
    @POST("api/auth/security-event")
    suspend fun reportSecurityEvent(
        @Header("Authorization") token: String,
        @Body securityEvent: SecurityEvent
    ): Response<ApiResponse>
    
    @GET("api/auth/audit-log")
    suspend fun getAuditLog(
        @Header("Authorization") token: String,
        @Query("startDate") startDate: Long,
        @Query("endDate") endDate: Long,
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0
    ): Response<List<AuditLogEntry>>
    
    @POST("api/auth/2fa/enable")
    suspend fun enable2FA(
        @Header("Authorization") token: String,
        @Body twoFactorRequest: TwoFactorRequest
    ): Response<TwoFactorResponse>
    
    @POST("api/auth/2fa/disable")
    suspend fun disable2FA(
        @Header("Authorization") token: String,
        @Body twoFactorRequest: TwoFactorRequest
    ): Response<TwoFactorResponse>
    
    @POST("api/auth/2fa/verify")
    suspend fun verify2FA(
        @Header("Authorization") token: String,
        @Body twoFactorRequest: TwoFactorRequest
    ): Response<TwoFactorResponse>
    
    @GET("api/auth/2fa/backup-codes")
    suspend fun getBackupCodes(
        @Header("Authorization") token: String
    ): Response<BackupCodesResponse>
    
    @POST("api/auth/2fa/backup-codes/regenerate")
    suspend fun regenerateBackupCodes(
        @Header("Authorization") token: String
    ): Response<BackupCodesResponse>
}

data class ProfileResponse(
    val success: Boolean,
    val message: String,
    val data: UserData? = null,
    val error: String? = null
)

data class DeviceRegistrationRequest(
    val deviceId: String,
    val deviceName: String,
    val deviceModel: String,
    val osVersion: String,
    val appVersion: String,
    val fcmToken: String? = null,
    val isTrusted: Boolean = false
)

data class DeviceRegistrationResponse(
    val success: Boolean,
    val message: String,
    val data: DeviceAuthInfo? = null,
    val error: String? = null
)

data class DeviceTrustRequest(
    val deviceId: String,
    val isTrusted: Boolean,
    val trustReason: String? = null
)

data class TokenValidationResponse(
    val success: Boolean,
    val message: String,
    val data: TokenValidationData? = null,
    val error: String? = null
)

data class TokenValidationData(
    val isValid: Boolean,
    val isExpired: Boolean,
    val expiresAt: Long,
    val userId: String,
    val role: String,
    val permissions: List<String>,
    val deviceId: String,
    val sessionId: String
)

data class SecurityEvent(
    val id: String,
    val userId: String,
    val deviceId: String,
    val eventType: SecurityEventType,
    val description: String,
    val severity: SecurityEventSeverity,
    val ipAddress: String? = null,
    val userAgent: String? = null,
    val location: String? = null,
    val metadata: Map<String, String>? = null,
    val timestamp: Long = System.currentTimeMillis()
)

enum class SecurityEventType {
    LOGIN_SUCCESS,
    LOGIN_FAILED,
    LOGOUT,
    PASSWORD_CHANGED,
    PASSWORD_RESET,
    ACCOUNT_LOCKED,
    ACCOUNT_UNLOCKED,
    DEVICE_REGISTERED,
    DEVICE_UNREGISTERED,
    DEVICE_TRUSTED,
    DEVICE_UNTRUSTED,
    TOKEN_REFRESHED,
    TOKEN_EXPIRED,
    PERMISSION_DENIED,
    SUSPICIOUS_ACTIVITY,
    MFA_ENABLED,
    MFA_DISABLED,
    MFA_VERIFIED,
    MFA_FAILED,
    BIOMETRIC_ENABLED,
    BIOMETRIC_DISABLED,
    BIOMETRIC_VERIFIED,
    BIOMETRIC_FAILED
}

enum class SecurityEventSeverity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}

data class AuditLogEntry(
    val id: String,
    val userId: String,
    val action: String,
    val resource: String,
    val resourceId: String? = null,
    val oldValues: Map<String, Any>? = null,
    val newValues: Map<String, Any>? = null,
    val ipAddress: String? = null,
    val userAgent: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class TwoFactorRequest(
    val code: String? = null,
    val backupCode: String? = null,
    val deviceId: String
)

data class TwoFactorResponse(
    val success: Boolean,
    val message: String,
    val data: TwoFactorData? = null,
    val error: String? = null
)

data class TwoFactorData(
    val qrCode: String? = null,
    val secret: String? = null,
    val backupCodes: List<String>? = null,
    val isEnabled: Boolean = false
)

data class BackupCodesResponse(
    val success: Boolean,
    val message: String,
    val data: List<String>? = null,
    val error: String? = null
)

