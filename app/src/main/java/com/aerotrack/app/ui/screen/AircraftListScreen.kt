package com.aerotrack.app.ui.screen

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aerotrack.app.AeroTrackApplication
import com.aerotrack.app.core.GeoUtils
import com.aerotrack.app.data.model.Aircraft
import com.aerotrack.app.data.model.Location
import com.aerotrack.app.ui.components.DataChip
import com.aerotrack.app.ui.components.ExpandedDetail
import com.aerotrack.app.ui.components.MiniChip
import com.aerotrack.app.ui.components.formatVerticalRate
import com.aerotrack.app.ui.components.verticalRateColor
import com.aerotrack.app.viewmodel.AircraftViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AircraftListScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as AeroTrackApplication

    val viewModel: AircraftViewModel = viewModel(
        factory = AircraftViewModel.Factory(app)
    )

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onLocationPermissionGranted(granted)
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    val aircraftList by viewModel.aircraftList.collectAsStateWithLifecycle()
    val isLoading   by viewModel.isLoading.collectAsStateWithLifecycle()
    val error       by viewModel.error.collectAsStateWithLifecycle()
    val location    by viewModel.location.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AeroTrack") },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                error != null -> {
                    Text(
                        text = error!!,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }
                aircraftList.isEmpty() -> {
                    Text(
                        text = "No aircraft detected in your area.",
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    AircraftList(
                        aircraftList = aircraftList,
                        userLocation = location
                    )
                }
            }
        }
    }
}

@Composable
private fun AircraftList(
    aircraftList: List<Aircraft>,
    userLocation: Location?
) {
    val sortedAircraft = remember(aircraftList, userLocation) {
        if (userLocation == null) aircraftList
        else aircraftList.sortedBy { plane ->
            val lat = plane.latitude
            val lon = plane.longitude
            if (lat == null || lon == null) Double.MAX_VALUE
            else GeoUtils.distance(userLocation.lat, userLocation.lon, lat, lon)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(8.dp)
    ) {
        item {
            SummaryHeader(
                userLocation = userLocation,
                aircraftCount = aircraftList.size
            )
        }
        items(items = sortedAircraft, key = { it.id }) { plane ->
            val distanceKm = userLocation?.let { loc ->
                GeoUtils.distance(
                    loc.lat, loc.lon,
                    plane.latitude ?: 0.0,
                    plane.longitude ?: 0.0
                ) / 1000.0
            }
            val bearing = userLocation?.let { loc ->
                GeoUtils.bearing(
                    loc.lat, loc.lon,
                    plane.latitude ?: 0.0,
                    plane.longitude ?: 0.0
                )
            }
            AircraftCard(plane = plane, distanceKm = distanceKm, bearing = bearing)
        }
    }
}

@Composable
private fun SummaryHeader(userLocation: Location?, aircraftCount: Int) {
    Column(modifier = Modifier.padding(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = "Your Location")
                Text(
                    text = when (userLocation) {
                        null -> "Acquiring GPS fix..."
                        else -> "${"%.4f".format(userLocation.lat)}°, " +
                                "${"%.4f".format(userLocation.lon)}°"
                    }
                )
            }
            Text(text = "$aircraftCount within 50nm")
        }
    }
    HorizontalDivider()
}

@Composable
private fun AircraftCard(
    plane: Aircraft,
    distanceKm: Double?,
    bearing: Double?
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row {
                        Text(
                            text = plane.callsign,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (plane.isMilitary) {
                            Spacer(modifier = Modifier.width(6.dp))
                            MiniChip(
                                label = "MIL",
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            plane.typeCode?.let { append(it) }
                            if (!plane.typeCode.isNullOrBlank() &&
                                !plane.description.isNullOrBlank()) append(" · ")
                            plane.description?.let { append(it) }
                            if (plane.typeCode.isNullOrBlank() &&
                                plane.description.isNullOrBlank()) append("Unknown type")
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = distanceKm?.let { "${"%.1f".format(it)} km" } ?: "--")
                    Text(
                        text = bearing?.let {
                            "${"%.0f".format(it)}° ${GeoUtils.headingToCompass(it.toFloat())}"
                        } ?: "--"
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DataChip(
                    label = "ALT",
                    value = if (plane.altitude == 0) "GND"
                    else "${"%,d".format(plane.altitude)} ft"
                )
                DataChip(
                    label = "SPD",
                    value = "${"%.0f".format(plane.groundSpeed)} kt"
                )
                DataChip(label = "TRK", value = "${plane.track.toInt()}°")
                DataChip(
                    label = "V/S",
                    value = formatVerticalRate(plane.verticalRate),
                    valueColor = verticalRateColor(plane.verticalRate)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    ExpandedDetail(plane = plane)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp
                    else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}