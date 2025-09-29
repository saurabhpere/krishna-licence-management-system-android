package com.krishna.licence.security

import android.util.Log
import com.krishna.licence.BuildConfig

object SecureLogger {
    
    private const val TAG = "KrishnaLicence"
    
    fun d(tag: String = TAG, message: String) {
        if (BuildConfig.DEBUG) {
            Log.d(tag, sanitizeLogMessage(message))
        }
    }
    
    fun i(tag: String = TAG, message: String) {
        if (BuildConfig.DEBUG) {
            Log.i(tag, sanitizeLogMessage(message))
        }
    }
    
    fun w(tag: String = TAG, message: String) {
        Log.w(tag, sanitizeLogMessage(message))
    }
    
    fun e(tag: String = TAG, message: String, throwable: Throwable? = null) {
        Log.e(tag, sanitizeLogMessage(message), throwable)
    }
    
    fun v(tag: String = TAG, message: String) {
        if (BuildConfig.DEBUG) {
            Log.v(tag, sanitizeLogMessage(message))
        }
    }
    
    private fun sanitizeLogMessage(message: String): String {
        return message
            .replace(Regex("Bearer\\s+[A-Za-z0-9\\-_\\.]+"), "Bearer [REDACTED]")
            .replace(Regex("X-API-Key:\\s*[A-Za-z0-9\\-_\\.]+"), "X-API-Key: [REDACTED]")
            .replace(Regex("password[=:][^\\s&]+"), "password=[REDACTED]")
            .replace(Regex("token[=:][^\\s&]+"), "token=[REDACTED]")
            .replace(Regex("api[_-]?key[=:][^\\s&]+"), "api_key=[REDACTED]")
            .replace(Regex("authorization[=:][^\\s&]+"), "authorization=[REDACTED]")
            .replace(Regex("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Z|a-z]{2,}\\b"), "[EMAIL_REDACTED]")
            .replace(Regex("\\b\\d{4}[\\s-]?\\d{4}[\\s-]?\\d{4}[\\s-]?\\d{4}\\b"), "[CARD_REDACTED]")
            .replace(Regex("\\b\\d{3}-\\d{2}-\\d{4}\\b"), "[SSN_REDACTED]")
    }
    
    fun logSecurityEvent(event: String, details: String? = null) {
        val message = "SECURITY_EVENT: $event${details?.let { " - $it" } ?: ""}"
        w("Security", message)
    }
    
    fun logAuthenticationAttempt(email: String, success: Boolean) {
        val sanitizedEmail = email.replace(Regex("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Z|a-z]{2,}\\b"), "[EMAIL_REDACTED]")
        logSecurityEvent("AUTH_ATTEMPT", "Email: $sanitizedEmail, Success: $success")
    }
    
    fun logApiCall(endpoint: String, method: String, responseCode: Int) {
        if (BuildConfig.DEBUG) {
            d("ApiCall", "$method $endpoint -> $responseCode")
        }
    }
    
    fun logError(error: String, throwable: Throwable? = null) {
        e("Error", error, throwable)
    }
    
    fun logWarning(warning: String) {
        w("Warning", warning)
    }
}
