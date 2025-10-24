package com.dpc.mobilefinance.api

import android.content.Context
import com.dpc.mobilefinance.security.TokenManager
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class ApiClient private constructor(private val context: Context) {
    
    companion object {
        private const val BASE_URL = "https://your-admin-panel-api.com/" // Replace with your actual API URL
        private const val TIMEOUT_SECONDS = 30L
        
        @Volatile
        private var INSTANCE: ApiClient? = null
        
        fun getInstance(context: Context): ApiClient {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ApiClient(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
    
    private val tokenManager = TokenManager.getInstance(context)
    
    private val authInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val token = tokenManager.getAuthorizationHeader()
        
        val newRequest = if (token != null) {
            originalRequest.newBuilder()
                .header("Authorization", token)
                .header("X-Device-ID", tokenManager.getDeviceId())
                .header("X-App-Version", tokenManager.getAppVersion())
                .header("X-Platform", "android")
                .build()
        } else {
            originalRequest.newBuilder()
                .header("X-Device-ID", tokenManager.getDeviceId())
                .header("X-App-Version", tokenManager.getAppVersion())
                .header("X-Platform", "android")
                .build()
        }
        
        chain.proceed(newRequest)
    }
    
    private val tokenRefreshInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val response = chain.proceed(originalRequest)
        
        // If we get a 401 Unauthorized, try to refresh the token
        if (response.code == 401 && tokenManager.canRefreshToken()) {
            response.close()
            
            // Attempt to refresh the token
            val refreshResult = refreshToken()
            if (refreshResult.isSuccess) {
                // Retry the original request with the new token
                val newToken = tokenManager.getAuthorizationHeader()
                if (newToken != null) {
                    val newRequest = originalRequest.newBuilder()
                        .header("Authorization", newToken)
                        .build()
                    return@Interceptor chain.proceed(newRequest)
                }
            }
        }
        
        response
    }
    
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }
    
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(tokenRefreshInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
    
    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    
    val apiService: Any = retrofit.create(ApiService::class.java)
    val authApiService: AuthApiService = retrofit.create(AuthApiService::class.java)
    val notificationApiService: NotificationApiService = retrofit.create(NotificationApiService::class.java)
    val locationApiService: LocationApiService = retrofit.create(LocationApiService::class.java)
    val deviceWipeApiService: DeviceWipeApiService = retrofit.create(DeviceWipeApiService::class.java)
    val emiApiService: EmiApiService = retrofit.create(EmiApiService::class.java)
    val deviceControlApiService: DeviceControlApiService = retrofit.create(DeviceControlApiService::class.java)
    
    private suspend fun refreshToken(): Result<Boolean> {
        return try {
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
                        val saveResult = tokenManager.saveTokenData(refreshResponse.data)
                        if (saveResult.isSuccess) {
                            Result.success(true)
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
    
    fun updateBaseUrl(newBaseUrl: String) {
        // This would require recreating the Retrofit instance
        // For now, we'll just log the change
        android.util.Log.d("ApiClient", "Base URL update requested: $newBaseUrl")
    }
    
    fun getBaseUrl(): String {
        return BASE_URL
    }
    
    fun isNetworkAvailable(): Boolean {
        return try {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val network = connectivityManager.activeNetwork
            val capabilities = connectivityManager.getNetworkCapabilities(network)
            capabilities != null && (
                capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) ||
                capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET)
            )
        } catch (e: Exception) {
            false
        }
    }
    
    fun getNetworkType(): String {
        return try {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val network = connectivityManager.activeNetwork
            val capabilities = connectivityManager.getNetworkCapabilities(network)
            
            when {
                capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true -> "WiFi"
                capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Cellular"
                capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
                else -> "Unknown"
            }
        } catch (e: Exception) {
            "Unknown"
        }
    }
    
    fun getNetworkSpeed(): String {
        return try {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val network = connectivityManager.activeNetwork
            val capabilities = connectivityManager.getNetworkCapabilities(network)
            
            when {
                capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true -> {
                    val linkSpeed = capabilities.linkUpstreamBandwidthKbps
                    if (linkSpeed > 0) "${linkSpeed} Kbps" else "WiFi"
                }
                capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) == true -> {
                    val linkSpeed = capabilities.linkUpstreamBandwidthKbps
                    if (linkSpeed > 0) "${linkSpeed} Kbps" else "Cellular"
                }
                else -> "Unknown"
            }
        } catch (e: Exception) {
            "Unknown"
        }
    }
    
    fun getNetworkInfo(): Map<String, String> {
        return mapOf(
            "isAvailable" to isNetworkAvailable().toString(),
            "type" to getNetworkType(),
            "speed" to getNetworkSpeed(),
            "baseUrl" to getBaseUrl()
        )
    }
}

// Generic API service interface for common endpoints
interface ApiService {
    // This can be extended with common endpoints that don't fit into specific services
    // For now, it's empty but can be used for health checks, version info, etc.
}