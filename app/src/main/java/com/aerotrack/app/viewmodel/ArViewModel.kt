@file:OptIn(ExperimentalCoroutinesApi::class)

package com.aerotrack.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aerotrack.app.AeroTrackApplication
import com.aerotrack.app.ar.engine.ArProjectionEngine
import com.aerotrack.app.ar.model.ArDebugState
import com.aerotrack.app.ar.model.ArSensorMode
import com.aerotrack.app.ar.model.CameraFov
import com.aerotrack.app.ar.model.DeviceOrientation
import com.aerotrack.app.ar.model.NearestAircraftDebug
import com.aerotrack.app.ar.model.OrientationAccuracy
import com.aerotrack.app.ar.model.ScreenAircraft
import com.aerotrack.app.ar.sensor.MockOrientationSource
import com.aerotrack.app.ar.sensor.OrientationSource
import com.aerotrack.app.ar.sensor.RealOrientationSource
import com.aerotrack.app.data.mock.MockDeviceStateRepository
import com.aerotrack.app.data.model.Aircraft
import com.aerotrack.app.data.model.Location
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class ArViewModel(
    private val app: AeroTrackApplication
) : ViewModel() {


    private val realOrientationSource: RealOrientationSource by lazy {
        RealOrientationSource(app.applicationContext, useMagneticNorth = true)
    }

    val mockOrientationSource: MockOrientationSource by lazy {
        MockOrientationSource()
    }

    private val _sensorMode = MutableStateFlow(ArSensorMode.REAL)
    val sensorMode: StateFlow<ArSensorMode> = _sensorMode.asStateFlow()

    private val activeOrientationSource: StateFlow<OrientationSource> = _sensorMode
        .map { mode ->
            when (mode) {
                ArSensorMode.REAL -> realOrientationSource
                ArSensorMode.MOCK -> mockOrientationSource
                ArSensorMode.HYBRID -> realOrientationSource
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, realOrientationSource)

    val orientation: StateFlow<DeviceOrientation> = activeOrientationSource
        .flatMapLatest { source -> source.orientation }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeviceOrientation.IDENTITY)

    val orientationUpdateRate: StateFlow<Float> = activeOrientationSource
        .flatMapLatest { source -> source.updateRateHz }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0f)

    val orientationSourceName: StateFlow<String> = activeOrientationSource
        .map { it.sourceName }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "UNKNOWN")


    val location: StateFlow<Location?> = app.activeRepository
        .flatMapLatest { it.location }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)



    val aircraftList: StateFlow<List<Aircraft>> = app.activeRepository
        .flatMapLatest { repository ->
            if (repository is MockDeviceStateRepository) {
                app.mockAircraftSource.aircraft
            } else {
                app.realAircraftList
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())


    private val _cameraFov = MutableStateFlow(CameraFov.DEFAULT)
    val cameraFov: StateFlow<CameraFov> = _cameraFov.asStateFlow()


    private val _screenSize = MutableStateFlow(Pair(1080f, 1920f))
    val screenSize: StateFlow<Pair<Float, Float>> = _screenSize.asStateFlow()


    val screenAircraft: StateFlow<List<ScreenAircraft>> = combine(
        aircraftList,
        location,
        orientation,
        cameraFov,
        screenSize
    ) { aircraft, loc, orient, fov, (width, height) ->
        if (loc == null) return@combine emptyList()
        if (orient.accuracy == OrientationAccuracy.UNKNOWN) return@combine emptyList()

        ArProjectionEngine.projectToScreen(
            aircraft = aircraft,
            userLocation = loc,
            orientation = orient,
            fov = fov,
            screenWidth = width,
            screenHeight = height
        )

    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())


    val debugState: StateFlow<ArDebugState> = combine(
        orientation,
        orientationUpdateRate,
        orientationSourceName,
        location,
        cameraFov,
        screenSize,
        aircraftList,
        screenAircraft
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val orient = values[0] as DeviceOrientation
        val updateRate = values[1] as Float
        val sourceName = values[2] as String
        val loc = values[3] as Location?
        val fov = values[4] as CameraFov
        val (screenW, screenH) = values[5] as Pair<Float, Float>
        val allAircraft = values[6] as List<Aircraft>
        val projected = values[7] as List<ScreenAircraft>

        val inFrustum = projected.count { it.isInFrustum }
        val nearest = projected.filter { it.isInFrustum }.minByOrNull { it.distanceKm }

        ArDebugState(
            azimuth = orient.azimuth,
            pitch = orient.pitch,
            roll = orient.roll,
            orientationAccuracy = orient.accuracy,
            orientationSource = sourceName,
            sensorUpdateRateHz = updateRate,
            userLat = loc?.lat,
            userLon = loc?.lon,
            userAltM = 0.0,
            fovH = fov.horizontalDegrees,
            fovV = fov.verticalDegrees,
            screenWidth = screenW.toInt(),
            screenHeight = screenH.toInt(),
            totalAircraft = allAircraft.size,
            aircraftInFrustum = inFrustum,
            nearestAircraft = nearest?.let { sa ->
                NearestAircraftDebug(
                    callsign = sa.aircraft.callsign,
                    distanceKm = sa.distanceKm,
                    altitudeFt = sa.aircraft.altitude,
                    bearingDeg = sa.bearingDeg,
                    elevationDeg = sa.elevationDeg,
                    screenX = sa.screenX,
                    screenY = sa.screenY,
                    isVisible = sa.isInFrustum
                )
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ArDebugState())


    fun startSensors() {
        activeOrientationSource.value.start()
    }

    fun stopSensors() {
        realOrientationSource.stop()
        mockOrientationSource.stop()
    }

    fun setSensorMode(mode: ArSensorMode) {
        activeOrientationSource.value.stop()
        _sensorMode.value = mode
        activeOrientationSource.value.start()
    }

    fun updateScreenSize(width: Float, height: Float) {
        _screenSize.value = Pair(width, height)
    }

    fun updateCameraFov(horizontal: Float, vertical: Float) {
        _cameraFov.value = CameraFov(horizontal, vertical)
    }

    fun setMockAzimuth(degrees: Float) {
        mockOrientationSource.setAzimuth(degrees)
    }

    fun setMockPitch(degrees: Float) {
        mockOrientationSource.setPitch(degrees)
    }

    fun setMockRoll(degrees: Float) {
        mockOrientationSource.setRoll(degrees)
    }


    class Factory(private val app: AeroTrackApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ArViewModel(app) as T
        }
    }
}
