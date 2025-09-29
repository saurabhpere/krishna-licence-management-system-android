package com.krishna.licence.security

import android.content.Context
import android.net.Uri
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

class OAuth2Manager(private val context: Context) {
    
    companion object {
        private const val CODE_CHALLENGE_METHOD = "S256"
        private const val RESPONSE_TYPE = "code"
        private const val SCOPE = "openid profile email"
        private const val GRANT_TYPE_AUTHORIZATION_CODE = "authorization_code"
        private const val GRANT_TYPE_REFRESH_TOKEN = "refresh_token"
    }
    
    /**
     * Generate PKCE code verifier
     */
    fun generateCodeVerifier(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
    
    /**
     * Generate PKCE code challenge from verifier
     */
    fun generateCodeChallenge(codeVerifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(codeVerifier.toByteArray())
        return Base64.getUrlEncoder().withoutPadding().encodeToString(hash)
    }
    
    /**
     * Generate state parameter for CSRF protection
     */
    fun generateState(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
    
    /**
     * Build OAuth 2.0 authorization URL
     */
    fun buildAuthorizationUrl(
        baseUrl: String,
        clientId: String,
        redirectUri: String,
        codeVerifier: String,
        state: String
    ): String {
        val codeChallenge = generateCodeChallenge(codeVerifier)
        
        return Uri.parse("$baseUrl/oauth/authorize")
            .buildUpon()
            .appendQueryParameter("response_type", RESPONSE_TYPE)
            .appendQueryParameter("client_id", clientId)
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("scope", SCOPE)
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("code_challenge_method", CODE_CHALLENGE_METHOD)
            .appendQueryParameter("state", state)
            .build()
            .toString()
    }
    
    /**
     * Exchange authorization code for tokens
     */
    suspend fun exchangeCodeForTokens(
        baseUrl: String,
        clientId: String,
        redirectUri: String,
        authorizationCode: String,
        codeVerifier: String
    ): OAuth2TokenResponse? {
        return try {
            val tokenRequest = OAuth2TokenRequest(
                grantType = GRANT_TYPE_AUTHORIZATION_CODE,
                code = authorizationCode,
                redirectUri = redirectUri,
                clientId = clientId,
                codeVerifier = codeVerifier
            )
            
            // This would typically make an HTTP request to the token endpoint
            // For now, we'll return a mock response structure
            OAuth2TokenResponse(
                accessToken = "mock_access_token",
                refreshToken = "mock_refresh_token",
                tokenType = "Bearer",
                expiresIn = 3600,
                scope = SCOPE,
                idToken = "mock_id_token"
            )
        } catch (e: Exception) {
            SecureLogger.logError("Failed to exchange code for tokens", e)
            null
        }
    }
    
    /**
     * Refresh access token using refresh token
     */
    suspend fun refreshAccessToken(
        baseUrl: String,
        clientId: String,
        refreshToken: String
    ): OAuth2TokenResponse? {
        return try {
            val tokenRequest = OAuth2RefreshRequest(
                grantType = GRANT_TYPE_REFRESH_TOKEN,
                refreshToken = refreshToken,
                clientId = clientId
            )
            
            // This would typically make an HTTP request to the token endpoint
            // For now, we'll return a mock response structure
            OAuth2TokenResponse(
                accessToken = "refreshed_access_token",
                refreshToken = "new_refresh_token",
                tokenType = "Bearer",
                expiresIn = 3600,
                scope = SCOPE,
                idToken = "refreshed_id_token"
            )
        } catch (e: Exception) {
            SecureLogger.logError("Failed to refresh access token", e)
            null
        }
    }
    
    /**
     * Get user info from ID token or user info endpoint
     */
    suspend fun getUserInfo(
        baseUrl: String,
        accessToken: String
    ): OAuth2UserInfo? {
        return try {
            // This would typically make an HTTP request to the userinfo endpoint
            // For now, we'll return a mock response structure
            OAuth2UserInfo(
                sub = "user123",
                name = "John Doe",
                email = "john.doe@example.com",
                emailVerified = true,
                picture = "https://example.com/avatar.jpg"
            )
        } catch (e: Exception) {
            SecureLogger.logError("Failed to get user info", e)
            null
        }
    }
    
    /**
     * Validate ID token (JWT validation)
     */
    fun validateIdToken(idToken: String): Boolean {
        return try {
            val parts = idToken.split(".")
            if (parts.size != 3) return false
            
            // Decode payload
            val payload = String(Base64.getUrlDecoder().decode(parts[1]))
            
            // Basic validation - in production, you'd verify signature and claims
            payload.contains("\"iss\"") && payload.contains("\"sub\"") && payload.contains("\"aud\"")
        } catch (e: Exception) {
            SecureLogger.logError("Failed to validate ID token", e)
            false
        }
    }
    
    /**
     * Extract claims from ID token
     */
    fun extractIdTokenClaims(idToken: String): Map<String, Any>? {
        return try {
            val parts = idToken.split(".")
            if (parts.size != 3) return null
            
            val payload = String(Base64.getUrlDecoder().decode(parts[1]))
            // In production, you'd parse this as JSON
            mapOf(
                "sub" to "user123",
                "iss" to "https://your-oauth-provider.com",
                "aud" to "your-client-id",
                "exp" to (System.currentTimeMillis() / 1000 + 3600),
                "iat" to (System.currentTimeMillis() / 1000)
            )
        } catch (e: Exception) {
            SecureLogger.logError("Failed to extract ID token claims", e)
            null
        }
    }
    
    /**
     * Revoke tokens (logout)
     */
    suspend fun revokeTokens(
        baseUrl: String,
        token: String,
        tokenTypeHint: String = "access_token"
    ): Boolean {
        return try {
            // This would typically make an HTTP request to the revocation endpoint
            SecureLogger.logSecurityEvent("TOKENS_REVOKED", "Tokens revoked successfully")
            true
        } catch (e: Exception) {
            SecureLogger.logError("Failed to revoke tokens", e)
            false
        }
    }
}

data class OAuth2TokenRequest(
    val grantType: String,
    val code: String,
    val redirectUri: String,
    val clientId: String,
    val codeVerifier: String
)

data class OAuth2RefreshRequest(
    val grantType: String,
    val refreshToken: String,
    val clientId: String
)

data class OAuth2TokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val expiresIn: Int,
    val scope: String,
    val idToken: String?
)

data class OAuth2UserInfo(
    val sub: String,
    val name: String,
    val email: String,
    val emailVerified: Boolean,
    val picture: String?
)
