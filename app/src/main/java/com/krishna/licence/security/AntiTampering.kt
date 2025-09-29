package com.krishna.licence.security

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import com.krishna.licence.BuildConfig
import java.security.MessageDigest

object AntiTampering {
    
    fun checkAppIntegrity(context: Context): Boolean {
        return try {
            // Check if app is debuggable in release build
            if (!BuildConfig.DEBUG && isDebuggable(context)) {
                SecureLogger.logSecurityEvent("TAMPERING_DETECTED", "App is debuggable in release build")
                return false
            }
            
            // Check for root detection
            if (isRooted()) {
                SecureLogger.logSecurityEvent("TAMPERING_DETECTED", "Device appears to be rooted")
                return false
            }
            
            // Check for emulator
            if (isEmulator()) {
                SecureLogger.logSecurityEvent("TAMPERING_DETECTED", "Running on emulator")
                return false
            }
            
            // Check for hooking frameworks
            if (isHooked()) {
                SecureLogger.logSecurityEvent("TAMPERING_DETECTED", "Hooking framework detected")
                return false
            }
            
            true
        } catch (e: Exception) {
            SecureLogger.logError("Anti-tampering check failed", e)
            false
        }
    }
    
    private fun isDebuggable(context: Context): Boolean {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_ACTIVITIES
            )
            (packageInfo.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        } catch (e: Exception) {
            false
        }
    }
    
    fun isRooted(): Boolean {
        val rootPaths = arrayOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/su/bin/su"
        )
        
        return rootPaths.any { path ->
            try {
                java.io.File(path).exists()
            } catch (e: Exception) {
                false
            }
        }
    }
    
    fun isEmulator(): Boolean {
        return Build.FINGERPRINT.startsWith("generic") ||
                Build.FINGERPRINT.startsWith("unknown") ||
                Build.MODEL.contains("google_sdk") ||
                Build.MODEL.contains("Emulator") ||
                Build.MODEL.contains("Android SDK built for x86") ||
                Build.MANUFACTURER.contains("Genymotion") ||
                (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic")) ||
                "google_sdk" == Build.PRODUCT
    }
    
    fun isHooked(): Boolean {
        return try {
            // Check for common hooking frameworks
            val hookingFrameworks = arrayOf(
                "de.robv.android.xposed.XposedBridge",
                "de.robv.android.xposed.XposedHelpers",
                "com.saurik.substrate.MS$2$1",
                "com.saurik.substrate.MS",
                "com.zhenxiang.superuser",
                "com.noshufou.android.su",
                "com.thirdparty.superuser",
                "eu.chainfire.supersu",
                "com.koushikdutta.superuser",
                "com.kingroot.kinguser",
                "com.kingo.root",
                "com.smedialink.oneclickroot",
                "com.zhiqupk.root.global",
                "com.alephzain.framaroot"
            )
            
            hookingFrameworks.any { className ->
                try {
                    Class.forName(className)
                    true
                } catch (e: ClassNotFoundException) {
                    false
                }
            }
        } catch (e: Exception) {
            false
        }
    }
    
    fun getAppSignature(context: Context): String? {
        return try {
            // Try multiple approaches to get the signature
            val signature = getSignatureWithFallback(context)
            signature?.let { sig ->
                val md = MessageDigest.getInstance("SHA-256")
                md.update(sig.toByteArray())
                val digest = md.digest()
                digest.joinToString("") { "%02x".format(it) }
            }
        } catch (e: SecurityException) {
            // In release builds, signature access might be restricted
            SecureLogger.logSecurityEvent("SIGNATURE_ACCESS_RESTRICTED", "Signature access restricted in release build")
            // Return a default signature for release builds to avoid blocking login
            "release_build_signature_placeholder"
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get app signature", e)
            // Return a default signature to avoid blocking login
            "default_signature_placeholder"
        }
    }
    
    private fun getSignatureWithFallback(context: Context): android.content.pm.Signature? {
        return try {
            // First try: Use GET_SIGNING_CERTIFICATES for API 28+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val packageInfo = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                packageInfo.signingInfo?.apkContentsSigners?.firstOrNull()
            } else {
                // For older APIs, use GET_SIGNATURES
                @Suppress("DEPRECATION")
                val packageInfo = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                @Suppress("DEPRECATION")
                packageInfo.signatures?.firstOrNull()
            }
        } catch (e: Exception) {
            // Fallback: Try with GET_SIGNATURES even on newer APIs
            try {
                @Suppress("DEPRECATION")
                val packageInfo = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                @Suppress("DEPRECATION")
                packageInfo.signatures?.firstOrNull()
            } catch (e2: Exception) {
                SecureLogger.logError("All signature retrieval methods failed", e2)
                null
            }
        }
    }
}
