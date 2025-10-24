package com.dpc.mobilefinance.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class LoginRequest(
    val username: String,
    val password: String,
    val deviceId: String,
    val deviceModel: String,
    val osVersion: String,
    val appVersion: String,
    val fcmToken: String? = null,
    val rememberMe: Boolean = false
) : Parcelable

@Parcelize
data class LoginResponse(
    val success: Boolean,
    val message: String,
    val data: AuthData? = null,
    val error: String? = null
) : Parcelable

@Parcelize
data class AuthData(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Long,
    val refreshExpiresIn: Long,
    val user: UserData,
    val permissions: List<String> = emptyList(),
    val roles: List<String> = emptyList(),
    val deviceInfo: DeviceAuthInfo
) : Parcelable

@Parcelize
data class UserData(
    val id: String,
    val username: String,
    val email: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val phone: String? = null,
    val role: UserRole,
    val status: UserStatus,
    val profileImage: String? = null,
    val lastLogin: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val preferences: UserPreferences? = null
) : Parcelable

enum class UserRole {
    SUPER_ADMIN,           // Full system access
    ADMIN,                 // Admin panel access
    DISTRIBUTOR,           // Distributor management
    AGENT,                 // Agent operations
    CUSTOMER,              // Customer access
    VIEWER                 // Read-only access
}

enum class UserStatus {
    ACTIVE,                // Active user
    INACTIVE,              // Inactive user
    SUSPENDED,             // Suspended user
    PENDING_VERIFICATION,  // Pending email/phone verification
    LOCKED                 // Account locked
}

@Parcelize
data class UserPreferences(
    val language: String = "en",
    val timezone: String = "UTC",
    val notifications: NotificationPreferences = NotificationPreferences(),
    val theme: String = "light",
    val dashboard: DashboardPreferences = DashboardPreferences()
) : Parcelable

@Parcelize
data class NotificationPreferences(
    val email: Boolean = true,
    val push: Boolean = true,
    val sms: Boolean = false,
    val emiReminders: Boolean = true,
    val overdueAlerts: Boolean = true,
    val deviceAlerts: Boolean = true,
    val locationAlerts: Boolean = true,
    val promotional: Boolean = false
) : Parcelable

@Parcelize
data class DashboardPreferences(
    val defaultView: String = "overview",
    val widgets: List<String> = emptyList(),
    val refreshInterval: Long = 30000L,
    val showCharts: Boolean = true,
    val showAlerts: Boolean = true
) : Parcelable

@Parcelize
data class DeviceAuthInfo(
    val deviceId: String,
    val deviceName: String,
    val deviceModel: String,
    val osVersion: String,
    val appVersion: String,
    val isTrusted: Boolean = false,
    val lastSeen: Long = System.currentTimeMillis(),
    val location: String? = null,
    val ipAddress: String? = null
) : Parcelable

@Parcelize
data class RefreshTokenRequest(
    val refreshToken: String,
    val deviceId: String
) : Parcelable

@Parcelize
data class RefreshTokenResponse(
    val success: Boolean,
    val message: String,
    val data: TokenData? = null,
    val error: String? = null
) : Parcelable

@Parcelize
data class TokenData(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String = "Bearer",
    val expiresIn: Long,
    val refreshExpiresIn: Long
) : Parcelable

@Parcelize
data class LogoutRequest(
    val deviceId: String,
    val logoutAllDevices: Boolean = false
) : Parcelable

@Parcelize
data class LogoutResponse(
    val success: Boolean,
    val message: String,
    val error: String? = null
) : Parcelable

@Parcelize
data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String,
    val confirmPassword: String
) : Parcelable

@Parcelize
data class ChangePasswordResponse(
    val success: Boolean,
    val message: String,
    val error: String? = null
) : Parcelable

@Parcelize
data class ForgotPasswordRequest(
    val username: String,
    val email: String? = null,
    val phone: String? = null
) : Parcelable

@Parcelize
data class ForgotPasswordResponse(
    val success: Boolean,
    val message: String,
    val resetToken: String? = null,
    val error: String? = null
) : Parcelable

@Parcelize
data class ResetPasswordRequest(
    val resetToken: String,
    val newPassword: String,
    val confirmPassword: String
) : Parcelable

@Parcelize
data class ResetPasswordResponse(
    val success: Boolean,
    val message: String,
    val error: String? = null
) : Parcelable

@Parcelize
data class VerifyAccountRequest(
    val verificationToken: String,
    val deviceId: String
) : Parcelable

@Parcelize
data class VerifyAccountResponse(
    val success: Boolean,
    val message: String,
    val error: String? = null
) : Parcelable

@Parcelize
data class UpdateProfileRequest(
    val firstName: String? = null,
    val lastName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val preferences: UserPreferences? = null
) : Parcelable

@Parcelize
data class UpdateProfileResponse(
    val success: Boolean,
    val message: String,
    val data: UserData? = null,
    val error: String? = null
) : Parcelable

@Parcelize
data class SessionInfo(
    val sessionId: String,
    val deviceId: String,
    val userId: String,
    val loginTime: Long,
    val lastActivity: Long,
    val ipAddress: String? = null,
    val userAgent: String? = null,
    val isActive: Boolean = true,
    val expiresAt: Long
) : Parcelable

@Parcelize
data class AuthError(
    val code: String,
    val message: String,
    val details: Map<String, String>? = null,
    val timestamp: Long = System.currentTimeMillis()
) : Parcelable

enum class AuthErrorCode {
    INVALID_CREDENTIALS,
    ACCOUNT_LOCKED,
    ACCOUNT_SUSPENDED,
    TOKEN_EXPIRED,
    TOKEN_INVALID,
    REFRESH_TOKEN_EXPIRED,
    DEVICE_NOT_TRUSTED,
    PERMISSION_DENIED,
    RATE_LIMIT_EXCEEDED,
    NETWORK_ERROR,
    SERVER_ERROR,
    UNKNOWN_ERROR
}

@Parcelize
data class BiometricAuthRequest(
    val deviceId: String,
    val biometricType: BiometricType,
    val biometricData: String
) : Parcelable

enum class BiometricType {
    FINGERPRINT,
    FACE,
    IRIS,
    VOICE
}

@Parcelize
data class BiometricAuthResponse(
    val success: Boolean,
    val message: String,
    val data: AuthData? = null,
    val error: String? = null
) : Parcelable

