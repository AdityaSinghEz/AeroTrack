package com.aerotrack.app

import android.app.Application
import com.aerotrack.app.core.CompassManager
import com.aerotrack.app.core.LocationProvider
import com.aerotrack.app.data.mock.MockAircraftSource
import com.aerotrack.app.data.mock.MockDeviceStateRepository
import com.aerotrack.app.data.model.Aircraft
import com.aerotrack.app.data.repository.DeviceStateRepository
import com.aerotrack.app.data.repository.RealDeviceStateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AeroTrackApplication : Application() {

    private val realRepository: DeviceStateRepository by lazy {
        RealDeviceStateRepository(
            locationProvider = LocationProvider(this),
            compassManager = CompassManager(this)
        )
    }

    val mockRepository: MockDeviceStateRepository by lazy {
        MockDeviceStateRepository()
    }

    val mockAircraftSource: MockAircraftSource by lazy {
        MockAircraftSource(context = this).also { it.start() }
    }

    private val _activeRepository: MutableStateFlow<DeviceStateRepository> by lazy {
        MutableStateFlow(realRepository)
    }
    val activeRepository: StateFlow<DeviceStateRepository> by lazy {
        _activeRepository.asStateFlow()
    }

    val realAircraftList = MutableStateFlow<List<Aircraft>>(emptyList())

    fun setMockMode(enabled: Boolean) {
        _activeRepository.value = if (enabled) mockRepository else realRepository
    }
}