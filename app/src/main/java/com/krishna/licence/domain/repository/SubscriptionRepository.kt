package com.krishna.licence.domain.repository

import com.krishna.licence.data.remote.ApiService
import com.krishna.licence.domain.model.Subscription
import com.krishna.licence.domain.model.SubscriptionRequest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SubscriptionRepository @Inject constructor(
  private val api: ApiService
) {
  suspend fun requestSubscription(packId: Int): Subscription {
    val res = api.requestSubscription(SubscriptionRequest(packId))
    if (res.success == false) error(res.error ?: "Request failed")
    return res.data ?: error(res.error ?: "Request failed")
  }

  suspend fun current(): Subscription? {
    val res = api.getCurrentSubscription()
    if (res.success == false) error(res.error ?: "Current fetch failed")
    return res.data
  }

  suspend fun deactivate(): Subscription {
    val res = api.deactivateSubscription()
    if (res.success == false) error(res.error ?: "Deactivate failed")
    return res.data ?: error(res.error ?: "Deactivate failed")
  }

  suspend fun history(): List<Subscription> {
    val res = api.getMySubscriptions()
    if (res.success == false) error(res.error ?: "History fetch failed")
    return res.data ?: emptyList()
  }
}

