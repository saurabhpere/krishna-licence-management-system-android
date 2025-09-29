package com.krishna.licence.core

import com.krishna.licence.security.SecureLogger
import okhttp3.Interceptor
import okhttp3.Response

class NetworkLoggerInterceptor : Interceptor {
  override fun intercept(chain: Interceptor.Chain): Response {
    val request = chain.request()
    val startNs = System.nanoTime()
    
    // Log request using secure logger
    SecureLogger.d("Network", "→ ${request.method} ${request.url}")
    
    // Log headers (already redacted by SecureLogger)
    request.headers.forEach { (name, value) ->
      SecureLogger.v("Network", "  $name: $value")
    }

    return try {
      val response = chain.proceed(request)
      val tookMs = (System.nanoTime() - startNs) / 1_000_000
      
      // Log response using secure logger
      SecureLogger.logApiCall(
        endpoint = request.url.encodedPath,
        method = request.method,
        responseCode = response.code
      )
      
      response
    } catch (e: Exception) {
      val tookMs = (System.nanoTime() - startNs) / 1_000_000
      SecureLogger.logError("✖ ${request.method} ${request.url} (${tookMs}ms): ${e.message}", e)
      throw e
    }
  }
}

