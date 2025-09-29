package com.krishna.licence.security

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Response
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class VaultManager(private val context: Context) {
    
    private val httpClient = OkHttpClient()
    private val vaultUrl = "https://vault.yourdomain.com" // Replace with your Vault URL
    private val vaultToken = "your-vault-token" // Replace with your Vault token
    
    /**
     * Initialize Vault connection
     */
    suspend fun initializeVault(): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val healthCheck = performVaultHealthCheck()
            if (healthCheck) {
                SecureLogger.logSecurityEvent("VAULT_INITIALIZED", "Vault connection established")
                true
            } else {
                SecureLogger.logSecurityEvent("VAULT_INIT_FAILED", "Vault health check failed")
                false
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to initialize Vault", e)
            false
        }
    }
    
    /**
     * Perform Vault health check
     */
    private suspend fun performVaultHealthCheck(): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val request = Request.Builder()
                .url("$vaultUrl/v1/sys/health")
                .get()
                .build()
            
            val response = httpClient.newCall(request).execute()
            response.isSuccessful
        } catch (e: Exception) {
            SecureLogger.logError("Vault health check failed", e)
            false
        }
    }
    
    /**
     * Store secret in Vault
     */
    suspend fun storeSecret(path: String, data: Map<String, Any>): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val jsonData = JSONObject(data).toString()
            val requestBody = jsonData.toRequestBody("application/json".toMediaType())
            
            val request = Request.Builder()
                .url("$vaultUrl/v1/secret/data/$path")
                .post(requestBody)
                .addHeader("X-Vault-Token", vaultToken)
                .build()
            
            val response = httpClient.newCall(request).execute()
            val success = response.isSuccessful
            
            if (success) {
                SecureLogger.logSecurityEvent("SECRET_STORED", "Secret stored in Vault: $path")
            } else {
                SecureLogger.logSecurityEvent("SECRET_STORE_FAILED", "Failed to store secret: $path")
            }
            
            success
        } catch (e: Exception) {
            SecureLogger.logError("Failed to store secret in Vault", e)
            false
        }
    }
    
    /**
     * Retrieve secret from Vault
     */
    suspend fun retrieveSecret(path: String): Map<String, Any>? = withContext(Dispatchers.IO) {
        return@withContext try {
            val request = Request.Builder()
                .url("$vaultUrl/v1/secret/data/$path")
                .get()
                .addHeader("X-Vault-Token", vaultToken)
                .build()
            
            val response = httpClient.newCall(request).execute()
            if (response.isSuccessful) {
                val responseBody = response.body?.string()
                if (responseBody != null) {
                    val json = JSONObject(responseBody)
                    val data = json.getJSONObject("data").getJSONObject("data")
                    
                    val result = mutableMapOf<String, Any>()
                    data.keys().forEach { key ->
                        result[key] = data.get(key)
                    }
                    
                    SecureLogger.logSecurityEvent("SECRET_RETRIEVED", "Secret retrieved from Vault: $path")
                    result
                } else {
                    null
                }
            } else {
                SecureLogger.logSecurityEvent("SECRET_RETRIEVE_FAILED", "Failed to retrieve secret: $path")
                null
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to retrieve secret from Vault", e)
            null
        }
    }
    
    /**
     * Delete secret from Vault
     */
    suspend fun deleteSecret(path: String): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val request = Request.Builder()
                .url("$vaultUrl/v1/secret/data/$path")
                .delete()
                .addHeader("X-Vault-Token", vaultToken)
                .build()
            
            val response = httpClient.newCall(request).execute()
            val success = response.isSuccessful
            
            if (success) {
                SecureLogger.logSecurityEvent("SECRET_DELETED", "Secret deleted from Vault: $path")
            } else {
                SecureLogger.logSecurityEvent("SECRET_DELETE_FAILED", "Failed to delete secret: $path")
            }
            
            success
        } catch (e: Exception) {
            SecureLogger.logError("Failed to delete secret from Vault", e)
            false
        }
    }
    
    /**
     * Generate and store JWT signing key
     */
    suspend fun generateJWTKey(): String? = withContext(Dispatchers.IO) {
        return@withContext try {
            val keyGenerator = KeyGenerator.getInstance("AES")
            keyGenerator.init(256)
            val secretKey = keyGenerator.generateKey()
            val keyString = java.util.Base64.getEncoder().encodeToString(secretKey.encoded)
            
            val keyData = mapOf(
                "jwt_signing_key" to keyString,
                "created_at" to System.currentTimeMillis(),
                "algorithm" to "AES-256"
            )
            
            val success = storeSecret("jwt/signing-key", keyData)
            if (success) {
                SecureLogger.logSecurityEvent("JWT_KEY_GENERATED", "JWT signing key generated and stored")
                keyString
            } else {
                null
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to generate JWT key", e)
            null
        }
    }
    
    /**
     * Retrieve JWT signing key
     */
    suspend fun getJWTSigningKey(): String? = withContext(Dispatchers.IO) {
        return@withContext try {
            val secret = retrieveSecret("jwt/signing-key")
            secret?.get("jwt_signing_key") as? String
        } catch (e: Exception) {
            SecureLogger.logError("Failed to retrieve JWT signing key", e)
            null
        }
    }
    
    /**
     * Rotate JWT signing key
     */
    suspend fun rotateJWTKey(): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            // Generate new key
            val newKey = generateJWTKey() ?: return@withContext false
            
            // Store old key for graceful rotation
            val oldKey = getJWTSigningKey()
            if (oldKey != null) {
                val rotationData = mapOf(
                    "old_key" to oldKey,
                    "new_key" to newKey,
                    "rotated_at" to System.currentTimeMillis()
                )
                storeSecret("jwt/key-rotation", rotationData)
            }
            
            SecureLogger.logSecurityEvent("JWT_KEY_ROTATED", "JWT signing key rotated successfully")
            true
        } catch (e: Exception) {
            SecureLogger.logError("Failed to rotate JWT key", e)
            false
        }
    }
    
    /**
     * Store database encryption key
     */
    suspend fun storeDatabaseEncryptionKey(key: String): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val keyData = mapOf(
                "db_encryption_key" to key,
                "created_at" to System.currentTimeMillis(),
                "algorithm" to "AES-256-GCM"
            )
            
            val success = storeSecret("database/encryption-key", keyData)
            if (success) {
                SecureLogger.logSecurityEvent("DB_KEY_STORED", "Database encryption key stored")
            }
            success
        } catch (e: Exception) {
            SecureLogger.logError("Failed to store database encryption key", e)
            false
        }
    }
    
    /**
     * Retrieve database encryption key
     */
    suspend fun getDatabaseEncryptionKey(): String? = withContext(Dispatchers.IO) {
        return@withContext try {
            val secret = retrieveSecret("database/encryption-key")
            secret?.get("db_encryption_key") as? String
        } catch (e: Exception) {
            SecureLogger.logError("Failed to retrieve database encryption key", e)
            null
        }
    }
    
    /**
     * Store API keys
     */
    suspend fun storeApiKey(service: String, apiKey: String): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val keyData = mapOf(
                "api_key" to apiKey,
                "service" to service,
                "created_at" to System.currentTimeMillis()
            )
            
            val success = storeSecret("api-keys/$service", keyData)
            if (success) {
                SecureLogger.logSecurityEvent("API_KEY_STORED", "API key stored for service: $service")
            }
            success
        } catch (e: Exception) {
            SecureLogger.logError("Failed to store API key", e)
            false
        }
    }
    
    /**
     * Retrieve API key
     */
    suspend fun getApiKey(service: String): String? = withContext(Dispatchers.IO) {
        return@withContext try {
            val secret = retrieveSecret("api-keys/$service")
            secret?.get("api_key") as? String
        } catch (e: Exception) {
            SecureLogger.logError("Failed to retrieve API key", e)
            null
        }
    }
    
    /**
     * Enable automatic key rotation
     */
    suspend fun enableKeyRotation(): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val rotationConfig = mapOf(
                "enabled" to true,
                "rotation_interval_days" to 90,
                "last_rotation" to System.currentTimeMillis(),
                "next_rotation" to (System.currentTimeMillis() + (90L * 24 * 60 * 60 * 1000))
            )
            
            val success = storeSecret("config/key-rotation", rotationConfig)
            if (success) {
                SecureLogger.logSecurityEvent("KEY_ROTATION_ENABLED", "Automatic key rotation enabled")
            }
            success
        } catch (e: Exception) {
            SecureLogger.logError("Failed to enable key rotation", e)
            false
        }
    }
    
    /**
     * Check if key rotation is needed
     */
    suspend fun isKeyRotationNeeded(): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val config = retrieveSecret("config/key-rotation")
            if (config != null) {
                val nextRotation = config["next_rotation"] as? Long ?: 0
                System.currentTimeMillis() >= nextRotation
            } else {
                false
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to check key rotation status", e)
            false
        }
    }
    
    /**
     * Perform scheduled key rotation
     */
    suspend fun performScheduledKeyRotation(): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            if (isKeyRotationNeeded()) {
                val jwtRotated = rotateJWTKey()
                val dbKeyRotated = rotateDatabaseEncryptionKey()
                
                if (jwtRotated && dbKeyRotated) {
                    // Update rotation schedule
                    val rotationConfig = mapOf(
                        "enabled" to true,
                        "rotation_interval_days" to 90,
                        "last_rotation" to System.currentTimeMillis(),
                        "next_rotation" to (System.currentTimeMillis() + (90L * 24 * 60 * 60 * 1000))
                    )
                    storeSecret("config/key-rotation", rotationConfig)
                    
                    SecureLogger.logSecurityEvent("SCHEDULED_ROTATION_COMPLETE", "Scheduled key rotation completed")
                    true
                } else {
                    false
                }
            } else {
                true // No rotation needed
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to perform scheduled key rotation", e)
            false
        }
    }
    
    /**
     * Rotate database encryption key
     */
    private suspend fun rotateDatabaseEncryptionKey(): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val keyGenerator = KeyGenerator.getInstance("AES")
            keyGenerator.init(256)
            val newKey = keyGenerator.generateKey()
            val newKeyString = java.util.Base64.getEncoder().encodeToString(newKey.encoded)
            
            val success = storeDatabaseEncryptionKey(newKeyString)
            if (success) {
                SecureLogger.logSecurityEvent("DB_KEY_ROTATED", "Database encryption key rotated")
            }
            success
        } catch (e: Exception) {
            SecureLogger.logError("Failed to rotate database encryption key", e)
            false
        }
    }
    
    /**
     * Get Vault audit log
     */
    suspend fun getAuditLog(): List<AuditLogEntry> = withContext(Dispatchers.IO) {
        return@withContext try {
            val request = Request.Builder()
                .url("$vaultUrl/v1/sys/audit")
                .get()
                .addHeader("X-Vault-Token", vaultToken)
                .build()
            
            val response = httpClient.newCall(request).execute()
            if (response.isSuccessful) {
                val responseBody = response.body?.string()
                if (responseBody != null) {
                    val json = JSONObject(responseBody)
                    val auditData = json.getJSONObject("data")
                    
                    val auditLog = mutableListOf<AuditLogEntry>()
                    auditData.keys().forEach { key ->
                        val entry = auditData.getJSONObject(key)
                        auditLog.add(AuditLogEntry(
                            timestamp = entry.optLong("timestamp", 0),
                            operation = entry.optString("operation", ""),
                            path = entry.optString("path", ""),
                            success = entry.optBoolean("success", false)
                        ))
                    }
                    
                    auditLog
                } else {
                    emptyList()
                }
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get audit log", e)
            emptyList()
        }
    }
}

data class AuditLogEntry(
    val timestamp: Long,
    val operation: String,
    val path: String,
    val success: Boolean
)
