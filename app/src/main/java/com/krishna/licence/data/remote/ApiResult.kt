package com.krishna.licence.data.remote

import com.krishna.licence.domain.model.ApiEnvelope
import com.squareup.moshi.Moshi
import okhttp3.ResponseBody
import retrofit2.Response

// Helper sealed type is not necessary; we return ApiEnvelope<T> directly from Retrofit.
// This file provides a typealias and error parsing helper if needed.

typealias ApiResult<T> = ApiEnvelope<T>

fun <T> Response<T>.parseError(moshi: Moshi): String {
  val errorBody: ResponseBody? = errorBody()
  return try {
    val adapter = moshi.adapter(ApiEnvelope::class.java)
    val parsed = adapter.fromJson(errorBody?.string() ?: "")
    (parsed as? ApiEnvelope<*>)?.error ?: message()
  } catch (_: Exception) {
    message()
  }
}

