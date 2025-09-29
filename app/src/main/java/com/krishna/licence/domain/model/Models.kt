package com.krishna.licence.domain.model

import com.squareup.moshi.Json

data class ApiEnvelope<T>(
  @Json(name = "success") val success: Boolean? = null,
  @Json(name = "data") val data: T? = null,
  @Json(name = "message") val message: String? = null,
  @Json(name = "error") val error: String? = null
)

// Requests
data class LoginRequest(
  @Json(name = "email") val email: String,
  @Json(name = "password") val password: String
)

data class SignupRequest(
  @Json(name = "email") val email: String,
  @Json(name = "password") val password: String,
  @Json(name = "name") val name: String,
  @Json(name = "phone") val phone: String? = null
)

data class SubscriptionRequest(
  @Json(name = "pack_id") val packId: Int
)

// Responses
data class User(
  val id: Int,
  val email: String,
  val role: String
)

data class Customer(
  val id: Int,
  @Json(name = "user_id") val userId: Int,
  val name: String?,
  val phone: String?,
  @Json(name = "api_key") val apiKey: String?
)

data class AuthResponse(
  val token: String? = null,
  @Json(name = "api_key") val apiKey: String? = null,
  val user: User,
  val customer: Customer? = null
)

data class SubscriptionPack(
  val id: Int,
  val name: String,
  val description: String?,
  val sku: String,
  val price: Double,
  @Json(name = "validity_months") val validityMonths: Int
)

data class Subscription(
  val id: Int,
  @Json(name = "customer_id") val customerId: Int,
  @Json(name = "pack_id") val packId: Int,
  val status: String
)

data class SubscriptionResponse(
  val data: Subscription?
)

