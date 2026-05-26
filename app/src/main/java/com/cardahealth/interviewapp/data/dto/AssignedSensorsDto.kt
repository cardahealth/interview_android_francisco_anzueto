package com.cardahealth.interviewapp.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AssignedSensorsResponseDto(
    val sensors: List<AssignedSensorDto>,
)

@Serializable
data class AssignedSensorDto(
    val id: String,
    val brand: String,
    val model: String,
    @SerialName("assignment_date") val assignmentDate: Long,
    val capabilities: List<String>,
)
