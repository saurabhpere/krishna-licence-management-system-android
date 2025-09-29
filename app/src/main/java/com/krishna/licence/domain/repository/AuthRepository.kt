package com.krishna.licence.domain.repository

import com.krishna.licence.data.local.TokenStorage
import com.krishna.licence.data.remote.SecureApiService
import com.krishna.licence.domain.model.AuthResponse
import com.krishna.licence.domain.model.LoginRequest
import com.krishna.licence.domain.model.SignupRequest
import com.krishna.licence.security.InputValidator
import com.krishna.licence.security.AuthSecurityManager
import com.krishna.licence.security.SecureLogger
import com.krishna.licence.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
  private val secureApi: SecureApiService,
  private val tokenStorage: TokenStorage,
  private val authSecurityManager: AuthSecurityManager
) {
  suspend fun login(email: String, password: String): AuthResponse {
    // In debug mode, only do basic email validation
    if (BuildConfig.DEBUG) {
      if (!InputValidator.isValidEmail(email)) {
        throw IllegalArgumentException("Invalid email format")
      }
    } else {
      // In release mode, do full validation
      if (!InputValidator.isValidEmail(email)) {
        throw IllegalArgumentException("Invalid email format")
      }
      
      val passwordValidation = InputValidator.isValidPassword(password)
      if (!passwordValidation.isValid) {
        throw IllegalArgumentException(passwordValidation.message)
      }
      
      // Check for injection attacks
      if (InputValidator.containsSqlInjection(email) || InputValidator.containsXss(email)) {
        throw SecurityException("Invalid input detected")
      }
    }
    
    // Sanitize inputs
    val sanitizedEmail = InputValidator.sanitizeInput(email)
    
    val res = secureApi.customerLogin(LoginRequest(sanitizedEmail, password))
    val auth = res.data ?: error(res.error ?: "Login failed")
    
    // Store tokens (validation is handled in SecureApiService)
    auth.token?.let { token ->
      tokenStorage.setToken(token)
      SecureLogger.logAuthenticationAttempt(sanitizedEmail, true)
    }
    
    val apiKey = auth.apiKey ?: auth.customer?.apiKey
    apiKey?.let { key ->
      tokenStorage.setApiKey(key)
    }
    
    return auth
  }

  suspend fun signup(email: String, password: String, name: String, phone: String?): AuthResponse {
    // In debug mode, only do basic email validation
    if (BuildConfig.DEBUG) {
      if (!InputValidator.isValidEmail(email)) {
        throw IllegalArgumentException("Invalid email format")
      }
    } else {
      // In release mode, do full validation
      if (!InputValidator.isValidEmail(email)) {
        throw IllegalArgumentException("Invalid email format")
      }
      
      val passwordValidation = InputValidator.isValidPassword(password)
      if (!passwordValidation.isValid) {
        throw IllegalArgumentException(passwordValidation.message)
      }
      
      val nameValidation = InputValidator.isValidName(name)
      if (!nameValidation.isValid) {
        throw IllegalArgumentException(nameValidation.message)
      }
      
      val phoneValidation = InputValidator.isValidPhone(phone)
      if (!phoneValidation.isValid) {
        throw IllegalArgumentException(phoneValidation.message)
      }
      
      // Check for injection attacks
      val allInputs = listOfNotNull(email, name, phone)
      if (allInputs.any { InputValidator.containsSqlInjection(it) || InputValidator.containsXss(it) }) {
        throw SecurityException("Invalid input detected")
      }
    }
    
    // Sanitize inputs
    val sanitizedEmail = InputValidator.sanitizeInput(email)
    val sanitizedName = InputValidator.sanitizeInput(name)
    val sanitizedPhone = phone?.let { InputValidator.sanitizeInput(it) }
    
    val res = secureApi.customerSignup(SignupRequest(sanitizedEmail, password, sanitizedName, sanitizedPhone))
    val auth = res.data ?: error(res.error ?: "Signup failed")
    
    // Store tokens (validation is handled in SecureApiService)
    auth.token?.let { token ->
      tokenStorage.setToken(token)
      SecureLogger.logAuthenticationAttempt(sanitizedEmail, true)
    }
    
    val apiKey = auth.apiKey ?: auth.customer?.apiKey
    apiKey?.let { key ->
      tokenStorage.setApiKey(key)
    }
    
    return auth
  }

  suspend fun getProfile(): AuthResponse {
    val res = secureApi.getProfile()
    val auth = res.data ?: error(res.error ?: "Profile fetch failed")
    // Update stored API key if present (either top-level or nested under customer)
    val apiKey = auth.apiKey ?: auth.customer?.apiKey
    apiKey?.let { tokenStorage.setApiKey(it) }
    return auth
  }

  suspend fun sdkLogin(email: String, password: String): AuthResponse {
    // In debug mode, only do basic email validation
    if (BuildConfig.DEBUG) {
      if (!InputValidator.isValidEmail(email)) {
        throw IllegalArgumentException("Invalid email format")
      }
    } else {
      // In release mode, do full validation
      if (!InputValidator.isValidEmail(email)) {
        throw IllegalArgumentException("Invalid email format")
      }
      
      val passwordValidation = InputValidator.isValidPassword(password)
      if (!passwordValidation.isValid) {
        throw IllegalArgumentException(passwordValidation.message)
      }
      
      // Check for injection attacks
      if (InputValidator.containsSqlInjection(email) || InputValidator.containsXss(email)) {
        throw SecurityException("Invalid input detected")
      }
    }
    
    // Sanitize inputs
    val sanitizedEmail = InputValidator.sanitizeInput(email)
    
    val res = secureApi.sdkLogin(LoginRequest(sanitizedEmail, password))
    val auth = res.data ?: error(res.error ?: "SDK login failed")
    
    // Store tokens (validation is handled in SecureApiService)
    auth.token?.let { token ->
      tokenStorage.setToken(token)
      SecureLogger.logAuthenticationAttempt(sanitizedEmail, true)
    }
    
    val apiKey = auth.apiKey ?: auth.customer?.apiKey
    apiKey?.let { key ->
      tokenStorage.setApiKey(key)
    }
    
    return auth
  }

  suspend fun logout() {
    tokenStorage.clearAll()
  }
}

