package com.cardahealth.interviewapp.data.repository

import com.cardahealth.interviewapp.domain.model.SensorState
import com.cardahealth.interviewapp.domain.repository.SensorRepository
import com.cardahealth.sensorservice.SensorService
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.nio.ByteBuffer

class SensorRepositoryImpl(
    private val sensorService: SensorService = SensorService(
        scope = CoroutineScope(
            Dispatchers.IO +
                    CoroutineExceptionHandler { _, throwable ->
                        // no-op
                    } +
                    SupervisorJob()
        )
    )
): SensorRepository {

    // SharedFlow

    override suspend fun discover(): List<String> {
        return sensorService.discover()
    }

    override suspend fun connect(id: String): Flow<SensorState> {
        return sensorService.connect(id).map { state ->
            when (state) {
                0 -> SensorState.DISCONNECTED
                1 -> SensorState.CONNECTING
                2 -> SensorState.CONNECTED
                else -> error("Unknown state: $state")
            }
        }
    }

    override fun getDataFlow(id: String): Flow<ByteBuffer> {
        return sensorService.getDataFlow(id)
    }
}