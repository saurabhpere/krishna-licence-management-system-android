package com.krishna.licence.security

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

class SIEMLogger(private val context: Context) {
    
    private val httpClient = OkHttpClient()
    private val siemEndpoint = "https://siem.yourdomain.com/api/events" // Replace with your SIEM endpoint
    private val apiKey = "your-siem-api-key" // Replace with your SIEM API key
    
    companion object {
        private const val LOG_LEVEL_INFO = "INFO"
        private const val LOG_LEVEL_WARNING = "WARNING"
        private const val LOG_LEVEL_ERROR = "ERROR"
        private const val LOG_LEVEL_CRITICAL = "CRITICAL"
        
        private const val EVENT_TYPE_AUTH = "AUTHENTICATION"
        private const val EVENT_TYPE_SECURITY = "SECURITY"
        private const val EVENT_TYPE_ACCESS = "ACCESS"
        private const val EVENT_TYPE_SYSTEM = "SYSTEM"
        private const val EVENT_TYPE_NETWORK = "NETWORK"
    }
    
    /**
     * Log authentication events
     */
    suspend fun logAuthenticationEvent(
        eventType: AuthEventType,
        userId: String?,
        success: Boolean,
        details: Map<String, Any> = emptyMap()
    ) = withContext(Dispatchers.IO) {
        val event = createBaseEvent(
            eventType = EVENT_TYPE_AUTH,
            level = if (success) LOG_LEVEL_INFO else LOG_LEVEL_WARNING,
            category = "authentication"
        ).apply {
            put("auth_event_type", eventType.name)
            put("user_id", userId)
            put("success", success)
            put("timestamp", System.currentTimeMillis())
            putAll(details)
        }
        
        sendToSIEM(event)
    }
    
    /**
     * Log security events
     */
    suspend fun logSecurityEvent(
        eventType: SecurityEventType,
        severity: SecuritySeverity,
        details: Map<String, Any> = emptyMap()
    ) = withContext(Dispatchers.IO) {
        val event = createBaseEvent(
            eventType = EVENT_TYPE_SECURITY,
            level = when (severity) {
                SecuritySeverity.LOW -> LOG_LEVEL_INFO
                SecuritySeverity.MEDIUM -> LOG_LEVEL_WARNING
                SecuritySeverity.HIGH -> LOG_LEVEL_ERROR
                SecuritySeverity.CRITICAL -> LOG_LEVEL_CRITICAL
            },
            category = "security"
        ).apply {
            put("security_event_type", eventType.name)
            put("severity", severity.name)
            put("timestamp", System.currentTimeMillis())
            putAll(details)
        }
        
        sendToSIEM(event)
    }
    
    /**
     * Log access events
     */
    suspend fun logAccessEvent(
        resource: String,
        action: String,
        success: Boolean,
        details: Map<String, Any> = emptyMap()
    ) = withContext(Dispatchers.IO) {
        val event = createBaseEvent(
            eventType = EVENT_TYPE_ACCESS,
            level = if (success) LOG_LEVEL_INFO else LOG_LEVEL_WARNING,
            category = "access"
        ).apply {
            put("resource", resource)
            put("action", action)
            put("success", success)
            put("timestamp", System.currentTimeMillis())
            putAll(details)
        }
        
        sendToSIEM(event)
    }
    
    /**
     * Log network events
     */
    suspend fun logNetworkEvent(
        eventType: NetworkEventType,
        url: String,
        responseCode: Int?,
        details: Map<String, Any> = emptyMap()
    ) = withContext(Dispatchers.IO) {
        val event = createBaseEvent(
            eventType = EVENT_TYPE_NETWORK,
            level = when {
                responseCode in 200..299 -> LOG_LEVEL_INFO
                responseCode in 400..499 -> LOG_LEVEL_WARNING
                responseCode in 500..599 -> LOG_LEVEL_ERROR
                else -> LOG_LEVEL_INFO
            },
            category = "network"
        ).apply {
            put("network_event_type", eventType.name)
            put("url", url)
            put("response_code", responseCode)
            put("timestamp", System.currentTimeMillis())
            putAll(details)
        }
        
        sendToSIEM(event)
    }
    
    /**
     * Log system events
     */
    suspend fun logSystemEvent(
        eventType: SystemEventType,
        level: String,
        details: Map<String, Any> = emptyMap()
    ) = withContext(Dispatchers.IO) {
        val event = createBaseEvent(
            eventType = EVENT_TYPE_SYSTEM,
            level = level,
            category = "system"
        ).apply {
            put("system_event_type", eventType.name)
            put("timestamp", System.currentTimeMillis())
            putAll(details)
        }
        
        sendToSIEM(event)
    }
    
    /**
     * Log compliance events
     */
    suspend fun logComplianceEvent(
        complianceType: ComplianceType,
        details: Map<String, Any> = emptyMap()
    ) = withContext(Dispatchers.IO) {
        val event = createBaseEvent(
            eventType = EVENT_TYPE_SECURITY,
            level = LOG_LEVEL_INFO,
            category = "compliance"
        ).apply {
            put("compliance_type", complianceType.name)
            put("timestamp", System.currentTimeMillis())
            putAll(details)
        }
        
        sendToSIEM(event)
    }
    
