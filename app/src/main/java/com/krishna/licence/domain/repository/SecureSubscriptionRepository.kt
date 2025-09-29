package com.krishna.licence.domain.repository

import com.krishna.licence.data.remote.SecureApiService
import com.krishna.licence.domain.model.Subscription
import com.krishna.licence.domain.model.SubscriptionRequest
import com.krishna.licence.security.SecureLogger
import com.krishna.licence.security.InputValidator
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecureSubscriptionRepository @Inject constructor(
    private val secureApi: SecureApiService
) {
    
    suspend fun requestSubscription(packId: Int): Subscription {
        return try {
            // Validate pack ID
            if (!InputValidator.isValidPackId(packId)) {
                throw IllegalArgumentException("Invalid pack ID")
            }
            
            SecureLogger.logSecurityEvent("SUBSCRIPTION_REQUEST", "Pack ID: $packId")
            
            val request = SubscriptionRequest(packId)
            val response = secureApi.requestSubscription(request)
            
            response.data ?: throw SecurityException("Subscription request failed: ${response.error}")
        } catch (e: Exception) {
            SecureLogger.logError("Subscription request failed", e)
            throw e
        }
    }
    
    suspend fun getCurrentSubscription(): Subscription? {
        return try {
            SecureLogger.logSecurityEvent("CURRENT_SUBSCRIPTION_REQUEST", "Fetching current subscription")
            
            val response = secureApi.getCurrentSubscription()
            
            response.data
        } catch (e: Exception) {
            SecureLogger.logError("Current subscription fetch failed", e)
            throw e
        }
    }
    
    suspend fun deactivateSubscription(): Subscription {
        return try {
            SecureLogger.logSecurityEvent("DEACTIVATE_SUBSCRIPTION", "Deactivating subscription")
            
            val response = secureApi.deactivateSubscription()
            
            response.data ?: throw SecurityException("Subscription deactivation failed: ${response.error}")
        } catch (e: Exception) {
            SecureLogger.logError("Subscription deactivation failed", e)
            throw e
        }
    }
    
    suspend fun getMySubscriptions(): List<Subscription> {
        return try {
            SecureLogger.logSecurityEvent("MY_SUBSCRIPTIONS_REQUEST", "Fetching user subscriptions")
            
            val response = secureApi.getMySubscriptions()
            
            response.data ?: emptyList()
        } catch (e: Exception) {
            SecureLogger.logError("My subscriptions fetch failed", e)
            throw e
        }
    }
    
    // SDK subscription methods
    suspend fun sdkGetCurrentSubscription(): Subscription? {
        return try {
            SecureLogger.logSecurityEvent("SDK_CURRENT_SUBSCRIPTION_REQUEST", "Fetching SDK current subscription")
            
            val response = secureApi.sdkGetCurrentSubscription()
            
            response.data
        } catch (e: Exception) {
            SecureLogger.logError("SDK current subscription fetch failed", e)
            throw e
        }
    }
    
    suspend fun sdkRequestSubscription(packId: Int): Subscription {
        return try {
            // Validate pack ID
            if (!InputValidator.isValidPackId(packId)) {
                throw IllegalArgumentException("Invalid pack ID")
            }
            
            SecureLogger.logSecurityEvent("SDK_SUBSCRIPTION_REQUEST", "Pack ID: $packId")
            
            val request = SubscriptionRequest(packId)
            val response = secureApi.sdkRequestSubscription(request)
            
            response.data ?: throw SecurityException("SDK subscription request failed: ${response.error}")
        } catch (e: Exception) {
            SecureLogger.logError("SDK subscription request failed", e)
            throw e
        }
    }
    
    suspend fun sdkDeactivateSubscription(): Subscription {
        return try {
            SecureLogger.logSecurityEvent("SDK_DEACTIVATE_SUBSCRIPTION", "Deactivating SDK subscription")
            
            val response = secureApi.sdkDeactivateSubscription()
            
            response.data ?: throw SecurityException("SDK subscription deactivation failed: ${response.error}")
        } catch (e: Exception) {
            SecureLogger.logError("SDK subscription deactivation failed", e)
            throw e
        }
    }
    
    suspend fun sdkGetSubscriptionHistory(): List<Subscription> {
        return try {
            SecureLogger.logSecurityEvent("SDK_SUBSCRIPTION_HISTORY_REQUEST", "Fetching SDK subscription history")
            
            val response = secureApi.sdkGetSubscriptionHistory()
            
            response.data ?: emptyList()
        } catch (e: Exception) {
            SecureLogger.logError("SDK subscription history fetch failed", e)
            throw e
        }
    }
}
