package com.cardahealth.interviewapp.ui.sensors

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cardahealth.interviewapp.data.repository.AssignedSensorsRepositoryImpl
import com.cardahealth.interviewapp.data.repository.SensorRepositoryImpl
import com.cardahealth.interviewapp.domain.model.AssignedSensor
import com.cardahealth.interviewapp.domain.model.SensorState
import com.cardahealth.interviewapp.domain.repository.AssignedSensorsRepository
import com.cardahealth.interviewapp.domain.repository.SensorRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SensorsViewModel(
    private val assignedSensorsRepository: AssignedSensorsRepository = AssignedSensorsRepositoryImpl(),
    private val sensorRepository: SensorRepository = SensorRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow<SensorsUiState>(SensorsUiState.Loading)
    val uiState: StateFlow<SensorsUiState> = _uiState

    private val _connections = MutableStateFlow<Map<String, SensorConnectionUiState>>(emptyMap())
    val connections: StateFlow<Map<String, SensorConnectionUiState>> = _connections

    private val connectionJobs = mutableMapOf<String, Job>()

    init {
        loadAssignedSensors()
    }

    fun loadAssignedSensors() {
        viewModelScope.launch {
            _uiState.value = SensorsUiState.Loading
            runCatching { assignedSensorsRepository.getAssignedSensors() }
                .onSuccess { sensors ->
                    _uiState.value = SensorsUiState.Loaded(
                        sensors.sortedBy { it.assignmentDate }
                    )
                }
                .onFailure {
                    _uiState.value = SensorsUiState.Error(
                        "Failed to load sensors: ${it.message}"
                    )
                }
        }
    }

    fun sensorById(id: String): AssignedSensor? {
        return (_uiState.value as? SensorsUiState.Loaded)?.sensors?.firstOrNull { it.id == id }
    }

    fun connect(sensorId: String) {
        connectionJobs.remove(sensorId)?.cancel()
        updateConnection(sensorId, SensorConnectionUiState.Discovering)

        val job = viewModelScope.launch {
            try {
                val available = sensorRepository.discover()
                if (sensorId !in available) {
                    updateConnection(sensorId, SensorConnectionUiState.Error("Sensor not available"))
                    return@launch
                }
                coroutineScope {
                    var dataJob: Job? = null
                    sensorRepository.connect(sensorId).collect { state ->
                        when (state) {
                            SensorState.DISCONNECTED,
                            SensorState.CONNECTING -> {
                                updateConnection(sensorId, SensorConnectionUiState.Connecting)
                            }
                            SensorState.CONNECTED -> {
                                updateConnection(
                                    sensorId,
                                    SensorConnectionUiState.Connected(batteryLevel = null),
                                )
                                if (dataJob == null) {
                                    dataJob = launch {
                                        try {
                                            sensorRepository.getDataFlow(sensorId)
                                                .collectLatest { buffer ->
                                                    val battery = buffer.get(0).toInt() and 0xFF
                                                    updateConnection(
                                                        sensorId,
                                                        SensorConnectionUiState.Connected(battery),
                                                    )
                                                }
                                        } catch (ce: CancellationException) {
                                            throw ce
                                        } catch (t: Throwable) {
                                            updateConnection(
                                                sensorId,
                                                SensorConnectionUiState.Error(
                                                    t.message ?: "Data stream error",
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                updateConnection(
                    sensorId,
                    SensorConnectionUiState.Error(t.message ?: "Connection failed"),
                )
            } finally {
                connectionJobs.remove(sensorId)
            }
        }
        connectionJobs[sensorId] = job
    }

    fun disconnect(sensorId: String) {
        connectionJobs.remove(sensorId)?.cancel()
        updateConnection(sensorId, SensorConnectionUiState.Idle)
    }

    override fun onCleared() {
        connectionJobs.values.forEach { it.cancel() }
        connectionJobs.clear()
        super.onCleared()
    }

    private fun updateConnection(id: String, state: SensorConnectionUiState) {
        _connections.value = _connections.value.toMutableMap().apply { put(id, state) }
    }
}

sealed interface SensorsUiState {
    data object Loading : SensorsUiState
    data class Loaded(val sensors: List<AssignedSensor>) : SensorsUiState
    data class Error(val message: String) : SensorsUiState
}

sealed interface SensorConnectionUiState {
    data object Idle : SensorConnectionUiState
    data object Discovering : SensorConnectionUiState
    data object Connecting : SensorConnectionUiState
    data class Connected(val batteryLevel: Int?) : SensorConnectionUiState
    data class Error(val message: String) : SensorConnectionUiState
}
