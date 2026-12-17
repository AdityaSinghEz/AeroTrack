package com.aerotrack.app.ui.screen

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aerotrack.app.BuildConfig
import com.aerotrack.app.AeroTrackApplication
import com.aerotrack.app.data.model.DeviceHeading
import com.aerotrack.app.data.model.Location
import com.aerotrack.app.viewmodel.DeveloperSettingsViewModel
import com.aerotrack.app.viewmodel.MockConfig



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperSettingsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as AeroTrackApplication

    val viewModel: DeveloperSettingsViewModel = viewModel(
        factory = DeveloperSettingsViewModel.Factory(app)
    )

    val mockConfig by viewModel.mockConfig.collectAsStateWithLifecycle()
    val location by viewModel.location.collectAsStateWithLifecycle()
    val heading by viewModel.heading.collectAsStateWithLifecycle()

    // Section expansion state — local only, no need to survive process death
    var deviceStateExpanded by remember { mutableStateOf(true) }
    var mockConfigExpanded by remember { mutableStateOf(true) }
    var appInfoExpanded by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Developer Console") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(8.dp)
        ) {

            // Device State
            item {
                DevSection(
                    title = "Device State",
                    icon = Icons.Default.LocationOn,
                    isExpanded = deviceStateExpanded,
                    onToggle = { deviceStateExpanded = !deviceStateExpanded }
                ) {
                    DeviceStateContent(location = location, heading = heading)
                }
            }

            // Mock Configuration
            item {
                DevSection(
                    title = "Mock Configuration",
                    icon = Icons.Default.Build,
                    isExpanded = mockConfigExpanded,
                    onToggle = { mockConfigExpanded = !mockConfigExpanded },
                    badge = if (mockConfig.mockMode) "ACTIVE" else null
                ) {
                    MockConfigContent(
                        config = mockConfig,
                        onMockModeChange = { viewModel.setMockMode(it) },
                        onCenterChange = { lat, lon -> viewModel.setMockCenter(lat, lon) },
                        onAnimationSpeedChange = { viewModel.setAnimationSpeed(it) },
                        onCountLimitChange = { viewModel.setAircraftCountLimit(it) },
                        onSimulatedHeadingChange = { viewModel.setSimulatedHeading(it) },
                        onResetToDefaults = { viewModel.resetMockToDefaults() }
                    )
                }
            }
            item {
                DevSection(
                    title = "App Info",
                    icon = Icons.Default.Build,
                    isExpanded = appInfoExpanded,
                    onToggle = { appInfoExpanded = !appInfoExpanded }
                ) {
                    AppInfoContent(
                        isMockMode = mockConfig.mockMode,
                        repositoryName = app.activeRepository.collectAsState().value::class.simpleName.orEmpty()
                    )
                }
            }
        }
    }
}

// --- Device State Section ---

@Composable
private fun DeviceStateContent(
    location: Location?,
    heading: DeviceHeading
) {
    // Location
    DevLabel("Location")
    DevDataRow(
        label = "Latitude",
        value = location?.let { "%.5f°".format(it.lat) } ?: "Awaiting fix..."
    )
    DevDataRow(
        label = "Longitude",
        value = location?.let { "%.5f°".format(it.lon) } ?: "Awaiting fix..."
    )

    HorizontalDivider()

    // Heading
    DevLabel("Heading")
    DevDataRow(label = "Degrees", value = "${heading.degrees.toInt()}°")
    DevDataRow(label = "Direction", value = heading.compassPoint)
    DevDataRow(label = "Accuracy", value = heading.accuracy.name
        .lowercase()
        .replaceFirstChar { it.uppercase() }
    )
}

// --- Mock Configuration Section ---

