package com.aerotrack.app.core

import android.content.Context
import androidx.core.content.ContextCompat
import com.google.android.gms.location.DeviceOrientationListener
import com.google.android.gms.location.DeviceOrientationRequest
import com.google.android.gms.location.FusedOrientationProviderClient
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

class CompassManager(private val context: Context) {
    private val _azimuth = MutableStateFlow(0f)
    val azimuth: StateFlow<Float> = _azimuth.asStateFlow()

    private val _headingError = MutableStateFlow(0f)
    val headingError: StateFlow<Float> = _headingError.asStateFlow()

    private val fusedOrientationClient: FusedOrientationProviderClient = LocationServices.getFusedOrientationProviderClient(context)

    private val orientationListener = DeviceOrientationListener { orientation ->
        _azimuth.value = orientation.headingDegrees.roundToInt().toFloat()
        _headingError.value = orientation.headingErrorDegrees
    }

    fun start() {
        val request = DeviceOrientationRequest.Builder(
            DeviceOrientationRequest.OUTPUT_PERIOD_DEFAULT
        ).build()

        fusedOrientationClient.requestOrientationUpdates(
            request,
            ContextCompat.getMainExecutor(context),
            orientationListener
        )
    }

    fun stop() {
        fusedOrientationClient.removeOrientationUpdates(orientationListener)
    }
}