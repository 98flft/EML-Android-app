package com.dpc.mobilefinance.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.dpc.mobilefinance.model.AuthData
import com.dpc.mobilefinance.model.TokenData
import com.dpc.mobilefinance.model.UserData
import com.dpc.mobilefinance.model.UserRole
import com.dpc.mobilefinance.model.UserStatus
import com.dpc.mobilefinance.model.DeviceAuthInfo
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class TokenManagerTest {

    private lateinit var context: Context
    private lateinit var tokenManager: TokenManager
    private lateinit var mockSharedPreferences: SharedPreferences
    private lateinit var mockEditor: SharedPreferences.Editor

    @Before
    fun setup() {
        context = RuntimeEnvironment.getApplication()
        mockSharedPreferences = mockk(relaxed = true)
        mockEditor = mockk(relaxed = true)
        
        mockkStatic(EncryptedSharedPreferences::class)
        mockkStatic(MasterKey::class)
        
        every { mockSharedPreferences.edit() } returns mockEditor
        every { mockEditor.apply() } returns Unit
        every { mockEditor.putString(any(), any()) } returns mockEditor
        every { mockEditor.putLong(any(), any()) } returns mockEditor
        every { mockEditor.putBoolean(any(), any()) } returns mockEditor
        every { mockEditor.clear() } returns mockEditor
        
        every { EncryptedSharedPreferences.create(any(), any(), any(), any(), any()) } returns mockSharedPreferences
        every { MasterKey.Builder(any()).setKeyScheme(any()).build() } returns mockk()
        
        tokenManager = TokenManager.getInstance(context)
    }

    @After
    fun tearDown() {
        unmockkStatic(EncryptedSharedPreferences::class)
        unmockkStatic(MasterKey::class)
    }

    @Test
    fun `saveAuthData should store authentication data successfully`() = runBlocking {
        // Given
        val authData = createTestAuthData()
        
        // When
        val result = tokenManager.saveAuthData(authData)
        
        // Then
        assertTrue(result.isSuccess)
    }

    @Test
    fun `saveTokenData should store token data successfully`() = runBlocking {
        // Given
        val tokenData = createTestTokenData()
        
        // When
        val result = tokenManager.saveTokenData(tokenData)
        
        // Then
        assertTrue(result.isSuccess)
    }

    @Test
    fun `getAccessToken should return stored access token`() {
        // Given
        val expectedToken = "test_access_token"
        every { mockSharedPreferences.getString("access_token", null) } returns expectedToken
        
        // When
        val actualToken = tokenManager.getAccessToken()
        
        // Then
        assertEquals(expectedToken, actualToken)
    }

    @Test
    fun `getRefreshToken should return stored refresh token`() {
        // Given
        val expectedToken = "test_refresh_token"
        every { mockSharedPreferences.getString("refresh_token", null) } returns expectedToken
        
        // When
        val actualToken = tokenManager.getRefreshToken()
        
        // Then
        assertEquals(expectedToken, actualToken)
    }

    @Test
    fun `isTokenValid should return true for valid token`() {
        // Given
        val currentTime = System.currentTimeMillis()
        val expiresIn = 3600L // 1 hour
        val lastLogin = currentTime - 1800000L // 30 minutes ago
        
        every { mockSharedPreferences.getString("access_token", null) } returns "valid_token"
        every { mockSharedPreferences.getLong("expires_in", 0L) } returns expiresIn
        every { mockSharedPreferences.getLong("last_login", 0L) } returns lastLogin
        
        // When
        val isValid = tokenManager.isTokenValid()
        
        // Then
        assertTrue(isValid)
    }

    @Test
    fun `isTokenValid should return false for expired token`() {
        // Given
        val currentTime = System.currentTimeMillis()
        val expiresIn = 3600L // 1 hour
        val lastLogin = currentTime - 7200000L // 2 hours ago (expired)
        
        every { mockSharedPreferences.getString("access_token", null) } returns "expired_token"
        every { mockSharedPreferences.getLong("expires_in", 0L) } returns expiresIn
        every { mockSharedPreferences.getLong("last_login", 0L) } returns lastLogin
        
        // When
        val isValid = tokenManager.isTokenValid()
        
        // Then
        assertFalse(isValid)
    }

    @Test
    fun `isTokenValid should return false for null token`() {
        // Given
        every { mockSharedPreferences.getString("access_token", null) } returns null
        
        // When
        val isValid = tokenManager.isTokenValid()
        
        // Then
        assertFalse(isValid)
    }

    @Test
    fun `isRefreshTokenValid should return true for valid refresh token`() {
        // Given
        val currentTime = System.currentTimeMillis()
        val refreshExpiresIn = 86400L // 24 hours
        val lastLogin = currentTime - 3600000L // 1 hour ago
        
        every { mockSharedPreferences.getString("refresh_token", null) } returns "valid_refresh_token"
        every { mockSharedPreferences.getLong("refresh_expires_in", 0L) } returns refreshExpiresIn
        every { mockSharedPreferences.getLong("last_login", 0L) } returns lastLogin
        
        // When
        val isValid = tokenManager.isRefreshTokenValid()
        
        // Then
        assertTrue(isValid)
    }

    @Test
    fun `clearAuthData should clear all stored data`() = runBlocking {
        // When
        val result = tokenManager.clearAuthData()
        
        // Then
        assertTrue(result.isSuccess)
    }

    @Test
    fun `getAuthorizationHeader should return formatted header`() {
        // Given
        every { mockSharedPreferences.getString("access_token", null) } returns "test_token"
        every { mockSharedPreferences.getString("token_type", "Bearer") } returns "Bearer"
        
        // When
        val header = tokenManager.getAuthorizationHeader()
        
        // Then
        assertEquals("Bearer test_token", header)
    }

    @Test
    fun `getAuthorizationHeader should return null for null token`() {
        // Given
        every { mockSharedPreferences.getString("access_token", null) } returns null
        
        // When
        val header = tokenManager.getAuthorizationHeader()
        
        // Then
        assertNull(header)
    }

    @Test
    fun `isLoggedIn should return true when token is valid`() {
        // Given
        val currentTime = System.currentTimeMillis()
        val expiresIn = 3600L
        val lastLogin = currentTime - 1800000L
        
        every { mockSharedPreferences.getString("access_token", null) } returns "valid_token"
        every { mockSharedPreferences.getLong("expires_in", 0L) } returns expiresIn
        every { mockSharedPreferences.getLong("last_login", 0L) } returns lastLogin
        
        // When
        val isLoggedIn = tokenManager.isLoggedIn()
        
        // Then
        assertTrue(isLoggedIn)
    }

    @Test
    fun `canRefreshToken should return true when refresh token is valid`() {
        // Given
        val currentTime = System.currentTimeMillis()
        val refreshExpiresIn = 86400L
        val lastLogin = currentTime - 3600000L
        
        every { mockSharedPreferences.getString("refresh_token", null) } returns "valid_refresh_token"
        every { mockSharedPreferences.getLong("refresh_expires_in", 0L) } returns refreshExpiresIn
        every { mockSharedPreferences.getLong("last_login", 0L) } returns lastLogin
        
        // When
        val canRefresh = tokenManager.canRefreshToken()
        
        // Then
        assertTrue(canRefresh)
    }

    @Test
    fun `shouldRefreshToken should return true when token expires soon`() {
        // Given
        val currentTime = System.currentTimeMillis()
        val expiresIn = 3600L
        val lastLogin = currentTime - 3300000L // 55 minutes ago (expires in 5 minutes)
        
        every { mockSharedPreferences.getString("access_token", null) } returns "token"
        every { mockSharedPreferences.getLong("expires_in", 0L) } returns expiresIn
        every { mockSharedPreferences.getLong("last_login", 0L) } returns lastLogin
        every { mockSharedPreferences.getString("refresh_token", null) } returns "refresh_token"
        every { mockSharedPreferences.getLong("refresh_expires_in", 0L) } returns 86400L
        
        // When
        val shouldRefresh = tokenManager.shouldRefreshToken()
        
        // Then
        assertTrue(shouldRefresh)
    }

    @Test
    fun `getTokenInfo should return comprehensive token information`() {
        // Given
        val currentTime = System.currentTimeMillis()
        val expiresIn = 3600L
        val refreshExpiresIn = 86400L
        val lastLogin = currentTime - 1800000L
        
        every { mockSharedPreferences.getString("access_token", null) } returns "token"
        every { mockSharedPreferences.getLong("expires_in", 0L) } returns expiresIn
        every { mockSharedPreferences.getLong("refresh_expires_in", 0L) } returns refreshExpiresIn
        every { mockSharedPreferences.getLong("last_login", 0L) } returns lastLogin
        every { mockSharedPreferences.getBoolean("remember_me", false) } returns true
        
        // When
        val tokenInfo = tokenManager.getTokenInfo()
        
        // Then
        assertNotNull(tokenInfo)
        assertTrue(tokenInfo["isLoggedIn"] as Boolean)
        assertTrue(tokenInfo["isTokenValid"] as Boolean)
        assertTrue(tokenInfo["rememberMe"] as Boolean)
    }

    private fun createTestAuthData(): AuthData {
        return AuthData(
            accessToken = "test_access_token",
            refreshToken = "test_refresh_token",
            tokenType = "Bearer",
            expiresIn = 3600L,
            refreshExpiresIn = 86400L,
            user = createTestUserData(),
            permissions = listOf("read", "write"),
            roles = listOf("admin"),
            deviceInfo = createTestDeviceInfo()
        )
    }

    private fun createTestTokenData(): TokenData {
        return TokenData(
            accessToken = "new_access_token",
            refreshToken = "new_refresh_token",
            tokenType = "Bearer",
            expiresIn = 3600L,
            refreshExpiresIn = 86400L
        )
    }

    private fun createTestUserData(): UserData {
        return UserData(
            id = "user123",
            username = "testuser",
            email = "test@example.com",
            firstName = "Test",
            lastName = "User",
            phone = "+1234567890",
            role = UserRole.ADMIN,
            status = UserStatus.ACTIVE,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun createTestDeviceInfo(): DeviceAuthInfo {
        return DeviceAuthInfo(
            deviceId = "device123",
            deviceName = "Test Device",
            deviceModel = "Test Model",
            osVersion = "Android 12",
            appVersion = "1.0.0",
            isTrusted = true,
            lastSeen = System.currentTimeMillis()
        )
    }
}

