package com.aerotrack.app.data.repository

import com.aerotrack.app.data.model.DeviceHeading
import com.aerotrack.app.data.model.DeviceState
import com.aerotrack.app.data.model.Location
import kotlinx.coroutines.flow.StateFlow

interface DeviceStateRepository {
    // Individual streams
    val location: StateFlow<Location?>
    val heading: StateFlow<DeviceHeading>
    val locationPermission: StateFlow<Boolean>

    // Combined stream
    val deviceState: StateFlow<DeviceState>

    // Lifecycle
    fun startLocationUpdates()
    fun stopLocationUpdates()
    fun startHeadingUpdates()
    fun stopHeadingUpdates()

    // One-shot
    suspend fun getLastLocation(): Location?

    // Permission signal
    fun onLocationPermissionResult(granted: Boolean)
}