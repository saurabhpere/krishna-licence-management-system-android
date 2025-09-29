package com.krishna.licence.security

import android.content.Context
import com.krishna.licence.data.local.TokenStorage
import com.krishna.licence.data.remote.ApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RefreshTokenManager @Inject constructor(
    private val context: Context,
    private val tokenStorage: TokenStorage,
    private val apiService: ApiService,
    private val authSecurityManager: AuthSecurityManager
) {
    
    suspend fun refreshAccessToken(): Boolean = withContext(Dispatchers.IO) {
        try {
            val refreshToken = tokenStorage.getRefreshToken()
            if (refreshToken.isNullOrBlank()) {
                SecureLogger.logSecurityEvent("REFRESH_TOKEN_MISSING", "No refresh token available")
                return@withContext false
            }
            
            if (tokenStorage.isRefreshTokenExpired()) {
                SecureLogger.logSecurityEvent("REFRESH_TOKEN_EXPIRED", "Refresh token has expired")
                tokenStorage.clearAll()
                return@withContext false
            }
            
            // Call refresh token endpoint
            val response = apiService.refreshToken(RefreshTokenRequest(refreshToken))
            if (response.isSuccessful && response.body()?.data != null) {
                val authResponse = response.body()!!.data!!
                
                // Store new tokens
                authResponse.token?.let { newToken ->
                    tokenStorage.setToken(newToken)
                    // Extract and store token expiry
                    val expiryTime = authSecurityManager.getTokenExpirationTime(newToken)
                    expiryTime?.let { tokenStorage.setTokenExpiry(it * 1000) } // Convert to milliseconds
                }
                
                // Update refresh token if provided
                authResponse.refreshToken?.let { newRefreshToken ->
                    tokenStorage.setRefreshToken(newRefreshToken)
                }
                
                SecureLogger.logSecurityEvent("TOKEN_REFRESH_SUCCESS", "Access token refreshed successfully")
                return@withContext true
            } else {
                SecureLogger.logSecurityEvent("TOKEN_REFRESH_FAILED", "Failed to refresh token: ${response.message()}")
                tokenStorage.clearAll()
                return@withContext false
            }
        } catch (e: Exception) {
            SecureLogger.logError("Token refresh failed", e)
            tokenStorage.clearAll()
            return@withContext false
        }
    }
    
    suspend fun shouldRefreshToken(): Boolean = withContext(Dispatchers.IO) {
        val token = tokenStorage.getToken()
        if (token.isNullOrBlank()) return@withContext false
        
        val expiryTime = tokenStorage.getTokenExpiry()
        if (expiryTime == null) {
            // Fallback to parsing token
            return@withContext authSecurityManager.shouldRefreshToken(token)
        }
        
        val currentTime = System.currentTimeMillis()
        val timeUntilExpiry = expiryTime - currentTime
        
        // Refresh if token expires within 5 minutes
        timeUntilExpiry < 300000 // 5 minutes in milliseconds
    }
    
    suspend fun isTokenValid(): Boolean = withContext(Dispatchers.IO) {
        val token = tokenStorage.getToken()
        if (token.isNullOrBlank()) return@withContext false
        
        val refreshToken = tokenStorage.getRefreshToken()
        if (refreshToken.isNullOrBlank()) return@withContext false
        
        if (tokenStorage.isRefreshTokenExpired()) {
            return@withContext false
        }
        
        val expiryTime = tokenStorage.getTokenExpiry()
        if (expiryTime != null) {
            return@withContext System.currentTimeMillis() < expiryTime
        }
        
        // Fallback to parsing token
        !authSecurityManager.isTokenExpired(token)
    }
    
    suspend fun handleTokenExpiry(): Boolean = withContext(Dispatchers.IO) {
        if (shouldRefreshToken()) {
            return@withContext refreshAccessToken()
        }
        return@withContext isTokenValid()
    }
}

data class RefreshTokenRequest(
    val refreshToken: String
)
