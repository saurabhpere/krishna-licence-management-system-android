package com.krishna.licence.data.remote

import com.krishna.licence.domain.model.AuthResponse
import com.krishna.licence.domain.model.LoginRequest
import com.krishna.licence.domain.model.SignupRequest
import com.krishna.licence.domain.model.Subscription
import com.krishna.licence.domain.model.SubscriptionRequest
import com.krishna.licence.domain.model.ApiEnvelope
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

interface ApiService {
  // Auth
  @POST("api/customer/login")
  suspend fun customerLogin(@Body body: LoginRequest): ApiEnvelope<AuthResponse>

  @POST("api/customer/signup")
  suspend fun customerSignup(@Body body: SignupRequest): ApiEnvelope<AuthResponse>

  // SDK Auth
  @POST("sdk/auth/login")
  suspend fun sdkLogin(@Body body: LoginRequest): ApiEnvelope<AuthResponse>

  // Profile
  @GET("api/v1/profile")
  suspend fun getProfile(): ApiEnvelope<AuthResponse>

  // Subscriptions (customer)
  @POST("api/v1/subscriptions/request")
  suspend fun requestSubscription(@Body body: SubscriptionRequest): ApiEnvelope<Subscription>

  @GET("api/v1/subscriptions/current")
  suspend fun getCurrentSubscription(): ApiEnvelope<Subscription>

  @PUT("api/v1/subscriptions/deactivate")
  suspend fun deactivateSubscription(): ApiEnvelope<Subscription>

  @GET("api/v1/subscriptions/my-subscriptions")
  suspend fun getMySubscriptions(): ApiEnvelope<List<Subscription>>

  // Subscriptions (SDK)
  @GET("sdk/v1/subscription")
  suspend fun sdkGetCurrentSubscription(): ApiEnvelope<Subscription>

  @POST("sdk/v1/subscription/request")
  suspend fun sdkRequestSubscription(@Body body: SubscriptionRequest): ApiEnvelope<Subscription>

  @PUT("sdk/v1/subscription/deactivate")
  suspend fun sdkDeactivateSubscription(): ApiEnvelope<Subscription>

  @GET("sdk/v1/subscription/history")
  suspend fun sdkGetSubscriptionHistory(): ApiEnvelope<List<Subscription>>
}

