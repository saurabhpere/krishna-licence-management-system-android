package com.krishna.licence.security

import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class ResponseValidationInterceptor : Interceptor {
    
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        
        // Validate response
        validateResponse(response)
        
        return response
    }
    
    private fun validateResponse(response: Response) {
        // Check for suspicious response patterns
        val contentType = response.header("Content-Type")
        
        // Ensure we're getting JSON responses for API calls
        if (response.request.url.encodedPath.contains("/api/") || 
            response.request.url.encodedPath.contains("/sdk/")) {
            if (contentType?.contains("application/json") != true) {
                throw SecurityException("Unexpected content type for API response: $contentType")
            }
        }
        
        // Check for suspicious response codes
        when (response.code) {
            401 -> {
                // Unauthorized - token might be invalid
                android.util.Log.w("Security", "Unauthorized response received")
            }
            403 -> {
                // Forbidden - insufficient permissions
                android.util.Log.w("Security", "Forbidden response received")
            }
            429 -> {
                // Rate limited
                android.util.Log.w("Security", "Rate limited response received")
            }
            in 500..599 -> {
                // Server errors
                android.util.Log.e("Security", "Server error response: ${response.code}")
            }
        }
        
        // Check response size (prevent potential DoS)
        val contentLength = response.header("Content-Length")?.toLongOrNull()
        if (contentLength != null && contentLength > MAX_RESPONSE_SIZE) {
            throw SecurityException("Response too large: $contentLength bytes")
        }
    }
    
    companion object {
        private const val MAX_RESPONSE_SIZE = 10 * 1024 * 1024L // 10MB
    }
}
