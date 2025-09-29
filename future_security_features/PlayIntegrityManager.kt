package com.krishna.licence.security

import android.content.Context
import com.google.android.play.core.integrity.IntegrityManager
import com.google.android.play.core.integrity.IntegrityManagerFactory
import com.google.android.play.core.integrity.IntegrityTokenRequest
import com.google.android.play.core.integrity.IntegrityTokenResponse
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class PlayIntegrityManager(private val context: Context) {
    
    private val integrityManager: IntegrityManager = IntegrityManagerFactory.create(context)
    
    /**
     * Check if Play Integrity API is available
     */
    fun isPlayIntegrityAvailable(): Boolean {
        return try {
            integrityManager.isPlayIntegrityApiAvailable()
        } catch (e: Exception) {
            SecureLogger.logError("Failed to check Play Integrity availability", e)
            false
        }
    }
    
    /**
     * Request integrity token from Google Play
     */
    suspend fun requestIntegrityToken(nonce: String): PlayIntegrityResult {
        return suspendCancellableCoroutine { continuation ->
            if (!isPlayIntegrityAvailable()) {
                continuation.resume(PlayIntegrityResult.Failure("Play Integrity API not available"))
                return@suspendCancellableCoroutine
            }
            
            val request = IntegrityTokenRequest.builder()
                .setNonce(nonce)
                .setCloudProjectNumber(123456789L) // Replace with your actual project number
                .build()
            
            integrityManager.requestIntegrityToken(request)
                .addOnSuccessListener { response ->
                    SecureLogger.logSecurityEvent("PLAY_INTEGRITY_SUCCESS", "Integrity token received")
                    continuation.resume(PlayIntegrityResult.Success(
                        token = response.token(),
                        nonce = nonce
                    ))
                }
                .addOnFailureListener { exception ->
                    SecureLogger.logError("Play Integrity request failed", exception)
                    continuation.resume(PlayIntegrityResult.Failure("Integrity token request failed: ${exception.message}"))
                }
            
            continuation.invokeOnCancellation {
                // Cancel the request if coroutine is cancelled
            }
        }
    }
    
    /**
     * Generate nonce for integrity token request
     */
    fun generateNonce(): String {
        val timestamp = System.currentTimeMillis()
        val randomBytes = ByteArray(16)
        java.security.SecureRandom().nextBytes(randomBytes)
        val randomString = randomBytes.joinToString("") { "%02x".format(it) }
        return "$timestamp:$randomString"
    }
    
    /**
     * Validate app integrity using Play Integrity API
     */
    suspend fun validateAppIntegrity(): AppIntegrityResult {
        return try {
            val nonce = generateNonce()
            val integrityResult = requestIntegrityToken(nonce)
            
            if (integrityResult is PlayIntegrityResult.Success) {
                // In production, you would send this token to your backend
                // for server-side validation
                val validationResult = validateIntegrityTokenOnServer(integrityResult.token)
                
                if (validationResult.isValid) {
                    AppIntegrityResult.Success(
                        deviceIntegrity = validationResult.deviceIntegrity,
                        appIntegrity = validationResult.appIntegrity,
                        accountDetails = validationResult.accountDetails
                    )
                } else {
                    AppIntegrityResult.Failure("Server-side validation failed")
                }
            } else {
                AppIntegrityResult.Failure("Failed to get integrity token")
            }
        } catch (e: Exception) {
            SecureLogger.logError("App integrity validation failed", e)
            AppIntegrityResult.Failure("Integrity validation error: ${e.message}")
        }
    }
    
    /**
     * Check for specific integrity issues
     */
    suspend fun checkIntegrityIssues(): List<IntegrityIssue> {
        val issues = mutableListOf<IntegrityIssue>()
        
        try {
            val integrityResult = validateAppIntegrity()
            
            if (integrityResult is AppIntegrityResult.Success) {
                // Check device integrity
                if (!integrityResult.deviceIntegrity.isDeviceTrusted) {
                    issues.add(IntegrityIssue.DeviceNotTrusted)
                }
                
                if (integrityResult.deviceIntegrity.isEmulator) {
                    issues.add(IntegrityIssue.RunningOnEmulator)
                }
                
                if (integrityResult.deviceIntegrity.isRooted) {
                    issues.add(IntegrityIssue.DeviceRooted)
                }
                
                // Check app integrity
                if (!integrityResult.appIntegrity.isAppTrusted) {
                    issues.add(IntegrityIssue.AppNotTrusted)
                }
                
                if (integrityResult.appIntegrity.isTampered) {
                    issues.add(IntegrityIssue.AppTampered)
                }
                
                if (integrityResult.appIntegrity.isInstalledFromUnknownSource) {
                    issues.add(IntegrityIssue.UnknownSource)
                }
                
                // Check account details
                if (!integrityResult.accountDetails.isLicensed) {
                    issues.add(IntegrityIssue.NotLicensed)
                }
            } else {
                issues.add(IntegrityIssue.ValidationFailed)
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to check integrity issues", e)
            issues.add(IntegrityIssue.CheckFailed)
        }
        
        return issues
    }
    
    /**
     * Get integrity status summary
     */
    suspend fun getIntegrityStatus(): IntegrityStatus {
        val issues = checkIntegrityIssues()
        
        return when {
            issues.isEmpty() -> IntegrityStatus.Secure
            issues.contains(IntegrityIssue.DeviceRooted) || 
            issues.contains(IntegrityIssue.AppTampered) -> IntegrityStatus.HighRisk
            issues.contains(IntegrityIssue.DeviceNotTrusted) || 
            issues.contains(IntegrityIssue.AppNotTrusted) -> IntegrityStatus.MediumRisk
            else -> IntegrityStatus.LowRisk
        }
    }
    
    /**
     * Mock server-side validation (in production, this would be a real API call)
     */
    private suspend fun validateIntegrityTokenOnServer(token: String): ServerValidationResult {
        // In production, you would:
        // 1. Send the token to your backend
        // 2. Backend calls Google Play Developer API
        // 3. Parse the response and return validation result
        
        return ServerValidationResult(
            isValid = true,
            deviceIntegrity = DeviceIntegrity(
                isDeviceTrusted = true,
                isEmulator = false,
                isRooted = false
            ),
            appIntegrity = AppIntegrity(
                isAppTrusted = true,
                isTampered = false,
                isInstalledFromUnknownSource = false
            ),
            accountDetails = AccountDetails(
                isLicensed = true,
                accountType = "GOOGLE_PLAY"
            )
        )
    }
}

sealed class PlayIntegrityResult {
    data class Success(
        val token: String,
        val nonce: String
    ) : PlayIntegrityResult()
    
    data class Failure(val message: String) : PlayIntegrityResult()
}

sealed class AppIntegrityResult {
    data class Success(
        val deviceIntegrity: DeviceIntegrity,
        val appIntegrity: AppIntegrity,
        val accountDetails: AccountDetails
    ) : AppIntegrityResult()
    
    data class Failure(val message: String) : AppIntegrityResult()
}

data class DeviceIntegrity(
    val isDeviceTrusted: Boolean,
    val isEmulator: Boolean,
    val isRooted: Boolean
)

data class AppIntegrity(
    val isAppTrusted: Boolean,
    val isTampered: Boolean,
    val isInstalledFromUnknownSource: Boolean
)

data class AccountDetails(
    val isLicensed: Boolean,
    val accountType: String
)

data class ServerValidationResult(
    val isValid: Boolean,
    val deviceIntegrity: DeviceIntegrity,
    val appIntegrity: AppIntegrity,
    val accountDetails: AccountDetails
)

enum class IntegrityIssue {
    DeviceNotTrusted,
    RunningOnEmulator,
    DeviceRooted,
    AppNotTrusted,
    AppTampered,
    UnknownSource,
    NotLicensed,
    ValidationFailed,
    CheckFailed
}

enum class IntegrityStatus {
    Secure,
    LowRisk,
    MediumRisk,
    HighRisk
}
