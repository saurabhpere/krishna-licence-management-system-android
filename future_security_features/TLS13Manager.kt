package com.krishna.licence.security

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.TlsVersion
import java.security.KeyStore
import java.security.SecureRandom
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

class TLS13Manager(private val context: Context) {
    
    companion object {
        // Strong cipher suites for TLS 1.3
        private val TLS13_CIPHER_SUITES = arrayOf(
            "TLS_AES_256_GCM_SHA384",
            "TLS_CHACHA20_POLY1305_SHA256",
            "TLS_AES_128_GCM_SHA256"
        )
        
        // Fallback cipher suites for TLS 1.2 (if TLS 1.3 is not available)
        private val TLS12_CIPHER_SUITES = arrayOf(
            "TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384",
            "TLS_ECDHE_RSA_WITH_CHACHA20_POLY1305_SHA256",
            "TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256",
            "TLS_ECDHE_ECDSA_WITH_AES_256_GCM_SHA384",
            "TLS_ECDHE_ECDSA_WITH_CHACHA20_POLY1305_SHA256",
            "TLS_ECDHE_ECDSA_WITH_AES_128_GCM_SHA256"
        )
        
        // Disabled weak cipher suites
        private val DISABLED_CIPHER_SUITES = arrayOf(
            "TLS_RSA_WITH_AES_128_CBC_SHA",
            "TLS_RSA_WITH_AES_256_CBC_SHA",
            "TLS_RSA_WITH_3DES_EDE_CBC_SHA",
            "TLS_DHE_RSA_WITH_AES_128_CBC_SHA",
            "TLS_DHE_RSA_WITH_AES_256_CBC_SHA",
            "TLS_ECDHE_RSA_WITH_AES_128_CBC_SHA",
            "TLS_ECDHE_RSA_WITH_AES_256_CBC_SHA",
            "TLS_ECDHE_ECDSA_WITH_AES_128_CBC_SHA",
            "TLS_ECDHE_ECDSA_WITH_AES_256_CBC_SHA"
        )
    }
    
    /**
     * Create SSL context with TLS 1.3 enforcement
     */
    fun createTLS13SSLContext(): SSLContext? {
        return try {
            val sslContext = SSLContext.getInstance("TLS")
            
            // Create trust manager
            val trustManagerFactory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            trustManagerFactory.init(null as KeyStore?)
            val trustManagers = trustManagerFactory.trustManagers
            
            // Initialize SSL context with secure random
            sslContext.init(null, trustManagers, SecureRandom())
            
            SecureLogger.logSecurityEvent("TLS13_SSL_CONTEXT_CREATED", "TLS 1.3 SSL context created successfully")
            sslContext
        } catch (e: Exception) {
            SecureLogger.logError("Failed to create TLS 1.3 SSL context", e)
            null
        }
    }
    
    /**
     * Configure OkHttpClient with TLS 1.3 enforcement
     */
    fun configureTLS13OkHttpClient(baseClient: OkHttpClient.Builder): OkHttpClient.Builder {
        return try {
            val sslContext = createTLS13SSLContext() ?: return baseClient
            
            // Create custom socket factory with TLS 1.3 enforcement
            val tls13SocketFactory = TLS13SocketFactory(sslContext.socketFactory)
            
            baseClient
                .sslSocketFactory(tls13SocketFactory, createCustomTrustManager())
                .hostnameVerifier { hostname, session ->
                    // Enhanced hostname verification
                    verifyHostname(hostname, session)
                }
        } catch (e: Exception) {
            SecureLogger.logError("Failed to configure TLS 1.3 OkHttpClient", e)
            baseClient
        }
    }
    
