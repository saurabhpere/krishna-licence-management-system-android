package com.krishna.licence.core

import android.content.Context
import com.krishna.licence.data.local.TokenStorage
import com.krishna.licence.security.CertificatePinner
import com.krishna.licence.security.AuthSecurityManager
import com.krishna.licence.security.SecurityManager
import com.krishna.licence.security.NativeSecrets
import com.krishna.licence.security.SecureLogger
import com.krishna.licence.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.krishna.licence.data.remote.ApiService
import com.krishna.licence.data.remote.SecureApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

  @Provides
  @Singleton
  fun provideMoshi(): Moshi = Moshi.Builder()
    .add(KotlinJsonAdapterFactory())
    .build()

  @Provides
  @Singleton
  fun provideTokenStorage(@ApplicationContext context: Context): TokenStorage = TokenStorage(context)

  @Provides
  @Singleton
  fun provideAuthSecurityManager(@ApplicationContext context: Context): AuthSecurityManager = AuthSecurityManager(context)

  @Provides
  @Singleton
  fun provideSecurityManager(@ApplicationContext context: Context): SecurityManager = SecurityManager(context)

  @Provides
  @Singleton
  fun provideAuthInterceptor(tokenStorage: TokenStorage, authSecurityManager: AuthSecurityManager): Interceptor = Interceptor { chain ->
    val original = chain.request()
    val builder = original.newBuilder()

    try {
      // Get header names from native secrets
      val authHeader = NativeSecrets.getValidatedAuthHeader()
      val bearerPrefix = NativeSecrets.getValidatedBearerPrefix()
      val apiKeyHeader = NativeSecrets.getValidatedApiKeyHeader()

      // Attach JWT if available and valid
      val token = tokenStorage.getTokenBlocking()
      if (!token.isNullOrBlank() && authSecurityManager.validateTokenFormat(token)) {
        if (authSecurityManager.isTokenExpired(token)) {
          // Token expired, clear it - use blocking version for interceptor
          // Note: In a real app, you might want to handle this differently
          // For now, we'll just not add the expired token to headers
        } else {
          val authHeaderName = authHeader ?: "Authorization"
          val bearerPrefixValue = bearerPrefix ?: "Bearer "
          builder.addHeader(authHeaderName, "$bearerPrefixValue$token")
        }
      }

      // Attach API Key if available and valid
      val apiKey = tokenStorage.getApiKeyBlocking()
      if (!apiKey.isNullOrBlank() && authSecurityManager.validateApiKeyFormat(apiKey)) {
        val apiKeyHeaderName = apiKeyHeader ?: "X-API-Key"
        builder.addHeader(apiKeyHeaderName, apiKey)
      }
    } catch (e: Exception) {
      SecureLogger.logError("Failed to get native secrets for headers", e)
      // Fallback to default headers if native secrets fail
      val token = tokenStorage.getTokenBlocking()
      if (!token.isNullOrBlank() && authSecurityManager.validateTokenFormat(token)) {
        if (!authSecurityManager.isTokenExpired(token)) {
          builder.addHeader("Authorization", "Bearer $token")
        }
      }
      
      val apiKey = tokenStorage.getApiKeyBlocking()
      if (!apiKey.isNullOrBlank() && authSecurityManager.validateApiKeyFormat(apiKey)) {
        builder.addHeader("X-API-Key", apiKey)
      }
    }

    chain.proceed(builder.build())
  }

  @Provides
  @Singleton
  fun provideOkHttpClient(authInterceptor: Interceptor): OkHttpClient {
    val logging = HttpLoggingInterceptor().apply { 
      level = if (BuildConfig.DEBUG) {
        HttpLoggingInterceptor.Level.BODY
      } else {
        HttpLoggingInterceptor.Level.NONE
      }
    }
    
    val certificatePinner = CertificatePinner.createCertificatePinner()
    
    return CertificatePinner.createSecureOkHttpClient(
      certificatePinner = certificatePinner,
      authInterceptor = authInterceptor,
      networkLoggerInterceptor = NetworkLoggerInterceptor()
    ).newBuilder()
      .addInterceptor(logging)
      .build()
  }

  @Provides
  @Singleton
  fun provideRetrofit(client: OkHttpClient, moshi: Moshi, @ApplicationContext context: Context): Retrofit {
    val baseUrl = try {
      // Get base URL from native secrets
      val secureUrl = NativeSecrets.getSecureBaseUrl()
      if (secureUrl != null) {
        secureUrl
      } else {
        SecureLogger.logSecurityEvent("FALLBACK_URL_USED", "Native secrets failed, using fallback")
        // Fallback URL for development (should be removed in production)
        "http://192.168.1.41:8080/"
      }
    } catch (e: Exception) {
      SecureLogger.logError("Failed to get base URL from native secrets", e)
      // Fallback URL for development (should be removed in production)
      "http://192.168.1.41:8080/"
    }
    
    return Retrofit.Builder()
      .baseUrl(baseUrl)
      .client(client)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
  }

  @Provides
  @Singleton
  fun provideApiService(retrofit: Retrofit): ApiService = retrofit.create(ApiService::class.java)

  @Provides
  @Singleton
  fun provideSecureApiService(apiService: ApiService, authSecurityManager: AuthSecurityManager): SecureApiService = 
    SecureApiService(apiService, authSecurityManager)
}

