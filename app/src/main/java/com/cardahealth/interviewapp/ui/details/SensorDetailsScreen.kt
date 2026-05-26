package com.cardahealth.interviewapp.ui.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.cardahealth.interviewapp.ui.sensors.SensorConnectionUiState
import com.cardahealth.interviewapp.ui.sensors.SensorsViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SensorDetailsScreen(
    sensorId: String,
    viewModel: SensorsViewModel,
    onBack: () -> Unit,
) {
    val sensor = viewModel.sensorById(sensorId)
    val connections by viewModel.connections.collectAsStateWithLifecycle()
    val connectionState = connections[sensorId] ?: SensorConnectionUiState.Idle

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = sensor?.let { "${it.brand} ${it.model}" } ?: "Sensor"
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        if (sensor == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text("Sensor not found")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DetailRow(label = "ID", value = sensor.id)
            DetailRow(label = "Brand", value = sensor.brand)
            DetailRow(label = "Model", value = sensor.model)
            DetailRow(label = "Assignment date", value = formatAssignmentDate(sensor.assignmentDate))
            DetailRow(
                label = "Capabilities",
                value = sensor.capabilities.joinToString(", ").ifEmpty { "—" },
            )

            ConnectionStatus(connectionState)

            val isActive = connectionState !is SensorConnectionUiState.Idle &&
                    connectionState !is SensorConnectionUiState.Error
            Button(
                onClick = {
                    if (isActive) viewModel.disconnect(sensorId)
                    else viewModel.connect(sensorId)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                Text(if (isActive) "Disconnect" else "Connect")
            }
        }
    }
}

@Composable
private fun ConnectionStatus(state: SensorConnectionUiState) {
    val (label, isError) = when (state) {
        SensorConnectionUiState.Idle -> "Not connected" to false
        SensorConnectionUiState.Discovering -> "Discovering…" to false
        SensorConnectionUiState.Connecting -> "Connecting…" to false
        is SensorConnectionUiState.Connected ->
            (state.batteryLevel?.let { "Connected — battery: $it%" }
                ?: "Connected — reading battery…") to false
        is SensorConnectionUiState.Error -> "Error: ${state.message}" to true
    }
    Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

private val assignmentDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
        .withZone(ZoneId.systemDefault())

private fun formatAssignmentDate(epoch: Long): String {
    // APIService documents assignment_date as a Unix epoch; treat values that look like
    // milliseconds (> ~year 2200 in seconds) as ms, otherwise as seconds.
    val instant = if (epoch > 10_000_000_000L) {
        Instant.ofEpochMilli(epoch)
    } else {
        Instant.ofEpochSecond(epoch)
    }
    return assignmentDateFormatter.format(instant)
}