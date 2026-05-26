package com.cardahealth.interviewapp.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cardahealth.interviewapp.domain.model.AssignedSensor
import com.cardahealth.interviewapp.ui.sensors.SensorConnectionUiState
import com.cardahealth.interviewapp.ui.sensors.SensorsUiState
import com.cardahealth.interviewapp.ui.sensors.SensorsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: SensorsViewModel,
    onSensorClick: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val connections by viewModel.connections.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("Assigned Sensors") }) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center,
        ) {
            when (val s = state) {
                SensorsUiState.Loading -> Text("Loading")
                is SensorsUiState.Error -> Text("Error: ${s.message}")
                is SensorsUiState.Loaded -> SensorList(
                    sensors = s.sensors,
                    connections = connections,
                    onSensorClick = onSensorClick,
                )
            }
        }
    }
}

@Composable
private fun SensorList(
    sensors: List<AssignedSensor>,
    connections: Map<String, SensorConnectionUiState>,
    onSensorClick: (String) -> Unit,
) {
    if (sensors.isEmpty()) {
        Text("No sensors assigned")
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(sensors, key = { it.id }) { sensor ->
            Card(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onSensorClick(sensor.id) },
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = sensor.brand, style = MaterialTheme.typography.titleMedium)
                    Text(text = sensor.model, style = MaterialTheme.typography.bodyMedium)
                    ConnectionStatusLine(connections[sensor.id])
                }
            }
        }
    }
}

@Composable
private fun ConnectionStatusLine(state: SensorConnectionUiState?) {
    val (label, isError) = when (state) {
        null, SensorConnectionUiState.Idle -> return
        SensorConnectionUiState.Discovering -> "Discovering…" to false
        SensorConnectionUiState.Connecting -> "Connecting…" to false
        is SensorConnectionUiState.Connected ->
            (state.batteryLevel?.let { "Battery: $it%" } ?: "Connected") to false
        is SensorConnectionUiState.Error -> "Error" to true
    }
    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
