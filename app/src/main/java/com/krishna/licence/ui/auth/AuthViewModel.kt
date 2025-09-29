package com.krishna.licence.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krishna.licence.domain.repository.AuthRepository
import com.krishna.licence.security.SecureLogger
import com.krishna.licence.security.SecurityManager
import com.krishna.licence.BuildConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
  val loading: Boolean = false,
  val error: String? = null,
  val isAuthenticated: Boolean = false,
  val name: String? = null,
  val email: String? = null,
  val phone: String? = null,
  val apiKey: String? = null,
  val profileLoading: Boolean = false,
  val securityWarning: String? = null,
  val securityScore: Int = 0
)

@HiltViewModel
class AuthViewModel @Inject constructor(
  private val authRepository: AuthRepository,
  private val securityManager: SecurityManager
) : ViewModel() {

  private val _state = MutableStateFlow(AuthUiState())
  val state: StateFlow<AuthUiState> = _state

  fun login(email: String, password: String) {
    _state.value = _state.value.copy(loading = true, error = null, securityWarning = null)
    viewModelScope.launch {
      try {
        var securityScore = 100 // Default score for debug builds
        
        // Only perform security checks in release builds
        if (!BuildConfig.DEBUG) {
          SecureLogger.logSecurityEvent("SECURITY_CHECKS_ENABLED", "Running security checks for release build")
          
          val securityResult = securityManager.performSecurityChecks()
          securityScore = securityResult.overallScore
          
          if (!securityResult.allPassed) {
            val warnings = securityManager.getSecurityRecommendations()
            _state.value = _state.value.copy(
              loading = false,
              securityWarning = warnings.joinToString(", "),
              securityScore = securityScore
            )
            SecureLogger.logSecurityEvent("LOGIN_BLOCKED", "Security checks failed: ${warnings.joinToString(", ")}")
            return@launch
          }
        } else {
          SecureLogger.logSecurityEvent("DEBUG_MODE", "Skipping security checks in debug build")
        }
        
        val res = authRepository.login(email, password)
        _state.value = AuthUiState(
          loading = false, 
          isAuthenticated = true, 
          name = res.customer?.name,
          email = res.user.email,
          phone = res.customer?.phone,
          apiKey = res.customer?.apiKey,
          securityScore = securityScore
        )
        SecureLogger.logSecurityEvent("LOGIN_SUCCESS", "User logged in successfully")
      } catch (e: SecurityException) {
        _state.value = _state.value.copy(loading = false, error = "Security error: ${e.message}")
        SecureLogger.logSecurityEvent("LOGIN_SECURITY_ERROR", e.message ?: "Unknown security error")
      } catch (e: IllegalArgumentException) {
        _state.value = _state.value.copy(loading = false, error = "Invalid input: ${e.message}")
        SecureLogger.logSecurityEvent("LOGIN_VALIDATION_ERROR", e.message ?: "Validation failed")
      } catch (e: Exception) {
        _state.value = _state.value.copy(loading = false, error = "Login failed: ${e.message}")
        SecureLogger.logError("Login failed", e)
      }
    }
  }

  fun signup(email: String, password: String, name: String, phone: String?) {
    _state.value = _state.value.copy(loading = true, error = null, securityWarning = null)
    viewModelScope.launch {
      try {
        var securityScore = 100 // Default score for debug builds
        
        // Only perform security checks in release builds
        if (!BuildConfig.DEBUG) {
          SecureLogger.logSecurityEvent("SECURITY_CHECKS_ENABLED", "Running security checks for release build")
          
          val securityResult = securityManager.performSecurityChecks()
          securityScore = securityResult.overallScore
          
          if (!securityResult.allPassed) {
            val warnings = securityManager.getSecurityRecommendations()
            _state.value = _state.value.copy(
              loading = false,
              securityWarning = warnings.joinToString(", "),
              securityScore = securityScore
            )
            SecureLogger.logSecurityEvent("SIGNUP_BLOCKED", "Security checks failed: ${warnings.joinToString(", ")}")
            return@launch
          }
        } else {
          SecureLogger.logSecurityEvent("DEBUG_MODE", "Skipping security checks in debug build")
        }
        
        val res = authRepository.signup(email, password, name, phone)
        _state.value = AuthUiState(
          loading = false, 
          isAuthenticated = true, 
          name = res.customer?.name,
          email = res.user.email,
          phone = res.customer?.phone,
          apiKey = res.customer?.apiKey,
          securityScore = securityScore
        )
        SecureLogger.logSecurityEvent("SIGNUP_SUCCESS", "User signed up successfully")
      } catch (e: SecurityException) {
        _state.value = _state.value.copy(loading = false, error = "Security error: ${e.message}")
        SecureLogger.logSecurityEvent("SIGNUP_SECURITY_ERROR", e.message ?: "Unknown security error")
      } catch (e: IllegalArgumentException) {
        _state.value = _state.value.copy(loading = false, error = "Invalid input: ${e.message}")
        SecureLogger.logSecurityEvent("SIGNUP_VALIDATION_ERROR", e.message ?: "Validation failed")
      } catch (e: Exception) {
        _state.value = _state.value.copy(loading = false, error = "Signup failed: ${e.message}")
        SecureLogger.logError("Signup failed", e)
      }
    }
  }

  fun refreshProfile() {
    _state.value = _state.value.copy(profileLoading = true, error = null)
    viewModelScope.launch {
      try {
        val res = authRepository.getProfile()
        _state.value = _state.value.copy(
          profileLoading = false,
          isAuthenticated = true,
          name = res.customer?.name,
          email = res.user.email,
          phone = res.customer?.phone,
          apiKey = res.customer?.apiKey
        )
      } catch (e: Exception) {
        _state.value = _state.value.copy(
          profileLoading = false,
          isAuthenticated = false,
          error = e.message
        )
      }
    }
  }

  fun checkAuthStatus() {
    viewModelScope.launch {
      try {
        val res = authRepository.getProfile()
        _state.value = _state.value.copy(
          isAuthenticated = true,
          name = res.customer?.name,
          email = res.user.email,
          phone = res.customer?.phone,
          apiKey = res.customer?.apiKey
        )
      } catch (e: Exception) {
        _state.value = _state.value.copy(isAuthenticated = false)
      }
    }
  }

  fun logout() {
    viewModelScope.launch {
      authRepository.logout()
      _state.value = AuthUiState(isAuthenticated = false)
    }
  }
}

