package com.cardahealth.interviewapp.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cardahealth.interviewapp.data.repository.SensorRepositoryImpl
import com.cardahealth.interviewapp.domain.model.SensorState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class HomeViewModel : ViewModel() {

    private val repository = SensorRepositoryImpl()

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState

    init {
        discoverAndConnect()
    }

    private fun discoverAndConnect() {
        viewModelScope.launch {
            val ids = runCatching {
                repository.discover()
            }.getOrElse {
                _uiState.value = HomeUiState.Error("Discovery error: ${it.message}")
                return@launch
            }

            val firstId = ids.firstOrNull() ?: run {
                _uiState.value = HomeUiState.Error("No sensors available")
                return@launch
            }

            repository.connect(firstId)
                .onEach { state ->
                    _uiState.value = HomeUiState.Connection(
                        sensorId = firstId,
                        state = state
                    )
                }
                .catch { _uiState.value = HomeUiState.Error("Connection Error: ${it.message}") }
                .collect()
        }
    }
}

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Connection(val sensorId: String, val state: SensorState) : HomeUiState
    data class Error(val message: String) : HomeUiState
}
