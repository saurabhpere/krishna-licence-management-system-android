package com.krishna.licence.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.security.crypto.EncryptedFile
import androidx.security.crypto.MasterKey
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class DataEncryption(private val context: Context) {
    
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()
    
    fun encryptString(plaintext: String): String {
        return try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext.toByteArray())
            
            // Combine IV and ciphertext
            val encryptedData = iv + ciphertext
            android.util.Base64.encodeToString(encryptedData, android.util.Base64.DEFAULT)
        } catch (e: Exception) {
            SecureLogger.logError("Failed to encrypt string", e)
            throw SecurityException("Encryption failed", e)
        }
    }
    
    fun decryptString(encryptedText: String): String {
        return try {
            val secretKey = getOrCreateSecretKey()
            val encryptedData = android.util.Base64.decode(encryptedText, android.util.Base64.DEFAULT)
            
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = encryptedData.sliceArray(0..11) // First 12 bytes are IV
            val ciphertext = encryptedData.sliceArray(12 until encryptedData.size)
            
            val spec = GCMParameterSpec(128, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
            
            String(cipher.doFinal(ciphertext))
        } catch (e: Exception) {
            SecureLogger.logError("Failed to decrypt string", e)
            throw SecurityException("Decryption failed", e)
        }
    }
    
    fun encryptFile(inputFile: File, outputFile: File) {
        try {
            val encryptedFile = EncryptedFile.Builder(
                context,
                outputFile,
                masterKey,
                EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
            ).build()
            
            val inputStream = inputFile.inputStream()
            val outputStream = encryptedFile.openFileOutput()
            
            inputStream.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to encrypt file", e)
            throw SecurityException("File encryption failed", e)
        }
    }
    
    fun decryptFile(encryptedFile: File, outputFile: File) {
        try {
            val encryptedFileObj = EncryptedFile.Builder(
                context,
                encryptedFile,
                masterKey,
                EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
            ).build()
            
            val inputStream = encryptedFileObj.openFileInput()
            val outputStream = outputFile.outputStream()
            
            inputStream.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to decrypt file", e)
            throw SecurityException("File decryption failed", e)
        }
    }
    
    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)
        
        val keyAlias = "KrishnaLicenceDataKey"
        
        if (!keyStore.containsAlias(keyAlias)) {
            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val keyGenParameterSpec = KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false)
                .build()
            
            keyGenerator.init(keyGenParameterSpec)
            keyGenerator.generateKey()
        }
        
        return keyStore.getKey(keyAlias, null) as SecretKey
    }
    
    fun hashData(data: String, salt: String? = null): String {
        val messageDigest = java.security.MessageDigest.getInstance("SHA-256")
        val saltedData = if (salt != null) data + salt else data
        val hashBytes = messageDigest.digest(saltedData.toByteArray())
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
    
    fun generateSecureRandomBytes(length: Int): ByteArray {
        val bytes = ByteArray(length)
        java.security.SecureRandom().nextBytes(bytes)
        return bytes
    }
    
    fun generateSecureRandomString(length: Int): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        val random = java.security.SecureRandom()
        return (1..length)
            .map { chars[random.nextInt(chars.length)] }
            .joinToString("")
    }
}