    /**
     * Create base event structure
     */
    private fun createBaseEvent(
        eventType: String,
        level: String,
        category: String
    ): JSONObject {
        return JSONObject().apply {
            put("event_id", UUID.randomUUID().toString())
            put("event_type", eventType)
            put("level", level)
            put("category", category)
            put("app_name", "KrishnaLicence")
            put("app_version", getAppVersion())
            put("device_id", getDeviceId())
            put("session_id", getSessionId())
            put("user_agent", getUserAgent())
            put("ip_address", getIPAddress())
            put("location", getLocation())
        }
    }
    
    /**
     * Send event to SIEM
     */
    private suspend fun sendToSIEM(event: JSONObject) = withContext(Dispatchers.IO) {
        try {
            val requestBody = event.toString().toRequestBody("application/json".toMediaType())
            
            val request = Request.Builder()
                .url(siemEndpoint)
                .post(requestBody)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .addHeader("X-Event-Source", "KrishnaLicence-Android")
                .build()
            
            val response = httpClient.newCall(request).execute()
            
            if (response.isSuccessful) {
                SecureLogger.logSecurityEvent("SIEM_EVENT_SENT", "Event sent to SIEM successfully")
            } else {
                SecureLogger.logError("Failed to send event to SIEM: ${response.code}")
            }
        } catch (e: Exception) {
            SecureLogger.logError("Error sending event to SIEM", e)
        }
    }
    
    /**
     * Batch send multiple events
     */
    suspend fun sendBatchEvents(events: List<JSONObject>) = withContext(Dispatchers.IO) {
        try {
            val batchData = JSONObject().apply {
                put("events", events)
                put("batch_id", UUID.randomUUID().toString())
                put("timestamp", System.currentTimeMillis())
            }
            
            val requestBody = batchData.toString().toRequestBody("application/json".toMediaType())
            
            val request = Request.Builder()
                .url("$siemEndpoint/batch")
                .post(requestBody)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .addHeader("X-Event-Source", "KrishnaLicence-Android")
                .build()
            
            val response = httpClient.newCall(request).execute()
            
            if (response.isSuccessful) {
                SecureLogger.logSecurityEvent("SIEM_BATCH_SENT", "Batch of ${events.size} events sent to SIEM")
            } else {
                SecureLogger.logError("Failed to send batch to SIEM: ${response.code}")
            }
        } catch (e: Exception) {
            SecureLogger.logError("Error sending batch to SIEM", e)
        }
    }
    
    /**
     * Get device information for logging
     */
    private fun getDeviceId(): String {
        return try {
            val androidId = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ANDROID_ID
            )
            hashDeviceId(androidId)
        } catch (e: Exception) {
            "unknown_device"
        }
    }
    
    private fun hashDeviceId(deviceId: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(deviceId.toByteArray())
        return hash.joinToString("") { "%02x".format(it) }
    }
    
    private fun getAppVersion(): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            packageInfo.versionName ?: "unknown"
        } catch (e: Exception) {
            "unknown"
        }
    }
    
    private fun getSessionId(): String {
        // In a real implementation, you'd get this from your session manager
        return "session_${System.currentTimeMillis()}"
    }
    
    private fun getUserAgent(): String {
        return "KrishnaLicence-Android/${getAppVersion()}"
    }
    
    private fun getIPAddress(): String {
        // In a real implementation, you'd get the device's IP address
        return "unknown"
    }
    
    private fun getLocation(): String {
        // In a real implementation, you'd get the device's location
        return "unknown"
    }
}

enum class AuthEventType {
    LOGIN_ATTEMPT,
    LOGIN_SUCCESS,
    LOGIN_FAILURE,
    LOGOUT,
    TOKEN_REFRESH,
    PASSWORD_CHANGE,
    ACCOUNT_LOCKED,
    ACCOUNT_UNLOCKED
}

enum class SecurityEventType {
    ROOT_DETECTED,
    EMULATOR_DETECTED,
    HOOKING_DETECTED,
    TAMPERING_DETECTED,
    CERTIFICATE_PINNING_FAILED,
    INVALID_TOKEN,
    SUSPICIOUS_ACTIVITY,
    DATA_BREACH_ATTEMPT
}

enum class SecuritySeverity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}

enum class NetworkEventType {
    API_CALL,
    CERTIFICATE_VALIDATION,
    CONNECTION_FAILED,
    TIMEOUT,
    REDIRECT
}

enum class SystemEventType {
    APP_START,
    APP_STOP,
    CONFIGURATION_CHANGE,
    ERROR,
    PERFORMANCE_ISSUE
}

enum class ComplianceType {
    GDPR_ACCESS,
    GDPR_DELETION,
    DATA_ENCRYPTION,
    AUDIT_LOG,
    KEY_ROTATION
}