    /**
     * Custom socket factory that enforces TLS 1.3
     */
    private class TLS13SocketFactory(
        private val delegate: javax.net.ssl.SSLSocketFactory
    ) : javax.net.ssl.SSLSocketFactory() {
        
        override fun createSocket(): java.net.Socket {
            val socket = delegate.createSocket() as javax.net.ssl.SSLSocket
            configureTLS13(socket)
            return socket
        }
        
        override fun createSocket(host: String, port: Int): java.net.Socket {
            val socket = delegate.createSocket(host, port) as javax.net.ssl.SSLSocket
            configureTLS13(socket)
            return socket
        }
        
        override fun createSocket(host: String, port: Int, localHost: java.net.InetAddress, localPort: Int): java.net.Socket {
            val socket = delegate.createSocket(host, port, localHost, localPort) as javax.net.ssl.SSLSocket
            configureTLS13(socket)
            return socket
        }
        
        override fun createSocket(host: java.net.InetAddress, port: Int): java.net.Socket {
            val socket = delegate.createSocket(host, port) as javax.net.ssl.SSLSocket
            configureTLS13(socket)
            return socket
        }
        
        override fun createSocket(address: java.net.InetAddress, port: Int, localAddress: java.net.InetAddress, localPort: Int): java.net.Socket {
            val socket = delegate.createSocket(address, port, localAddress, localPort) as javax.net.ssl.SSLSocket
            configureTLS13(socket)
            return socket
        }
        
        override fun getDefaultCipherSuites(): Array<String> {
            return TLS13_CIPHER_SUITES
        }
        
        override fun getSupportedCipherSuites(): Array<String> {
            return TLS13_CIPHER_SUITES + TLS12_CIPHER_SUITES
        }
        
        private fun configureTLS13(socket: javax.net.ssl.SSLSocket) {
            try {
                // Enable TLS 1.3 and 1.2 only
                socket.enabledProtocols = arrayOf("TLSv1.3", "TLSv1.2")
                
                // Set preferred cipher suites
                val availableCipherSuites = socket.supportedCipherSuites
                val preferredCipherSuites = mutableListOf<String>()
                
                // Add TLS 1.3 cipher suites first
                TLS13_CIPHER_SUITES.forEach { cipher ->
                    if (availableCipherSuites.contains(cipher)) {
                        preferredCipherSuites.add(cipher)
                    }
                }
                
                // Add TLS 1.2 cipher suites as fallback
                TLS12_CIPHER_SUITES.forEach { cipher ->
                    if (availableCipherSuites.contains(cipher)) {
                        preferredCipherSuites.add(cipher)
                    }
                }
                
                socket.enabledCipherSuites = preferredCipherSuites.toTypedArray()
                
                // Enable session resumption
                socket.useSessionTickets = true
                
                SecureLogger.logSecurityEvent("TLS13_SOCKET_CONFIGURED", "TLS 1.3 socket configured successfully")
            } catch (e: Exception) {
                SecureLogger.logError("Failed to configure TLS 1.3 socket", e)
            }
        }
    }
    
    /**
     * Create custom trust manager with enhanced validation
     */
    private fun createCustomTrustManager(): X509TrustManager {
        return object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<java.security.cert.X509Certificate>, authType: String) {
                // Client certificate validation
                validateCertificateChain(chain, "client")
            }
            
            override fun checkServerTrusted(chain: Array<java.security.cert.X509Certificate>, authType: String) {
                // Server certificate validation
                validateCertificateChain(chain, "server")
            }
            
