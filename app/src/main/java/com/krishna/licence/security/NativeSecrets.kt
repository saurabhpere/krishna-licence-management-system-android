package com.krishna.licence.security

import com.krishna.licence.BuildConfig

object NativeSecrets {
    
    init {
        try {
            System.loadLibrary("krishna_secrets")
        } catch (e: UnsatisfiedLinkError) {
            SecureLogger.logError("Failed to load native secrets library", e)
            throw SecurityException("Native library loading failed", e)
        }
    }
    
    /**
     * Get the base URL for API calls
     * @param isDebug Whether this is a debug build
     * @return The base URL string
     */
    external fun getBaseUrl(isDebug: Boolean): String?
    
    /**
     * Get the secure base URL with additional security checks
     * @param isDebug Whether this is a debug build
     * @return The base URL string or null if security checks fail
     */
    external fun getSecureBaseUrl(isDebug: Boolean): String?
    
    /**
     * Get the API key header name
     * @return The API key header name
     */
    external fun getApiKeyHeader(): String?
    
    /**
     * Get the authorization header name
     * @return The authorization header name
     */
    external fun getAuthHeader(): String?
    
    /**
     * Get the bearer prefix for authorization
     * @return The bearer prefix
     */
    external fun getBearerPrefix(): String?
    
    /**
     * Validate if a URL is in correct format
     * @param url The URL to validate
     * @return True if URL is valid
     */
    external fun isValidUrl(url: String): Boolean
    
    /**
     * Get security salt for hashing
     * @return The security salt
     */
    external fun getSecuritySalt(): String?
    
    /**
     * Validate the current environment for security
     * @return True if environment is secure
     */
    external fun validateEnvironment(): Boolean
    
    /**
     * Get obfuscated configuration values
     * @param key The configuration key
     * @return The configuration value
     */
    external fun getObfuscatedConfig(key: String): String?
    
    /**
     * Get the base URL with security validation
     * @return The base URL or null if security checks fail
     */
    fun getSecureBaseUrl(): String? {
        return try {
            // Validate environment first
            if (!validateEnvironment()) {
                SecureLogger.logSecurityEvent("ENVIRONMENT_VALIDATION_FAILED", "Native environment checks failed")
                return null
            }
            
            // Get the secure URL
            val url = getSecureBaseUrl(BuildConfig.DEBUG)
            if (url != null && isValidUrl(url)) {
                url
            } else {
                SecureLogger.logSecurityEvent("INVALID_URL_RETURNED", "Native function returned invalid URL")
                null
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get secure base URL", e)
            null
        }
    }
    
    /**
     * Get API key header with validation
     * @return The API key header name
     */
    fun getValidatedApiKeyHeader(): String? {
        return try {
            val header = getApiKeyHeader()
            if (header != null && header.isNotBlank()) {
                header
            } else {
                SecureLogger.logSecurityEvent("INVALID_API_KEY_HEADER", "Native function returned invalid header")
                null
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get API key header", e)
            null
        }
    }
    
    /**
     * Get authorization header with validation
     * @return The authorization header name
     */
    fun getValidatedAuthHeader(): String? {
        return try {
            val header = getAuthHeader()
            if (header != null && header.isNotBlank()) {
                header
            } else {
                SecureLogger.logSecurityEvent("INVALID_AUTH_HEADER", "Native function returned invalid header")
                null
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get auth header", e)
            null
        }
    }
    
    /**
     * Get bearer prefix with validation
     * @return The bearer prefix
     */
    fun getValidatedBearerPrefix(): String? {
        return try {
            val prefix = getBearerPrefix()
            if (prefix != null && prefix.isNotBlank()) {
                prefix
            } else {
                SecureLogger.logSecurityEvent("INVALID_BEARER_PREFIX", "Native function returned invalid prefix")
                null
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get bearer prefix", e)
            null
        }
    }
    
    /**
     * Get security salt with validation
     * @return The security salt
     */
    fun getValidatedSecuritySalt(): String? {
        return try {
            val salt = getSecuritySalt()
            if (salt != null && salt.isNotBlank()) {
                salt
            } else {
                SecureLogger.logSecurityEvent("INVALID_SECURITY_SALT", "Native function returned invalid salt")
                null
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get security salt", e)
            null
        }
    }
    
    /**
     * Get configuration value with validation
     * @param key The configuration key
     * @return The configuration value
     */
    fun getValidatedConfig(key: String): String? {
        return try {
            if (key.isBlank()) {
                SecureLogger.logSecurityEvent("INVALID_CONFIG_KEY", "Empty or blank config key provided")
                return null
            }
            
            val value = getObfuscatedConfig(key)
            if (value != null && value.isNotBlank()) {
                value
            } else {
                SecureLogger.logSecurityEvent("INVALID_CONFIG_VALUE", "Native function returned invalid value for key: $key")
                null
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get config for key: $key", e)
            null
        }
    }
}
