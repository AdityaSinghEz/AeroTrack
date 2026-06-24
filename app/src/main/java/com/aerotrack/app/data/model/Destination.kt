package com.aerotrack.app.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class Destination (
    val route: String,
    val label: String,
    val icon: ImageVector,
    val contentDescription: String
) {
    AIRPLANE("airplane", "Airplane", Icons.Default.Home, "Airplane list screen"),
    RADAR   ("radar",    "Radar",    Icons.Default.Place,    "Radar screen"),
    AR   ("ar",    "AR",    Icons.Default.CameraAlt,    "AR view"),
    SETTINGS("settings", "Settings", Icons.Default.Settings, "App settings")
}