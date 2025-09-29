package com.krishna.licence.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class AuthSecurityManager(private val context: Context) {
    
    fun isBiometricAvailable(): Boolean {
        val biometricManager = BiometricManager.from(context)
        return when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)) {
            BiometricManager.BIOMETRIC_SUCCESS -> true
            else -> false
        }
    }
    
    suspend fun authenticateWithBiometric(activity: FragmentActivity): Boolean {
        return suspendCancellableCoroutine { continuation ->
            val executor = ContextCompat.getMainExecutor(activity)
            val biometricPrompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    SecureLogger.logError("Biometric authentication error: $errString")
                    continuation.resume(false)
                }
                
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    SecureLogger.logSecurityEvent("BIOMETRIC_AUTH_SUCCESS")
                    continuation.resume(true)
                }
                
                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    SecureLogger.logSecurityEvent("BIOMETRIC_AUTH_FAILED")
                    continuation.resume(false)
                }
            })
            
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Biometric Authentication")
                .setSubtitle("Use your biometric to authenticate")
                .setNegativeButtonText("Cancel")
                .build()
            
            biometricPrompt.authenticate(promptInfo)
            
            continuation.invokeOnCancellation {
                biometricPrompt.cancelAuthentication()
            }
        }
    }
    
    fun validateTokenFormat(token: String): Boolean {
        if (token.isBlank()) return false
        
        // Basic JWT format validation (3 parts separated by dots)
        val parts = token.split(".")
        if (parts.size != 3) return false
        
        // Check if parts are base64 encoded
        return try {
            parts.forEach { part ->
                android.util.Base64.decode(part, android.util.Base64.URL_SAFE)
            }
            true
        } catch (e: Exception) {
            false
        }
    }
    
    fun isTokenExpired(token: String): Boolean {
        return try {
            val parts = token.split(".")
            if (parts.size != 3) return true
            
            val payload = String(android.util.Base64.decode(parts[1], android.util.Base64.URL_SAFE))
            val json = org.json.JSONObject(payload)
            val exp = json.optLong("exp", 0)
            
            if (exp == 0L) return true
            
            val currentTime = System.currentTimeMillis() / 1000
            exp < currentTime
        } catch (e: Exception) {
            SecureLogger.logError("Failed to parse token expiration", e)
            true
        }
    }
    
    fun getTokenExpirationTime(token: String): Long? {
        return try {
            val parts = token.split(".")
            if (parts.size != 3) return null
            
            val payload = String(android.util.Base64.decode(parts[1], android.util.Base64.URL_SAFE))
            val json = org.json.JSONObject(payload)
            json.optLong("exp", 0).takeIf { it > 0 }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get token expiration time", e)
            null
        }
    }
    
    fun shouldRefreshToken(token: String): Boolean {
        val expirationTime = getTokenExpirationTime(token) ?: return true
        val currentTime = System.currentTimeMillis() / 1000
        val timeUntilExpiry = expirationTime - currentTime
        
        // Refresh if token expires within 5 minutes
        return timeUntilExpiry < 300
    }
    
    fun validateApiKeyFormat(apiKey: String): Boolean {
        if (apiKey.isBlank()) return false
        
        // Basic API key format validation
        // Should be alphanumeric with possible hyphens/underscores
        val apiKeyPattern = Regex("^[a-zA-Z0-9_-]{20,}$")
        return apiKeyPattern.matches(apiKey)
    }
    
    fun generateSecureSessionId(): String {
        val bytes = ByteArray(32)
        java.security.SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }
    
    fun hashPassword(password: String, salt: String): String {
        val messageDigest = java.security.MessageDigest.getInstance("SHA-256")
        val saltedPassword = password + salt
        val hashBytes = messageDigest.digest(saltedPassword.toByteArray())
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
    
    fun generateSalt(): String {
        val bytes = ByteArray(16)
        java.security.SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
