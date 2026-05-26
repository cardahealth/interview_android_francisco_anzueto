package com.cardahealth.interviewapp.domain.repository

import com.cardahealth.interviewapp.domain.model.AssignedSensor

interface AssignedSensorsRepository {

    suspend fun getAssignedSensors(): List<AssignedSensor>
}
