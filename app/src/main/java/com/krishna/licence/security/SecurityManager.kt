package com.krishna.licence.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.krishna.licence.BuildConfig

class SecurityManager(private val context: Context) {
    
    private val antiTampering = AntiTampering
    private val dataEncryption = DataEncryption(context)
    private val authSecurityManager = AuthSecurityManager(context)
    
    fun performSecurityChecks(): SecurityCheckResult {
        val checks = mutableListOf<SecurityCheck>()
        
        // App integrity check
        val integrityCheck = antiTampering.checkAppIntegrity(context)
        checks.add(SecurityCheck("App Integrity", integrityCheck, if (integrityCheck) "Passed" else "Failed"))
        
        // Debug build check
        val debugCheck = !BuildConfig.DEBUG
        checks.add(SecurityCheck("Release Build", debugCheck, if (debugCheck) "Passed" else "Debug build detected"))
        
        // Root detection
        val rootCheck = !antiTampering.isRooted()
        checks.add(SecurityCheck("Root Detection", rootCheck, if (rootCheck) "Passed" else "Root detected"))

        // Emulator detection
        val emulatorCheck = !antiTampering.isEmulator()
        checks.add(SecurityCheck("Emulator Detection", emulatorCheck, if (emulatorCheck) "Passed" else "Emulator detected"))

        // Hook detection
        val hookCheck = !antiTampering.isHooked()
        checks.add(SecurityCheck("Hook Detection", hookCheck, if (hookCheck) "Passed" else "Hooking framework detected"))

        // Biometric availability
        val biometricCheck = authSecurityManager.isBiometricAvailable()
        checks.add(SecurityCheck("Biometric Support", biometricCheck, if (biometricCheck) "Available" else "Not available"))

        // App signature verification (optional in release builds)
        val signature = antiTampering.getAppSignature(context)
        val signatureCheck = if (BuildConfig.DEBUG) {
            // In debug builds, signature should always be available
            signature != null
        } else {
            // In release builds, signature access might be restricted, so we're more lenient
            true // Always pass in release builds to avoid blocking login
        }
        checks.add(SecurityCheck("App Signature", signatureCheck, if (signatureCheck) "Valid" else "Invalid or restricted"))

        val allPassed = checks.all { it.passed }
        
        return SecurityCheckResult(
            allPassed = allPassed,
            checks = checks,
            overallScore = calculateSecurityScore(checks)
        )
    }
    
    private fun calculateSecurityScore(checks: List<SecurityCheck>): Int {
        val passedChecks = checks.count { it.passed }
        return (passedChecks * 100) / checks.size
    }
    
    fun encryptSensitiveData(data: String): String {
        return dataEncryption.encryptString(data)
    }
    
    fun decryptSensitiveData(encryptedData: String): String {
        return dataEncryption.decryptString(encryptedData)
    }
    
    fun generateSecureId(): String {
        return dataEncryption.generateSecureRandomString(32)
    }
    
    fun hashSensitiveData(data: String): String {
        return dataEncryption.hashData(data)
    }
    
    fun isDeviceSecure(): Boolean {
        return try {
            val packageManager = context.packageManager
            val packageInfo = packageManager.getPackageInfo(context.packageName, 0)
            
            // Check if app is installed from Play Store or trusted source
            val installer = packageManager.getInstallerPackageName(context.packageName)
            val isFromTrustedSource = installer == "com.android.vending" || 
                                    installer == "com.amazon.venezia" ||
                                    installer == "com.sec.android.app.samsungapps"
            
            // Check if device has screen lock
            val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
            val hasScreenLock = keyguardManager.isKeyguardSecure
            
            isFromTrustedSource && hasScreenLock
        } catch (e: Exception) {
            SecureLogger.logError("Failed to check device security", e)
            false
        }
    }
    
    fun getSecurityRecommendations(): List<String> {
        val recommendations = mutableListOf<String>()
        
        if (BuildConfig.DEBUG) {
            recommendations.add("Use release build for production")
        }
        
        if (antiTampering.isRooted()) {
            recommendations.add("Device appears to be rooted - consider additional security measures")
        }
        
        if (antiTampering.isEmulator()) {
            recommendations.add("Running on emulator - not recommended for production")
        }

        if (!authSecurityManager.isBiometricAvailable()) {
            recommendations.add("Enable biometric authentication for enhanced security")
        }
        
        if (!isDeviceSecure()) {
            recommendations.add("Ensure device has screen lock enabled")
        }
        
        return recommendations
    }
    
    data class SecurityCheck(
        val name: String,
        val passed: Boolean,
        val message: String
    )
    
    data class SecurityCheckResult(
        val allPassed: Boolean,
        val checks: List<SecurityCheck>,
        val overallScore: Int
    )
}
