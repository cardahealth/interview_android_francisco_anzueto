package com.cardahealth.interviewapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.cardahealth.interviewapp.ui.details.SensorDetailsScreen
import com.cardahealth.interviewapp.ui.home.HomeScreen
import com.cardahealth.interviewapp.ui.sensors.SensorsViewModel

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object SensorDetails : Screen("sensor_details/{sensorId}") {
        const val ARG_SENSOR_ID = "sensorId"
        fun routeFor(sensorId: String) = "sensor_details/$sensorId"
    }
}

private const val SENSORS_GRAPH_ROUTE = "sensors_graph"

@Composable
fun AppNavGraph(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = SENSORS_GRAPH_ROUTE,
    ) {
        navigation(
            startDestination = Screen.Home.route,
            route = SENSORS_GRAPH_ROUTE,
        ) {
            composable(Screen.Home.route) { entry ->
                val sensorsViewModel = entry.sharedSensorsViewModel(navController)
                HomeScreen(
                    viewModel = sensorsViewModel,
                    onSensorClick = { id ->
                        navController.navigate(Screen.SensorDetails.routeFor(id))
                    },
                )
            }
            composable(Screen.SensorDetails.route) { entry ->
                val sensorsViewModel = entry.sharedSensorsViewModel(navController)
                val sensorId = entry.arguments
                    ?.getString(Screen.SensorDetails.ARG_SENSOR_ID).orEmpty()
                SensorDetailsScreen(
                    sensorId = sensorId,
                    viewModel = sensorsViewModel,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun NavBackStackEntry.sharedSensorsViewModel(
    navController: NavHostController,
): SensorsViewModel {
    val parentEntry = remember(this) {
        navController.getBackStackEntry(SENSORS_GRAPH_ROUTE)
    }
    return viewModel(parentEntry)
}
