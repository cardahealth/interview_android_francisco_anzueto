package com.cardahealth.interviewapp.domain.repository

import com.cardahealth.interviewapp.domain.model.SensorState
import kotlinx.coroutines.flow.Flow
import java.nio.ByteBuffer

interface SensorRepository {

    suspend fun discover(): List<String>

    suspend fun connect(id: String): Flow<SensorState>

    fun getDataFlow(id: String): Flow<ByteBuffer>
}
