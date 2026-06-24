package com.aerotrack.app.data.repository

import com.aerotrack.app.core.CompassManager
import com.aerotrack.app.core.GeoUtils
import com.aerotrack.app.core.LocationProvider
import com.aerotrack.app.data.model.DeviceHeading
import com.aerotrack.app.data.model.DeviceState
import com.aerotrack.app.data.model.HeadingAccuracy
import com.aerotrack.app.data.model.Location
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RealDeviceStateRepository(
    private val locationProvider: LocationProvider,
    private val compassManager: CompassManager
): DeviceStateRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // Individual streams
    private val _location = MutableStateFlow<Location?>(null)
    override val location: StateFlow<Location?> = _location

    private val _locationPermission = MutableStateFlow(false)
    override val locationPermission: StateFlow<Boolean> = _locationPermission

    override val heading: StateFlow<DeviceHeading> = combine(
        compassManager.azimuth,

        compassManager.headingError
    ) { degrees, errorDegrees ->
        DeviceHeading(
            degrees = degrees,
            compassPoint = GeoUtils.headingToCompass(degrees),
            accuracy = errorDegrees.toHeadingAccuracy()
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DeviceHeading(
            degrees = 0f,
            compassPoint = "N",
            accuracy = HeadingAccuracy.UNRELIABLE
        )
    )

    // Combined stream
    override val deviceState: StateFlow<DeviceState> = combine(
        _location,
        heading,
        _locationPermission
    ) {
        loc, heading, permGranted ->
        DeviceState(
            location = loc,
            heading = heading,
            locationPermissionGranted = permGranted
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DeviceState(
            location = null,
            heading = DeviceHeading(0f, "N", HeadingAccuracy.UNRELIABLE),
            locationPermissionGranted = false
        )
    )

    init {
        startHeadingUpdates()
    }

    // Lifecycle
    override fun startLocationUpdates() {
        scope.launch {
            val androidLocation = locationProvider.getCurrentLocation()
            _location.value = androidLocation?.let {
                Location(lat = it.latitude, lon = it.longitude)
            }
        }
    }

    override fun stopLocationUpdates() {
        TODO("Not yet implemented")
    }

    override fun startHeadingUpdates() {
        compassManager.start()
    }

    override fun stopHeadingUpdates() {
        compassManager.stop()
    }

    // One-shot
    override suspend fun getLastLocation(): Location? {
        return locationProvider.getCurrentLocation()?.let {
            Location(lat = it.latitude, lon = it.longitude)
        }
    }

    // Permission
    override fun onLocationPermissionResult(granted: Boolean) {
        _locationPermission.value = granted
        if (granted) startLocationUpdates()
    }

    private fun Float.toHeadingAccuracy(): HeadingAccuracy = when {
        this < 10f -> HeadingAccuracy.HIGH
        this < 20f -> HeadingAccuracy.MEDIUM
        this < 45f -> HeadingAccuracy.LOW
        else       -> HeadingAccuracy.UNRELIABLE
    }
}