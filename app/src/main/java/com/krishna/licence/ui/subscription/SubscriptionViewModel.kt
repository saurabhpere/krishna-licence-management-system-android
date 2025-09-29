package com.krishna.licence.ui.subscription

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krishna.licence.domain.model.Subscription
import com.krishna.licence.domain.repository.SubscriptionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SubscriptionUiState(
  val loading: Boolean = false,
  val error: String? = null,
  val current: Subscription? = null,
  val history: List<Subscription> = emptyList()
)

@HiltViewModel
class SubscriptionViewModel @Inject constructor(
  private val repo: SubscriptionRepository
) : ViewModel() {
  private val _state = MutableStateFlow(SubscriptionUiState())
  val state: StateFlow<SubscriptionUiState> = _state

  fun refresh() {
    _state.value = _state.value.copy(loading = true, error = null)
    viewModelScope.launch {
      try {
        val current = repo.current()
        val history = repo.history()
        _state.value = SubscriptionUiState(loading = false, current = current, history = history)
      } catch (e: Exception) {
        _state.value = SubscriptionUiState(loading = false, error = e.message)
      }
    }
  }

  fun request(packId: Int) {
    _state.value = _state.value.copy(loading = true, error = null)
    viewModelScope.launch {
      try {
        android.util.Log.d("Api", "request(): packId=$packId start")
        repo.requestSubscription(packId)
        android.util.Log.d("Api", "request(): requested ok, refreshing")
        refresh()
      } catch (e: Exception) {
        android.util.Log.e("Api", "request(): error ${e.message}")
        _state.value = _state.value.copy(loading = false, error = e.message)
      }
    }
  }

  fun deactivate() {
    _state.value = _state.value.copy(loading = true, error = null)
    viewModelScope.launch {
      try {
        repo.deactivate()
        refresh()
      } catch (e: Exception) {
        _state.value = _state.value.copy(loading = false, error = e.message)
      }
    }
  }
}

