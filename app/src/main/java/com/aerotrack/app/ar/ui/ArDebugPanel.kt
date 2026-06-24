package com.aerotrack.app.ar.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aerotrack.app.ar.model.ArDebugState
import com.aerotrack.app.ar.model.OrientationAccuracy

@Composable
fun ArDebugPanel(
    debugState: ArDebugState,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.Black.copy(alpha = 0.75f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AR DEBUG",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = Color.Cyan
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AccuracyIndicator(debugState.orientationAccuracy)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (expanded) "▲" else "▼",
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(8.dp))
                    DebugDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left column - Orientation
                        Column(modifier = Modifier.weight(1f)) {
                            DebugSectionHeader("ORIENTATION")
                            DebugRow("Azimuth", "${"%.1f".format(debugState.azimuth)}° ${azimuthToCompass(debugState.azimuth)}")
                            DebugRow("Pitch", "${"%.1f".format(debugState.pitch)}°")
                            DebugRow("Roll", "${"%.1f".format(debugState.roll)}°")
                            DebugRow("Source", debugState.orientationSource)
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        // Right column - Projection
                        Column(modifier = Modifier.weight(1f)) {
                            DebugSectionHeader("PROJECTION")
                            DebugRow("FOV H", "${"%.1f".format(debugState.fovH)}°")
                            DebugRow("FOV V", "${"%.1f".format(debugState.fovV)}°")
                            DebugRow("Screen", "${debugState.screenWidth}×${debugState.screenHeight}")
                            DebugRow(
                                "In view",
                                "${debugState.aircraftInFrustum} / ${debugState.totalAircraft}",
                                valueColor = if (debugState.aircraftInFrustum > 0) Color.Green else Color.White
                            )
                        }
                    }

                    DebugDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            DebugSectionHeader("LOCATION")
                            DebugRow("Lat", debugState.userLat?.let { "%.5f°".format(it) } ?: "—")
                            DebugRow("Lon", debugState.userLon?.let { "%.5f°".format(it) } ?: "—")
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            DebugSectionHeader("SENSOR HEALTH")
                            DebugRow(
                                "Update rate",
                                "${debugState.sensorUpdateRateHz.toInt()} Hz",
                                valueColor = when {
                                    debugState.sensorUpdateRateHz >= 50 -> Color.Green
                                    debugState.sensorUpdateRateHz >= 30 -> Color.Yellow
                                    else -> Color.Red
                                }
                            )
                            DebugRow(
                                "Calibration",
                                debugState.orientationAccuracy.name,
                                valueColor = accuracyColor(debugState.orientationAccuracy)
                            )
                        }
                    }

                    // Nearest aircraft
                    debugState.nearestAircraft?.let { nearest ->
                        DebugDivider()
                        DebugSectionHeader("NEAREST AIRCRAFT")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                DebugRow("Callsign", nearest.callsign, valueColor = Color.Cyan)
                                DebugRow("Distance", "${"%.1f".format(nearest.distanceKm)} km")
                                DebugRow("Altitude", "${"%.0f".format(nearest.altitudeFt.toFloat())} ft")
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                DebugRow("Bearing", "${"%.0f".format(nearest.bearingDeg)}°")
                                DebugRow("Elevation", "${"%.1f".format(nearest.elevationDeg)}°")
                                DebugRow("Screen", "(${nearest.screenX.toInt()}, ${nearest.screenY.toInt()})")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebugSectionHeader(text: String) {
    Text(
        text = text,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace,
        color = Color.Yellow.copy(alpha = 0.8f),
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun DebugRow(
    label: String,
    value: String,
    valueColor: Color = Color.White
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            color = Color.White.copy(alpha = 0.6f)
        )
        Text(
            text = value,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            color = valueColor
        )
    }
}

@Composable
private fun DebugDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 6.dp),
        color = Color.White.copy(alpha = 0.2f),
        thickness = 0.5.dp
    )
}

@Composable
private fun AccuracyIndicator(accuracy: OrientationAccuracy) {
    val color = accuracyColor(accuracy)
    Text(text = "●", fontSize = 12.sp, color = color)
}

private fun accuracyColor(accuracy: OrientationAccuracy): Color = when (accuracy) {
    OrientationAccuracy.HIGH -> Color.Green
    OrientationAccuracy.MEDIUM -> Color.Yellow
    OrientationAccuracy.LOW -> Color(0xFFFF9800)
    OrientationAccuracy.UNRELIABLE -> Color.Red
    OrientationAccuracy.UNKNOWN -> Color.Gray
}

private fun azimuthToCompass(azimuth: Float): String {
    val directions = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val index = ((azimuth + 22.5) / 45).toInt() % 8
    return directions[index]
}
