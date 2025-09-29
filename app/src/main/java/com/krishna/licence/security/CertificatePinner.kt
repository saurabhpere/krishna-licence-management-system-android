package com.krishna.licence.security

import okhttp3.CertificatePinner
import okhttp3.OkHttpClient
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.io.ByteArrayInputStream
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

object CertificatePinner {
    
    // For production, replace with your actual certificate pins
    private const val PRODUCTION_PIN = "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="
    private const val STAGING_PIN = "sha256/BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB="
    
    fun createCertificatePinner(): okhttp3.CertificatePinner {
        return okhttp3.CertificatePinner.Builder()
            // Add your server's certificate pins here
            // Example: .add("yourdomain.com", "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
            // For development, you can get the pin using: openssl s_client -connect yourdomain.com:443 -servername yourdomain.com | openssl x509 -pubkey -noout | openssl rsa -pubin -outform der | openssl dgst -sha256 -binary | openssl enc -base64
            .build()
    }
    
    fun createSecureOkHttpClient(
        certificatePinner: CertificatePinner,
        authInterceptor: okhttp3.Interceptor,
        networkLoggerInterceptor: okhttp3.Interceptor
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .certificatePinner(certificatePinner)
            .addInterceptor(networkLoggerInterceptor)
            .addInterceptor(RedirectHandlerInterceptor())  // Add redirect handler
            .addInterceptor(authInterceptor)
            .addInterceptor(SecurityHeadersInterceptor())
            .addInterceptor(ResponseValidationInterceptor())
            .followRedirects(true)  // Enable redirect following
            .followSslRedirects(true)  // Enable SSL redirect following
            .build()
    }
}