@Composable
private fun MockConfigContent(
    config: MockConfig,
    onMockModeChange: (Boolean) -> Unit,
    onCenterChange: (Double, Double) -> Unit,
    onAnimationSpeedChange: (Float) -> Unit,
    onCountLimitChange: (Int) -> Unit,
    onSimulatedHeadingChange: (Float) -> Unit,
    onResetToDefaults: () -> Unit
) {
    // Master toggle
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text("Mock Mode")
            Text(if (config.mockMode) "Using simulated data" else "Using live API data")
        }
        Switch(
            checked = config.mockMode,
            onCheckedChange = onMockModeChange
        )
    }

    HorizontalDivider()

    // Remaining controls dimmed when mock is off
    val enabled = config.mockMode

    // Center Location
    DevLabel("Center Location")

    var latText by remember(config.centerLat) {
        mutableStateOf("%.4f".format(config.centerLat))
    }
    var lonText by remember(config.centerLon) {
        mutableStateOf("%.4f".format(config.centerLon))
    }

    Row(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = latText,
            onValueChange = { latText = it },
            label = { Text("Latitude") },
            modifier = Modifier.weight(1f),
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
        OutlinedTextField(
            value = lonText,
            onValueChange = { lonText = it },
            label = { Text("Longitude") },
            modifier = Modifier.weight(1f),
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
    }

    // City presets
    Row {
        listOf(
            Triple("Nagpur", 21.1458, 79.0882),
            Triple("Mumbai", 19.0760, 72.8777),
            Triple("Delhi", 28.6139, 77.2090)
        ).forEach { (name, lat, lon) ->
            FilledTonalButton(
                onClick = {
                    latText = "%.4f".format(lat)
                    lonText = "%.4f".format(lon)
                    onCenterChange(lat, lon)
                },
                enabled = enabled
            ) {
                Text(name)
            }
        }
    }

    OutlinedButton(
        onClick = {
            val lat = latText.toDoubleOrNull() ?: config.centerLat
            val lon = lonText.toDoubleOrNull() ?: config.centerLon
            onCenterChange(lat, lon)
        },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Apply Location")
    }

    HorizontalDivider()

    // Animation Speed
    DevLabel("Animation Speed: ${"%.1f".format(config.animationSpeed)}x")
    Slider(
        value = config.animationSpeed,
        onValueChange = onAnimationSpeedChange,
        valueRange = 0.5f..5f,
        steps = 8,
        enabled = enabled
    )

    // Aircraft Count Limit
    DevLabel("Aircraft Limit: ${config.aircraftCountLimit}")
    Slider(
        value = config.aircraftCountLimit.toFloat(),
        onValueChange = { onCountLimitChange(it.toInt()) },
        valueRange = 1f..30f,
        steps = 28,
        enabled = enabled
    )

    HorizontalDivider()

    // Simulated Heading
    DevLabel("Simulated Heading: ${config.simulatedHeading.toInt()}°")
    Text("Drives MockDeviceStateRepository heading — use for AR testing")
    Slider(
        value = config.simulatedHeading,
        onValueChange = onSimulatedHeadingChange,
        valueRange = 0f..359f,
        steps = 358,
        enabled = enabled
    )

    HorizontalDivider()

    OutlinedButton(
        onClick = onResetToDefaults,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Reset to Defaults")
    }
}

// --- Reusable section wrapper ---

@Composable
private fun DevSection(
    title: String,
    icon: ImageVector,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    badge: String? = null,
    content: @Composable () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row {
                    Icon(icon, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(title)
                    if (badge != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("[$badge]")
                    }
                }
                Text(if (isExpanded) "-" else "+")
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    content()
                }
            }
        }
    }
}

// --- Primitives ---

@Composable
private fun DevLabel(text: String) {
    Text(text, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
}

@Composable
private fun DevDataRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label)
        Text(value)
    }
}


@Composable
private fun AppInfoContent(
    isMockMode: Boolean,
    repositoryName: String
) {
    val context = LocalContext.current
    val packageInfo = remember {
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    val versionCode = remember(packageInfo) {
        @Suppress("DEPRECATION")
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            packageInfo.longVersionCode
        } else {
            packageInfo.versionCode.toLong()
        }
    }

    DevLabel("Build")
    DevDataRow(label = "Version", value = packageInfo.versionName ?: "Unknown")
    DevDataRow(label = "Version Code", value = versionCode.toString())
    DevDataRow(label = "Build Type", value = BuildConfig.BUILD_TYPE)
    DevDataRow(label = "Package", value = context.packageName)

    HorizontalDivider()

    DevLabel("Runtime")
    DevDataRow(
        label = "Device State Source",
        value = if (isMockMode) "Mock ($repositoryName)" else "Live ($repositoryName)"
    )

    HorizontalDivider()

    DevLabel("Developer")
    DevDataRow(label = "Name", value = "Aditya Singh")
    DevDataRow(label = "Email", value = "singhaditya4work@gmail.com")
    DevDataRow(label = "GitHub", value = "github.com/AdityaSinghEz")
}