@file:OptIn(ExperimentalMaterial3Api::class)

package com.aerotrack.app.ar.ui

import android.Manifest
import android.util.Log
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aerotrack.app.AeroTrackApplication
import com.aerotrack.app.ar.model.ArSensorMode
import com.aerotrack.app.ar.model.CameraFov
import com.aerotrack.app.viewmodel.ArViewModel

private const val TAG = "ArScreen"

@Composable
fun ArScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as AeroTrackApplication

    val viewModel: ArViewModel = viewModel(
        factory = ArViewModel.Factory(app)
    )

    var hasCameraPermission by remember { mutableStateOf(false) }
    var showMockControls by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    DisposableEffect(Unit) {
        viewModel.startSensors()
        onDispose {
            viewModel.stopSensors()
        }
    }

    val screenAircraft by viewModel.screenAircraft.collectAsStateWithLifecycle()
    val debugState by viewModel.debugState.collectAsStateWithLifecycle()
    val sensorMode by viewModel.sensorMode.collectAsStateWithLifecycle()
    val orientation by viewModel.orientation.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { size ->
                viewModel.updateScreenSize(size.width.toFloat(), size.height.toFloat())
            }
    ) {
        // Camera preview
        if (hasCameraPermission) {
            CameraPreview(
                onFovCalculated = { fov ->
                    viewModel.updateCameraFov(fov.horizontalDegrees, fov.verticalDegrees)
                }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.DarkGray),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Camera permission required", color = Color.White)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text("Grant Permission")
                    }
                }
            }
        }

        // Overlays
        HorizonIndicator(pitch = orientation.pitch, modifier = Modifier.fillMaxSize())
        CenterCrosshair(modifier = Modifier.fillMaxSize())
        ArOverlay(screenAircraft = screenAircraft, modifier = Modifier.fillMaxSize())

        // Top bar with sensor mode toggle
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter),
            shape = RoundedCornerShape(12.dp),
            color = Color.Black.copy(alpha = 0.7f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SingleChoiceSegmentedButtonRow {
                    ArSensorMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index, ArSensorMode.entries.size),
                            onClick = { viewModel.setSensorMode(mode) },
                            selected = sensorMode == mode,
                            label = {
                                Text(mode.name.take(4), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                        )
                    }
                }

                if (sensorMode == ArSensorMode.MOCK) {
                    IconButton(onClick = { showMockControls = !showMockControls }) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Mock Controls",
                            tint = if (showMockControls) Color.Cyan else Color.White
                        )
                    }
                }
            }
        }

        // Mock controls panel
        if (sensorMode == ArSensorMode.MOCK && showMockControls) {
            MockOrientationControls(
                azimuth = orientation.azimuth,
                pitch = orientation.pitch,
                roll = orientation.roll,
                onAzimuthChange = { viewModel.setMockAzimuth(it) },
                onPitchChange = { viewModel.setMockPitch(it) },
                onRollChange = { viewModel.setMockRoll(it) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 120.dp)
            )
        }

        // Debug panel
        ArDebugPanel(
            debugState = debugState,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .fillMaxWidth(0.95f)
        )
    }
}

@Composable
private fun CameraPreview(onFovCalculated: (CameraFov) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        val executor = ContextCompat.getMainExecutor(context)

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                cameraProvider.unbindAll()

                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview
                )

                onFovCalculated(CameraFov.DEFAULT)

            } catch (e: Exception) {
                Log.e(TAG, "Camera binding failed", e)
            }
        }, executor)

        onDispose {
            try {
                val cameraProvider = cameraProviderFuture.get()
                cameraProvider.unbindAll()
            } catch (_: Exception) {}
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun MockOrientationControls(
    azimuth: Float,
    pitch: Float,
    roll: Float,
    onAzimuthChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onRollChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(0.9f),
        shape = RoundedCornerShape(12.dp),
        color = Color.Black.copy(alpha = 0.85f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("MOCK ORIENTATION", fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = Color.Yellow)

            // Azimuth
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Azimuth", modifier = Modifier.width(60.dp), fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.White)
                Slider(value = azimuth, onValueChange = onAzimuthChange, valueRange = 0f..360f, modifier = Modifier.weight(1f))
                Text("${"%.0f".format(azimuth)}°", modifier = Modifier.width(40.dp), fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Cyan)
            }

            // Pitch
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Pitch", modifier = Modifier.width(60.dp), fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.White)
                Slider(value = pitch, onValueChange = onPitchChange, valueRange = -90f..90f, modifier = Modifier.weight(1f))
                Text("${"%.0f".format(pitch)}°", modifier = Modifier.width(40.dp), fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Cyan)
            }

            // Roll
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Roll", modifier = Modifier.width(60.dp), fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.White)
                Slider(value = roll, onValueChange = onRollChange, valueRange = -180f..180f, modifier = Modifier.weight(1f))
                Text("${"%.0f".format(roll)}°", modifier = Modifier.width(40.dp), fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Cyan)
            }

            // Quick presets
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf(
                    "N" to Triple(0f, 0f, 0f),
                    "E" to Triple(90f, 0f, 0f),
                    "S" to Triple(180f, 0f, 0f),
                    "W" to Triple(270f, 0f, 0f),
                    "UP" to Triple(0f, 45f, 0f)
                ).forEach { (label, values) ->
                    Surface(
                        onClick = {
                            onAzimuthChange(values.first)
                            onPitchChange(values.second)
                            onRollChange(values.third)
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = Color.DarkGray
                    ) {
                        Text(label, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.White)
                    }
                }
            }
        }
    }
}
