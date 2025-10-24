package com.dpc.mobilefinance.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.dpc.mobilefinance.model.AuthData
import com.dpc.mobilefinance.model.TokenData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.KeyStore
import java.util.*
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class TokenManager private constructor(private val context: Context) {
    
    companion object {
        private const val PREFS_NAME = "secure_auth_prefs"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_TOKEN_TYPE = "token_type"
        private const val KEY_EXPIRES_IN = "expires_in"
        private const val KEY_REFRESH_EXPIRES_IN = "refresh_expires_in"
        private const val KEY_USER_DATA = "user_data"
        private const val KEY_DEVICE_INFO = "device_info"
        private const val KEY_LAST_LOGIN = "last_login"
        private const val KEY_REMEMBER_ME = "remember_me"
        
        private const val KEYSTORE_ALIAS = "DPC_AUTH_KEY"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val ENCRYPTION_ALGORITHM = KeyProperties.KEY_ALGORITHM_AES
        private const val ENCRYPTION_BLOCK_MODE = KeyProperties.BLOCK_MODE_GCM
        private const val ENCRYPTION_PADDING = KeyProperties.ENCRYPTION_PADDING_NONE
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_LENGTH = 16
        
        @Volatile
        private var INSTANCE: TokenManager? = null
        
        fun getInstance(context: Context): TokenManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: TokenManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
    
    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }
    
    private val encryptedPrefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
    
    private val keyStore: KeyStore by lazy {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply {
            load(null)
        }
    }
    
    suspend fun saveAuthData(authData: AuthData): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            encryptedPrefs.edit().apply {
                putString(KEY_ACCESS_TOKEN, authData.accessToken)
                putString(KEY_REFRESH_TOKEN, authData.refreshToken)
                putString(KEY_TOKEN_TYPE, authData.tokenType)
                putLong(KEY_EXPIRES_IN, authData.expiresIn)
                putLong(KEY_REFRESH_EXPIRES_IN, authData.refreshExpiresIn)
                putString(KEY_USER_DATA, authData.user.toString())
                putString(KEY_DEVICE_INFO, authData.deviceInfo.toString())
                putLong(KEY_LAST_LOGIN, System.currentTimeMillis())
                apply()
            }
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun saveTokenData(tokenData: TokenData): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            encryptedPrefs.edit().apply {
                putString(KEY_ACCESS_TOKEN, tokenData.accessToken)
                putString(KEY_REFRESH_TOKEN, tokenData.refreshToken)
                putString(KEY_TOKEN_TYPE, tokenData.tokenType)
                putLong(KEY_EXPIRES_IN, tokenData.expiresIn)
                putLong(KEY_REFRESH_EXPIRES_IN, tokenData.refreshExpiresIn)
                apply()
            }
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun getAccessToken(): String? {
        return encryptedPrefs.getString(KEY_ACCESS_TOKEN, null)
    }
    
    fun getRefreshToken(): String? {
        return encryptedPrefs.getString(KEY_REFRESH_TOKEN, null)
    }
    
    fun getTokenType(): String {
        return encryptedPrefs.getString(KEY_TOKEN_TYPE, "Bearer") ?: "Bearer"
    }
    
    fun getExpiresIn(): Long {
        return encryptedPrefs.getLong(KEY_EXPIRES_IN, 0L)
    }
    
    fun getRefreshExpiresIn(): Long {
        return encryptedPrefs.getLong(KEY_REFRESH_EXPIRES_IN, 0L)
    }
    
    fun getLastLogin(): Long {
        return encryptedPrefs.getLong(KEY_LAST_LOGIN, 0L)
    }
    
    fun isRememberMe(): Boolean {
        return encryptedPrefs.getBoolean(KEY_REMEMBER_ME, false)
    }
    
    fun setRememberMe(remember: Boolean) {
        encryptedPrefs.edit().putBoolean(KEY_REMEMBER_ME, remember).apply()
    }
    
    fun isTokenValid(): Boolean {
        val token = getAccessToken()
        val expiresIn = getExpiresIn()
        
        if (token.isNullOrEmpty() || expiresIn == 0L) {
            return false
        }
        
        // Check if token is expired (with 5 minute buffer)
        val currentTime = System.currentTimeMillis()
        val expirationTime = getLastLogin() + (expiresIn * 1000)
        val bufferTime = 5 * 60 * 1000 // 5 minutes
        
        return currentTime < (expirationTime - bufferTime)
    }
    
    fun isRefreshTokenValid(): Boolean {
        val refreshToken = getRefreshToken()
        val refreshExpiresIn = getRefreshExpiresIn()
        
        if (refreshToken.isNullOrEmpty() || refreshExpiresIn == 0L) {
            return false
        }
        
        // Check if refresh token is expired
        val currentTime = System.currentTimeMillis()
        val expirationTime = getLastLogin() + (refreshExpiresIn * 1000)
        
        return currentTime < expirationTime
    }
    
    fun getTokenExpirationTime(): Long {
        return getLastLogin() + (getExpiresIn() * 1000)
    }
    
    fun getRefreshTokenExpirationTime(): Long {
        return getLastLogin() + (getRefreshExpiresIn() * 1000)
    }
    
    fun getTimeUntilExpiration(): Long {
        val expirationTime = getTokenExpirationTime()
        val currentTime = System.currentTimeMillis()
        return maxOf(0, expirationTime - currentTime)
    }
    
    fun getTimeUntilRefreshExpiration(): Long {
        val expirationTime = getRefreshTokenExpirationTime()
        val currentTime = System.currentTimeMillis()
        return maxOf(0, expirationTime - currentTime)
    }
    
    suspend fun clearAuthData(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            encryptedPrefs.edit().clear().apply()
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun getAuthorizationHeader(): String? {
        val token = getAccessToken()
        val tokenType = getTokenType()
        return if (token != null) "$tokenType $token" else null
    }
    
    fun getDeviceId(): String {
        return android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )
    }
    
    fun getDeviceModel(): String {
        return "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"
    }
    
    fun getOSVersion(): String {
        return "Android ${android.os.Build.VERSION.RELEASE}"
    }
    
    fun getAppVersion(): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            packageInfo.versionName
        } catch (e: Exception) {
            "1.0.0"
        }
    }
    
    fun getDeviceInfo(): Map<String, String> {
        return mapOf(
            "deviceId" to getDeviceId(),
            "deviceModel" to getDeviceModel(),
            "osVersion" to getOSVersion(),
            "appVersion" to getAppVersion(),
            "platform" to "android"
        )
    }
    
    fun isLoggedIn(): Boolean {
        return !getAccessToken().isNullOrEmpty() && isTokenValid()
    }
    
    fun canRefreshToken(): Boolean {
        return !getRefreshToken().isNullOrEmpty() && isRefreshTokenValid()
    }
    
    fun getTokenInfo(): Map<String, Any> {
        return mapOf(
            "isLoggedIn" to isLoggedIn(),
            "isTokenValid" to isTokenValid(),
            "isRefreshTokenValid" to isRefreshTokenValid(),
            "timeUntilExpiration" to getTimeUntilExpiration(),
            "timeUntilRefreshExpiration" to getTimeUntilRefreshExpiration(),
            "lastLogin" to getLastLogin(),
            "rememberMe" to isRememberMe()
        )
    }
    
    fun shouldRefreshToken(): Boolean {
        val timeUntilExpiration = getTimeUntilExpiration()
        val refreshThreshold = 10 * 60 * 1000 // 10 minutes
        
        return timeUntilExpiration < refreshThreshold && canRefreshToken()
    }
    
    fun getTokenClaims(): Map<String, Any>? {
        val token = getAccessToken() ?: return null
        
        return try {
            // JWT tokens have 3 parts separated by dots
            val parts = token.split(".")
            if (parts.size != 3) return null
            
            // Decode the payload (second part)
            val payload = parts[1]
            val decodedBytes = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_PADDING)
            val payloadString = String(decodedBytes)
            val jsonObject = JSONObject(payloadString)
            
            // Convert JSON to Map
            val claims = mutableMapOf<String, Any>()
            jsonObject.keys().forEach { key ->
                claims[key] = jsonObject.get(key)
            }
            claims
        } catch (e: Exception) {
            null
        }
    }
    
    fun getUserId(): String? {
        val claims = getTokenClaims()
        return claims?.get("sub") as? String ?: claims?.get("user_id") as? String
    }
    
    fun getUserRole(): String? {
        val claims = getTokenClaims()
        return claims?.get("role") as? String ?: claims?.get("user_role") as? String
    }
    
    fun getPermissions(): List<String>? {
        val claims = getTokenClaims()
        val permissions = claims?.get("permissions")
        return when (permissions) {
            is List<*> -> permissions.filterIsInstance<String>()
            is String -> listOf(permissions)
            else -> null
        }
    }
    
    fun hasPermission(permission: String): Boolean {
        val permissions = getPermissions() ?: return false
        return permissions.contains(permission) || permissions.contains("*")
    }
    
    fun hasRole(role: String): Boolean {
        val userRole = getUserRole() ?: return false
        return userRole.equals(role, ignoreCase = true)
    }
    
    fun isTokenExpired(): Boolean {
        val claims = getTokenClaims() ?: return true
        val exp = claims["exp"] as? Number ?: return true
        val expirationTime = exp.toLong() * 1000 // Convert to milliseconds
        val currentTime = System.currentTimeMillis()
        return currentTime >= expirationTime
    }
    
    fun getTokenIssuedAt(): Long? {
        val claims = getTokenClaims() ?: return null
        val iat = claims["iat"] as? Number ?: return null
        return iat.toLong() * 1000 // Convert to milliseconds
    }
    
    fun getTokenExpiration(): Long? {
        val claims = getTokenClaims() ?: return null
        val exp = claims["exp"] as? Number ?: return null
        return exp.toLong() * 1000 // Convert to milliseconds
    }
    
    fun getTokenIssuer(): String? {
        val claims = getTokenClaims() ?: return null
        return claims["iss"] as? String
    }
    
    fun getTokenAudience(): String? {
        val claims = getTokenClaims() ?: return null
        return claims["aud"] as? String
    }
    
    fun getTokenSubject(): String? {
        val claims = getTokenClaims() ?: return null
        return claims["sub"] as? String
    }
    
    fun getTokenJTI(): String? {
        val claims = getTokenClaims() ?: return null
        return claims["jti"] as? String
    }
    
    fun getTokenNonce(): String? {
        val claims = getTokenClaims() ?: return null
        return claims["nonce"] as? String
    }
    
    fun getTokenScope(): String? {
        val claims = getTokenClaims() ?: return null
        return claims["scope"] as? String
    }
    
    fun getTokenClientId(): String? {
        val claims = getTokenClaims() ?: return null
        return claims["client_id"] as? String
    }
    
    fun getTokenDeviceId(): String? {
        val claims = getTokenClaims() ?: return null
        return claims["device_id"] as? String
    }
    
    fun getTokenSessionId(): String? {
        val claims = getTokenClaims() ?: return null
        return claims["session_id"] as? String
    }
    
    fun getTokenLoginTime(): Long? {
        val claims = getTokenClaims() ?: return null
        val loginTime = claims["login_time"] as? Number ?: return null
        return loginTime.toLong() * 1000 // Convert to milliseconds
    }
    
    fun getTokenLastActivity(): Long? {
        val claims = getTokenClaims() ?: return null
        val lastActivity = claims["last_activity"] as? Number ?: return null
        return lastActivity.toLong() * 1000 // Convert to milliseconds
    }
    
    fun getTokenIPAddress(): String? {
        val claims = getTokenClaims() ?: return null
        return claims["ip_address"] as? String
    }
    
    fun getTokenUserAgent(): String? {
        val claims = getTokenClaims() ?: return null
        return claims["user_agent"] as? String
    }
    
    fun getTokenLocation(): String? {
        val claims = getTokenClaims() ?: return null
        return claims["location"] as? String
    }
    
    fun getTokenTrusted(): Boolean {
        val claims = getTokenClaims() ?: return false
        return claims["trusted"] as? Boolean ?: false
    }
    
    fun getTokenMFA(): Boolean {
        val claims = getTokenClaims() ?: return false
        return claims["mfa"] as? Boolean ?: false
    }
    
    fun getTokenMFAVerified(): Boolean {
        val claims = getTokenClaims() ?: return false
        return claims["mfa_verified"] as? Boolean ?: false
    }
    
    fun getTokenRiskScore(): Int {
        val claims = getTokenClaims() ?: return 0
        return claims["risk_score"] as? Int ?: 0
    }
    
    fun getTokenFlags(): List<String>? {
        val claims = getTokenClaims() ?: return null
        val flags = claims["flags"]
        return when (flags) {
            is List<*> -> flags.filterIsInstance<String>()
            is String -> listOf(flags)
            else -> null
        }
    }
    
    fun hasFlag(flag: String): Boolean {
        val flags = getTokenFlags() ?: return false
        return flags.contains(flag)
    }
    
    fun getTokenMetadata(): Map<String, Any>? {
        val claims = getTokenClaims() ?: return null
        return claims["metadata"] as? Map<String, Any>
    }
    
    fun getTokenCustomClaims(): Map<String, Any>? {
        val claims = getTokenClaims() ?: return null
        val customClaims = mutableMapOf<String, Any>()
        
        // Filter out standard JWT claims
        val standardClaims = setOf(
            "iss", "sub", "aud", "exp", "nbf", "iat", "jti", "nonce", "scope",
            "client_id", "device_id", "session_id", "login_time", "last_activity",
            "ip_address", "user_agent", "location", "trusted", "mfa", "mfa_verified",
            "risk_score", "flags", "metadata", "role", "permissions", "user_role"
        )
        
        claims.forEach { (key, value) ->
            if (!standardClaims.contains(key)) {
                customClaims[key] = value
            }
        }
        
        return if (customClaims.isNotEmpty()) customClaims else null
    }
}