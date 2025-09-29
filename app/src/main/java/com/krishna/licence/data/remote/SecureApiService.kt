package com.krishna.licence.data.remote

import com.krishna.licence.domain.model.*
import com.krishna.licence.security.SecureLogger
import com.krishna.licence.security.InputValidator
import com.krishna.licence.security.AuthSecurityManager
import com.krishna.licence.BuildConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecureApiService @Inject constructor(
    private val apiService: ApiService,
    private val authSecurityManager: AuthSecurityManager
) {
    
    suspend fun customerLogin(request: LoginRequest): ApiEnvelope<AuthResponse> {
        return try {
            // Validate request data
            validateLoginRequest(request)
            
            // Log the attempt
            SecureLogger.logAuthenticationAttempt(request.email, false)
            
            // Make the API call
            val response = apiService.customerLogin(request)
            
            // Validate response
            validateAuthResponse(response)
            
            // Log success
            SecureLogger.logAuthenticationAttempt(request.email, true)
            
            response
        } catch (e: Exception) {
            SecureLogger.logError("Customer login failed", e)
            throw e
        }
    }
    
    suspend fun customerSignup(request: SignupRequest): ApiEnvelope<AuthResponse> {
        return try {
            // Validate request data
            validateSignupRequest(request)
            
            // Log the attempt
            SecureLogger.logSecurityEvent("SIGNUP_ATTEMPT", "Email: ${request.email}")
            
            // Make the API call
            val response = apiService.customerSignup(request)
            
            // Validate response
            validateAuthResponse(response)
            
            // Log success
            SecureLogger.logSecurityEvent("SIGNUP_SUCCESS", "Email: ${request.email}")
            
            response
        } catch (e: Exception) {
            SecureLogger.logError("Customer signup failed", e)
            throw e
        }
    }
    
    suspend fun sdkLogin(request: LoginRequest): ApiEnvelope<AuthResponse> {
        return try {
            // Validate request data
            validateLoginRequest(request)
            
            // Log the attempt
            SecureLogger.logSecurityEvent("SDK_LOGIN_ATTEMPT", "Email: ${request.email}")
            
            // Make the API call
            val response = apiService.sdkLogin(request)
            
            // Validate response
            validateAuthResponse(response)
            
            // Log success
            SecureLogger.logSecurityEvent("SDK_LOGIN_SUCCESS", "Email: ${request.email}")
            
            response
        } catch (e: Exception) {
            SecureLogger.logError("SDK login failed", e)
            throw e
        }
    }
    
    suspend fun getProfile(): ApiEnvelope<AuthResponse> {
        return try {
            SecureLogger.logSecurityEvent("PROFILE_REQUEST", "Fetching user profile")
            
            val response = apiService.getProfile()
            
            // Validate response
            validateAuthResponse(response)
            
            SecureLogger.logSecurityEvent("PROFILE_SUCCESS", "Profile fetched successfully")
            
            response
        } catch (e: Exception) {
            SecureLogger.logError("Profile fetch failed", e)
            throw e
        }
    }
    
    suspend fun requestSubscription(request: SubscriptionRequest): ApiEnvelope<Subscription> {
        return try {
            // Validate request data
            validateSubscriptionRequest(request)
            
            SecureLogger.logSecurityEvent("SUBSCRIPTION_REQUEST", "Pack ID: ${request.packId}")
            
            val response = apiService.requestSubscription(request)
            
            // Validate response
            validateSubscriptionResponse(response)
            
            SecureLogger.logSecurityEvent("SUBSCRIPTION_REQUEST_SUCCESS", "Pack ID: ${request.packId}")
            
            response
        } catch (e: Exception) {
            SecureLogger.logError("Subscription request failed", e)
            throw e
        }
    }
    
    suspend fun getCurrentSubscription(): ApiEnvelope<Subscription> {
        return try {
            SecureLogger.logSecurityEvent("CURRENT_SUBSCRIPTION_REQUEST", "Fetching current subscription")
            
            val response = apiService.getCurrentSubscription()
            
            // Validate response
            validateSubscriptionResponse(response)
            
            SecureLogger.logSecurityEvent("CURRENT_SUBSCRIPTION_SUCCESS", "Current subscription fetched")
            
            response
        } catch (e: Exception) {
            SecureLogger.logError("Current subscription fetch failed", e)
            throw e
        }
    }
    
    suspend fun deactivateSubscription(): ApiEnvelope<Subscription> {
        return try {
            SecureLogger.logSecurityEvent("DEACTIVATE_SUBSCRIPTION", "Deactivating subscription")
            
            val response = apiService.deactivateSubscription()
            
            // Validate response
            validateSubscriptionResponse(response)
            
            SecureLogger.logSecurityEvent("DEACTIVATE_SUBSCRIPTION_SUCCESS", "Subscription deactivated")
            
            response
        } catch (e: Exception) {
            SecureLogger.logError("Subscription deactivation failed", e)
            throw e
        }
    }
    
    suspend fun getMySubscriptions(): ApiEnvelope<List<Subscription>> {
        return try {
            SecureLogger.logSecurityEvent("MY_SUBSCRIPTIONS_REQUEST", "Fetching user subscriptions")
            
            val response = apiService.getMySubscriptions()
            
            // Validate response
            validateSubscriptionsListResponse(response)
            
            SecureLogger.logSecurityEvent("MY_SUBSCRIPTIONS_SUCCESS", "Subscriptions fetched: ${response.data?.size ?: 0}")
            
            response
        } catch (e: Exception) {
            SecureLogger.logError("My subscriptions fetch failed", e)
            throw e
        }
    }
    
    // SDK subscription methods
    suspend fun sdkGetCurrentSubscription(): ApiEnvelope<Subscription> {
        return try {
            SecureLogger.logSecurityEvent("SDK_CURRENT_SUBSCRIPTION_REQUEST", "Fetching SDK current subscription")
            
            val response = apiService.sdkGetCurrentSubscription()
            
            // Validate response
            validateSubscriptionResponse(response)
            
            SecureLogger.logSecurityEvent("SDK_CURRENT_SUBSCRIPTION_SUCCESS", "SDK current subscription fetched")
            
            response
        } catch (e: Exception) {
            SecureLogger.logError("SDK current subscription fetch failed", e)
            throw e
        }
    }
    
    suspend fun sdkRequestSubscription(request: SubscriptionRequest): ApiEnvelope<Subscription> {
        return try {
            // Validate request data
            validateSubscriptionRequest(request)
            
            SecureLogger.logSecurityEvent("SDK_SUBSCRIPTION_REQUEST", "Pack ID: ${request.packId}")
            
            val response = apiService.sdkRequestSubscription(request)
            
            // Validate response
            validateSubscriptionResponse(response)
            
            SecureLogger.logSecurityEvent("SDK_SUBSCRIPTION_REQUEST_SUCCESS", "Pack ID: ${request.packId}")
            
            response
        } catch (e: Exception) {
            SecureLogger.logError("SDK subscription request failed", e)
            throw e
        }
    }
    
    suspend fun sdkDeactivateSubscription(): ApiEnvelope<Subscription> {
        return try {
            SecureLogger.logSecurityEvent("SDK_DEACTIVATE_SUBSCRIPTION", "Deactivating SDK subscription")
            
            val response = apiService.sdkDeactivateSubscription()
            
            // Validate response
            validateSubscriptionResponse(response)
            
            SecureLogger.logSecurityEvent("SDK_DEACTIVATE_SUBSCRIPTION_SUCCESS", "SDK subscription deactivated")
            
            response
        } catch (e: Exception) {
            SecureLogger.logError("SDK subscription deactivation failed", e)
            throw e
        }
    }
    
    suspend fun sdkGetSubscriptionHistory(): ApiEnvelope<List<Subscription>> {
        return try {
            SecureLogger.logSecurityEvent("SDK_SUBSCRIPTION_HISTORY_REQUEST", "Fetching SDK subscription history")
            
            val response = apiService.sdkGetSubscriptionHistory()
            
            // Validate response
            validateSubscriptionsListResponse(response)
            
            SecureLogger.logSecurityEvent("SDK_SUBSCRIPTION_HISTORY_SUCCESS", "SDK subscription history fetched: ${response.data?.size ?: 0}")
            
            response
        } catch (e: Exception) {
            SecureLogger.logError("SDK subscription history fetch failed", e)
            throw e
        }
    }
    
    // Validation methods
    private fun validateLoginRequest(request: LoginRequest) {
        // In debug mode, only do basic email validation
        if (BuildConfig.DEBUG) {
            if (!InputValidator.isValidEmail(request.email)) {
                throw IllegalArgumentException("Invalid email format")
            }
            return
        }
        
        // In release mode, do full validation
        if (!InputValidator.isValidEmail(request.email)) {
            throw IllegalArgumentException("Invalid email format")
        }
        
        val passwordValidation = InputValidator.isValidPassword(request.password)
        if (!passwordValidation.isValid) {
            throw IllegalArgumentException(passwordValidation.message)
        }
        
        // Check for injection attacks
        if (InputValidator.containsSqlInjection(request.email) || InputValidator.containsXss(request.email)) {
            throw SecurityException("Invalid input detected")
        }
    }
    
    private fun validateSignupRequest(request: SignupRequest) {
        // In debug mode, only do basic email validation
        if (BuildConfig.DEBUG) {
            if (!InputValidator.isValidEmail(request.email)) {
                throw IllegalArgumentException("Invalid email format")
            }
            return
        }
        
        // In release mode, do full validation
        if (!InputValidator.isValidEmail(request.email)) {
            throw IllegalArgumentException("Invalid email format")
        }
        
        val passwordValidation = InputValidator.isValidPassword(request.password)
        if (!passwordValidation.isValid) {
            throw IllegalArgumentException(passwordValidation.message)
        }
        
        val nameValidation = InputValidator.isValidName(request.name)
        if (!nameValidation.isValid) {
            throw IllegalArgumentException(nameValidation.message)
        }
        
        val phoneValidation = InputValidator.isValidPhone(request.phone)
        if (!phoneValidation.isValid) {
            throw IllegalArgumentException(phoneValidation.message)
        }
        
        // Check for injection attacks
        val allInputs = listOfNotNull(request.email, request.name, request.phone)
        if (allInputs.any { InputValidator.containsSqlInjection(it) || InputValidator.containsXss(it) }) {
            throw SecurityException("Invalid input detected")
        }
    }
    
    private fun validateSubscriptionRequest(request: SubscriptionRequest) {
        if (!InputValidator.isValidPackId(request.packId)) {
            throw IllegalArgumentException("Invalid pack ID")
        }
    }
    
    private fun validateAuthResponse(response: ApiEnvelope<AuthResponse>) {
        if (response.data == null && response.error != null) {
            throw SecurityException("API error: ${response.error}")
        }
        
        // In debug mode, skip token/API key validation
        if (BuildConfig.DEBUG) {
            return
        }
        
        response.data?.let { auth ->
            // Validate token format if present
            auth.token?.let { token ->
                if (!authSecurityManager.validateTokenFormat(token)) {
                    throw SecurityException("Invalid token format received")
                }
            }
            
            // Validate API key format if present
            val apiKey = auth.apiKey ?: auth.customer?.apiKey
            apiKey?.let { key ->
                if (!authSecurityManager.validateApiKeyFormat(key)) {
                    throw SecurityException("Invalid API key format received")
                }
            }
        }
    }
    
    private fun validateSubscriptionResponse(response: ApiEnvelope<Subscription>) {
        if (response.data == null && response.error != null) {
            throw SecurityException("API error: ${response.error}")
        }
    }
    
    private fun validateSubscriptionsListResponse(response: ApiEnvelope<List<Subscription>>) {
        if (response.data == null && response.error != null) {
            throw SecurityException("API error: ${response.error}")
        }
    }
}
