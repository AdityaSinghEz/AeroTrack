package com.aerotrack.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.aerotrack.app.ar.ui.ArScreen
import com.aerotrack.app.data.model.Destination
import com.aerotrack.app.ui.screen.AircraftListScreen
import com.aerotrack.app.ui.screen.DeveloperSettingsScreen
import com.aerotrack.app.ui.screen.RadarScreen

@Composable
fun AppNavHost(
    navController: NavHostController, startDestination: Destination, modifier: Modifier
) {
    NavHost(
        navController = navController,
        startDestination = startDestination.route,
        modifier = modifier
    ) {
        Destination.entries.forEach { destination ->
            composable(destination.route) {
                when (destination) {
                    Destination.AIRPLANE -> AircraftListScreen()
                    Destination.RADAR -> RadarScreen()
                    Destination.AR -> ArScreen()
                    Destination.SETTINGS -> DeveloperSettingsScreen()
                }
            }
        }
    }
}