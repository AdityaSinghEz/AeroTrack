package com.aerotrack.app.data.mock

import com.aerotrack.app.core.GeoUtils
import com.aerotrack.app.data.model.DeviceHeading
import com.aerotrack.app.data.model.DeviceState
import com.aerotrack.app.data.model.HeadingAccuracy
import com.aerotrack.app.data.model.Location
import com.aerotrack.app.data.repository.DeviceStateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MockDeviceStateRepository(
    initialLat: Double = 21.1458,
    initialLon: Double = 79.0882
) : DeviceStateRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _location = MutableStateFlow<Location?>(
        Location(initialLat, initialLon)
    )
    override val location: StateFlow<Location?> = _location

    private val _heading = MutableStateFlow(
        DeviceHeading(
            degrees = 0f,
            compassPoint = "N",
            accuracy = HeadingAccuracy.HIGH
        )
    )
    override val heading: StateFlow<DeviceHeading> = _heading

    private val _locationPermission = MutableStateFlow(true)
    override val locationPermission: StateFlow<Boolean> = _locationPermission

    override val deviceState: StateFlow<DeviceState> = combine(
        _location,
        _heading,
        _locationPermission
    ) { loc, hdg, perm ->
        DeviceState(
            location = loc,
            heading = hdg,
            locationPermissionGranted = perm
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DeviceState(
            location = Location(initialLat, initialLon),
            heading = DeviceHeading(0f, "N", HeadingAccuracy.HIGH),
            locationPermissionGranted = true
        )
    )

    // --- Simulation controls (called from DeveloperSettingsViewModel) ---

    fun simulateLocation(lat: Double, lon: Double) {
        _location.value = Location(lat, lon)
    }

    fun simulateHeading(degrees: Float) {
        _heading.value = DeviceHeading(
            degrees = degrees,
            compassPoint = GeoUtils.headingToCompass(degrees),
            accuracy = HeadingAccuracy.HIGH
        )
    }

    // --- DeviceStateRepository interface ---

    override fun startLocationUpdates() = Unit   // no-op, location is simulated
    override fun stopLocationUpdates()  = Unit
    override fun startHeadingUpdates()  = Unit
    override fun stopHeadingUpdates()   = Unit

    override suspend fun getLastLocation(): Location? = _location.value

    override fun onLocationPermissionResult(granted: Boolean) {
        _locationPermission.value = granted
    }
}