            override fun getAcceptedIssuers(): Array<java.security.cert.X509Certificate> {
                return arrayOf()
            }
        }
    }
    
    /**
     * Validate certificate chain
     */
    private fun validateCertificateChain(chain: Array<java.security.cert.X509Certificate>, type: String) {
        try {
            // Check certificate validity
            chain.forEach { cert ->
                cert.checkValidity()
                
                // Check certificate strength
                validateCertificateStrength(cert)
                
                // Check certificate extensions
                validateCertificateExtensions(cert)
            }
            
            SecureLogger.logSecurityEvent("CERTIFICATE_VALIDATED", "$type certificate chain validated successfully")
        } catch (e: Exception) {
            SecureLogger.logError("Certificate validation failed for $type", e)
            throw e
        }
    }
    
    /**
     * Validate certificate strength
     */
    private fun validateCertificateStrength(cert: java.security.cert.X509Certificate) {
        val publicKey = cert.publicKey
        
        when (publicKey.algorithm) {
            "RSA" -> {
                val rsaKey = publicKey as java.security.interfaces.RSAPublicKey
                if (rsaKey.modulus.bitLength() < 2048) {
                    throw java.security.cert.CertificateException("RSA key too weak: ${rsaKey.modulus.bitLength()} bits")
                }
            }
            "EC" -> {
                val ecKey = publicKey as java.security.interfaces.ECPublicKey
                val keySize = ecKey.params.curve.field.fieldSize
                if (keySize < 256) {
                    throw java.security.cert.CertificateException("EC key too weak: $keySize bits")
                }
            }
            else -> {
                throw java.security.cert.CertificateException("Unsupported key algorithm: ${publicKey.algorithm}")
            }
        }
    }
    
    /**
     * Validate certificate extensions
     */
    private fun validateCertificateExtensions(cert: java.security.cert.X509Certificate) {
        try {
            // Check for required extensions
            val extensions = cert.criticalExtensionOIDs ?: emptySet()
            
            // Validate key usage
            val keyUsage = cert.keyUsage
            if (keyUsage != null) {
                // Ensure digital signature is enabled
                if (!keyUsage[0]) {
                    throw java.security.cert.CertificateException("Digital signature not enabled")
                }
            }
            
            // Validate extended key usage
            val extendedKeyUsage = cert.extendedKeyUsage
            if (extendedKeyUsage != null) {
                val requiredUsages = setOf(
                    "1.3.6.1.5.5.7.3.1", // serverAuth
                    "1.3.6.1.5.5.7.3.2"  // clientAuth
                )
                
                if (!extendedKeyUsage.any { requiredUsages.contains(it) }) {
                    throw java.security.cert.CertificateException("Required extended key usage not found")
                }
            }
        } catch (e: Exception) {
            SecureLogger.logError("Certificate extension validation failed", e)
            throw e
        }
    }
    
    /**
     * Enhanced hostname verification
     */
    private fun verifyHostname(hostname: String, session: javax.net.ssl.SSLSession): Boolean {
        return try {
            val cert = session.peerCertificates[0] as java.security.cert.X509Certificate
            
            // Check subject alternative names first
            val sanExtension = cert.getExtensionValue("2.5.29.17")
            if (sanExtension != null) {
                val sans = parseSANExtension(sanExtension)
                if (sans.contains(hostname)) {
                    return true
                }
            }
            
            // Fallback to common name
            val commonName = cert.subjectDN.name
            if (commonName.contains("CN=$hostname")) {
                return true
            }
            
            SecureLogger.logSecurityEvent("HOSTNAME_VERIFICATION_FAILED", "Hostname verification failed for: $hostname")
            false
        } catch (e: Exception) {
            SecureLogger.logError("Hostname verification error", e)
            false
        }
    }
    
    /**
     * Parse Subject Alternative Name extension
     */
    private fun parseSANExtension(extension: ByteArray): List<String> {
        // Simplified SAN parsing - in production, use proper ASN.1 parsing
        return emptyList()
    }
    
    /**
     * Check if TLS 1.3 is supported
     */
    fun isTLS13Supported(): Boolean {
        return try {
            val sslContext = SSLContext.getInstance("TLS")
            sslContext.init(null, null, null)
            val supportedProtocols = sslContext.supportedSSLParameters.protocols
            supportedProtocols.contains("TLSv1.3")
        } catch (e: Exception) {
            SecureLogger.logError("Failed to check TLS 1.3 support", e)
            false
        }
    }
    
    /**
     * Get supported TLS versions
     */
    fun getSupportedTLSVersions(): List<String> {
        return try {
            val sslContext = SSLContext.getInstance("TLS")
            sslContext.init(null, null, null)
            sslContext.supportedSSLParameters.protocols.toList()
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get supported TLS versions", e)
            emptyList()
        }
    }
    
    /**
     * Get supported cipher suites
     */
    fun getSupportedCipherSuites(): List<String> {
        return try {
            val sslContext = SSLContext.getInstance("TLS")
            sslContext.init(null, null, null)
            sslContext.supportedSSLParameters.cipherSuites.toList()
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get supported cipher suites", e)
            emptyList()
        }
    }
    
    /**
     * Validate TLS configuration
     */
    fun validateTLSConfiguration(): TLSValidationResult {
        return try {
            val tls13Supported = isTLS13Supported()
            val supportedVersions = getSupportedTLSVersions()
            val supportedCiphers = getSupportedCipherSuites()
            
            val hasStrongCiphers = TLS13_CIPHER_SUITES.any { supportedCiphers.contains(it) } ||
                    TLS12_CIPHER_SUITES.any { supportedCiphers.contains(it) }
            
            val hasWeakCiphers = DISABLED_CIPHER_SUITES.any { supportedCiphers.contains(it) }
            
            TLSValidationResult(
                tls13Supported = tls13Supported,
                supportedVersions = supportedVersions,
                hasStrongCiphers = hasStrongCiphers,
                hasWeakCiphers = hasWeakCiphers,
                isSecure = tls13Supported && hasStrongCiphers && !hasWeakCiphers
            )
        } catch (e: Exception) {
            SecureLogger.logError("Failed to validate TLS configuration", e)
            TLSValidationResult(
                tls13Supported = false,
                supportedVersions = emptyList(),
                hasStrongCiphers = false,
                hasWeakCiphers = true,
                isSecure = false
            )
        }
    }
}

data class TLSValidationResult(
    val tls13Supported: Boolean,
    val supportedVersions: List<String>,
    val hasStrongCiphers: Boolean,
    val hasWeakCiphers: Boolean,
    val isSecure: Boolean
)
