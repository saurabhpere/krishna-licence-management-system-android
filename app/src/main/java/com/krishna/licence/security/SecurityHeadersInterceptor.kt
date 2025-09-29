package com.krishna.licence.security

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class SecurityHeadersInterceptor : Interceptor {
    
    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        
        val requestBuilder = originalRequest.newBuilder()
            .addHeader("User-Agent", "KrishnaLicence/1.0")
            .addHeader("Accept", "application/json")
            .addHeader("Content-Type", "application/json")
            .addHeader("X-Requested-With", "XMLHttpRequest")
            .addHeader("Cache-Control", "no-cache, no-store, must-revalidate")
            .addHeader("Pragma", "no-cache")
            .addHeader("Expires", "0")
        
        val response = chain.proceed(requestBuilder.build())
        
        // Validate response headers for security
        validateResponseHeaders(response)
        
        return response
    }
    
    private fun validateResponseHeaders(response: Response) {
        val headers = response.headers
        
        // Check for security headers
        val securityHeaders = listOf(
            "Strict-Transport-Security",
            "X-Content-Type-Options",
            "X-Frame-Options",
            "X-XSS-Protection"
        )
        
        // Log missing security headers (in production, you might want to handle this differently)
        securityHeaders.forEach { header ->
            if (headers[header] == null) {
                android.util.Log.w("Security", "Missing security header: $header")
            }
        }
    }
}
