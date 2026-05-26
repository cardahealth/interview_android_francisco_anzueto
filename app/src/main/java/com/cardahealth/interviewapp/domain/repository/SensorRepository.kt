package com.cardahealth.interviewapp.domain.repository

import com.cardahealth.interviewapp.domain.model.SensorState
import kotlinx.coroutines.flow.Flow

interface SensorRepository {

    suspend fun discover(): List<String>

    suspend fun connect(id: String): Flow<SensorState>
}