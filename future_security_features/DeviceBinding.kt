package com.krishna.licence.security

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class DeviceBinding(private val context: Context) {
    
    private val keyStore = KeyStore.getInstance("AndroidKeyStore")
    
    init {
        keyStore.load(null)
    }
    
    /**
     * Get device fingerprint combining multiple device identifiers
     */
    fun getDeviceFingerprint(): String {
        val fingerprint = StringBuilder()
        
        // Android ID (most reliable)
        fingerprint.append(getAndroidId())
        
        // Device model and manufacturer
        fingerprint.append(Build.MANUFACTURER)
        fingerprint.append(Build.MODEL)
        
        // IMEI (if available and permission granted)
        if (hasPhonePermission()) {
            getImei()?.let { fingerprint.append(it) }
        }
        
        // SIM serial (if available and permission granted)
        if (hasPhonePermission()) {
            getSimSerial()?.let { fingerprint.append(it) }
        }
        
        // Device serial (if available)
        getDeviceSerial()?.let { fingerprint.append(it) }
        
        // Generate hash of the fingerprint
        return hashDeviceFingerprint(fingerprint.toString())
    }
    
    /**
     * Get Android ID (most reliable device identifier)
     */
    private fun getAndroidId(): String {
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    }
    
    /**
     * Get IMEI if permission is granted
     */
    private fun getImei(): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
                telephonyManager.imei
            } else {
                val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
                telephonyManager.deviceId
            }
        } catch (e: SecurityException) {
            SecureLogger.logSecurityEvent("IMEI_ACCESS_DENIED", "IMEI access denied: ${e.message}")
            null
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get IMEI", e)
            null
        }
    }
    
    /**
     * Get SIM serial number if permission is granted
     */
    private fun getSimSerial(): String? {
        return try {
            val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            telephonyManager.simSerialNumber
        } catch (e: SecurityException) {
            SecureLogger.logSecurityEvent("SIM_ACCESS_DENIED", "SIM access denied: ${e.message}")
            null
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get SIM serial", e)
            null
        }
    }
    
    /**
     * Get device serial number
     */
    private fun getDeviceSerial(): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Build.getSerial()
            } else {
                @Suppress("DEPRECATION")
                Build.SERIAL
            }
        } catch (e: SecurityException) {
            SecureLogger.logSecurityEvent("SERIAL_ACCESS_DENIED", "Serial access denied: ${e.message}")
            null
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get device serial", e)
            null
        }
    }
    
    /**
     * Check if app has phone permission
     */
    private fun hasPhonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Generate device-specific key pair for device binding
     */
    fun generateDeviceKeyPair(): KeyPair? {
        return try {
            val keyPairGenerator = KeyPairGenerator.getInstance("EC", "AndroidKeyStore")
            val keyGenParameterSpec = android.security.keystore.KeyGenParameterSpec.Builder(
                "KrishnaDeviceKey",
                android.security.keystore.KeyProperties.PURPOSE_SIGN or android.security.keystore.KeyProperties.PURPOSE_VERIFY
            )
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(android.security.keystore.KeyProperties.DIGEST_SHA256)
                .setUserAuthenticationRequired(false)
                .setInvalidatedByBiometricEnrollment(false)
                .build()
            
            keyPairGenerator.initialize(keyGenParameterSpec)
            keyPairGenerator.generateKeyPair()
        } catch (e: Exception) {
            SecureLogger.logError("Failed to generate device key pair", e)
            null
        }
    }
    
    /**
     * Get existing device key pair
     */
    fun getDeviceKeyPair(): KeyPair? {
        return try {
            val privateKey = keyStore.getKey("KrishnaDeviceKey", null) as? PrivateKey
            val publicKey = keyStore.getCertificate("KrishnaDeviceKey")?.publicKey as? PublicKey
            
            if (privateKey != null && publicKey != null) {
                KeyPair(publicKey, privateKey)
            } else {
                null
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get device key pair", e)
            null
        }
    }
    
    /**
     * Sign data with device private key
     */
    fun signWithDeviceKey(data: String): String? {
        return try {
            val keyPair = getDeviceKeyPair() ?: return null
            val signature = java.security.Signature.getInstance("SHA256withECDSA")
            signature.initSign(keyPair.private)
            signature.update(data.toByteArray())
            val signatureBytes = signature.sign()
            android.util.Base64.encodeToString(signatureBytes, android.util.Base64.NO_WRAP)
        } catch (e: Exception) {
            SecureLogger.logError("Failed to sign with device key", e)
            null
        }
    }
    
    /**
     * Verify signature with device public key
     */
    fun verifyDeviceSignature(data: String, signature: String): Boolean {
        return try {
            val keyPair = getDeviceKeyPair() ?: return false
            val sig = java.security.Signature.getInstance("SHA256withECDSA")
            sig.initVerify(keyPair.public)
            sig.update(data.toByteArray())
            val signatureBytes = android.util.Base64.decode(signature, android.util.Base64.NO_WRAP)
            sig.verify(signatureBytes)
        } catch (e: Exception) {
            SecureLogger.logError("Failed to verify device signature", e)
            false
        }
    }
    
    /**
     * Generate device binding token
     */
    fun generateDeviceBindingToken(): String {
        val fingerprint = getDeviceFingerprint()
        val timestamp = System.currentTimeMillis()
        val nonce = generateNonce()
        
        val tokenData = "$fingerprint:$timestamp:$nonce"
        val signature = signWithDeviceKey(tokenData)
        
        return if (signature != null) {
            "$tokenData:$signature"
        } else {
            // Fallback to hashed token
            hashDeviceFingerprint(tokenData)
        }
    }
    
    /**
     * Validate device binding token
     */
    fun validateDeviceBindingToken(token: String): Boolean {
        return try {
            val parts = token.split(":")
            if (parts.size < 4) return false
            
            val fingerprint = parts[0]
            val timestamp = parts[1].toLongOrNull() ?: return false
            val nonce = parts[2]
            val signature = parts[3]
            
            // Check if token is not too old (24 hours)
            val currentTime = System.currentTimeMillis()
            if (currentTime - timestamp > 24 * 60 * 60 * 1000) {
                return false
            }
            
            // Verify signature
            val tokenData = "$fingerprint:$timestamp:$nonce"
            verifyDeviceSignature(tokenData, signature)
        } catch (e: Exception) {
            SecureLogger.logError("Failed to validate device binding token", e)
            false
        }
    }
    
    /**
     * Hash device fingerprint for secure storage
     */
    private fun hashDeviceFingerprint(fingerprint: String): String {
        val messageDigest = java.security.MessageDigest.getInstance("SHA-256")
        val hashBytes = messageDigest.digest(fingerprint.toByteArray())
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
    
    /**
     * Generate secure nonce
     */
    private fun generateNonce(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }
    
    /**
     * Check if device is bound (has valid key pair and fingerprint)
     */
    fun isDeviceBound(): Boolean {
        val keyPair = getDeviceKeyPair()
        val fingerprint = getDeviceFingerprint()
        return keyPair != null && fingerprint.isNotBlank()
    }
    
    /**
     * Initialize device binding (generate keys and fingerprint)
     */
    fun initializeDeviceBinding(): Boolean {
        return try {
            // Generate device key pair if not exists
            if (getDeviceKeyPair() == null) {
                generateDeviceKeyPair()
            }
            
            // Verify fingerprint can be generated
            val fingerprint = getDeviceFingerprint()
            fingerprint.isNotBlank()
        } catch (e: Exception) {
            SecureLogger.logError("Failed to initialize device binding", e)
            false
        }
    }
}
