package com.cardahealth.interviewapp.data.repository

import com.cardahealth.apiservice.APIService
import com.cardahealth.interviewapp.data.dto.AssignedSensorsResponseDto
import com.cardahealth.interviewapp.domain.model.AssignedSensor
import com.cardahealth.interviewapp.domain.repository.AssignedSensorsRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json

class AssignedSensorsRepositoryImpl(
    private val apiService: APIService = APIService(
        scope = CoroutineScope(
            Dispatchers.IO +
                    CoroutineExceptionHandler { _, _ -> } +
                    SupervisorJob()
        )
    ),
    private val json: Json = Json { ignoreUnknownKeys = true },
) : AssignedSensorsRepository {

    override suspend fun getAssignedSensors(): List<AssignedSensor> {
        val raw = apiService.getAssignedSensors()
        val response = json.decodeFromString<AssignedSensorsResponseDto>(raw)
        return response.sensors.map { dto ->
            AssignedSensor(
                id = dto.id,
                brand = dto.brand,
                model = dto.model,
                assignmentDate = dto.assignmentDate,
                capabilities = dto.capabilities,
            )
        }
    }
}
