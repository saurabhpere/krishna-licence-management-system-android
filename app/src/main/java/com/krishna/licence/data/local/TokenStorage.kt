package com.krishna.licence.data.local

import android.content.Context
import com.krishna.licence.security.EncryptionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TokenStorage(private val context: Context) {
  private val encryptionManager = EncryptionManager(context)
  
  private companion object {
    const val KEY_TOKEN = "jwt_token"
    const val KEY_API_KEY = "sdk_api_key"
  }

  suspend fun setToken(token: String?) = withContext(Dispatchers.IO) {
    if (token == null) {
      encryptionManager.remove(KEY_TOKEN)
    } else {
      encryptionManager.encryptAndStore(KEY_TOKEN, token)
    }
  }

  suspend fun getToken(): String? = withContext(Dispatchers.IO) {
    encryptionManager.decryptAndRetrieve(KEY_TOKEN)
  }

  fun getTokenBlocking(): String? {
    return encryptionManager.decryptAndRetrieve(KEY_TOKEN)
  }

  suspend fun setApiKey(apiKey: String?) = withContext(Dispatchers.IO) {
    if (apiKey == null) {
      encryptionManager.remove(KEY_API_KEY)
    } else {
      encryptionManager.encryptAndStore(KEY_API_KEY, apiKey)
    }
  }

  suspend fun getApiKey(): String? = withContext(Dispatchers.IO) {
    encryptionManager.decryptAndRetrieve(KEY_API_KEY)
  }

  fun getApiKeyBlocking(): String? {
    return encryptionManager.decryptAndRetrieve(KEY_API_KEY)
  }
  
  suspend fun clearAll() = withContext(Dispatchers.IO) {
    encryptionManager.clear()
  }
}

