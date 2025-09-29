package com.krishna.licence.security

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class RedirectHandlerInterceptor : Interceptor {
    
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        
        // Handle HTTP 307 redirects specifically
        if (response.code == 307) {
            SecureLogger.logSecurityEvent("HTTP_307_REDIRECT", "Received 307 redirect for ${request.url}")
            
            // Log the redirect location
            val location = response.header("Location")
            if (location != null) {
                SecureLogger.logSecurityEvent("REDIRECT_LOCATION", "Redirecting to: $location")
            }
            
            // Check if the redirect is to a different protocol (HTTP vs HTTPS)
            if (location != null) {
                val originalProtocol = request.url.scheme
                val redirectProtocol = if (location.startsWith("https://")) "https" else "http"
                
                if (originalProtocol != redirectProtocol) {
                    SecureLogger.logSecurityEvent("PROTOCOL_REDIRECT", "Protocol changed from $originalProtocol to $redirectProtocol")
                }
            }
        }
        
        // Handle other redirect codes
        if (response.code in 300..399) {
            SecureLogger.logSecurityEvent("HTTP_REDIRECT", "Received ${response.code} redirect for ${request.url}")
        }
        
        return response
    }
}
