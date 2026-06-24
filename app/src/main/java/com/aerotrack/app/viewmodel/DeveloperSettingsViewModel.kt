package com.aerotrack.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aerotrack.app.AeroTrackApplication
import com.aerotrack.app.data.mock.MockDeviceStateRepository
import com.aerotrack.app.data.model.DeviceHeading
import com.aerotrack.app.data.model.HeadingAccuracy
import com.aerotrack.app.data.model.Location
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class MockConfig(
    val mockMode: Boolean = false,
    val centerLat: Double = 21.1458,
    val centerLon: Double = 79.0882,
    val animationSpeed: Float = 1.0f,
    val aircraftCountLimit: Int = 30,
    val simulatedHeading: Float = 0f
)

class DeveloperSettingsViewModel(
    private val app: AeroTrackApplication
) : ViewModel() {

    private val _mockConfig = MutableStateFlow(MockConfig(
        mockMode = app.activeRepository.value is MockDeviceStateRepository,
        centerLat = app.mockRepository.location.value?.lat ?: 21.1458,
        centerLon = app.mockRepository.location.value?.lon ?: 79.0882,
        simulatedHeading = app.mockRepository.heading.value.degrees
    ))
    val mockConfig: StateFlow<MockConfig> = _mockConfig.asStateFlow()

    // flatMapLatest — re-subscribes whenever activeRepository swaps
    val location: StateFlow<Location?> = app.activeRepository
        .flatMapLatest { repository -> repository.location }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val heading: StateFlow<DeviceHeading> = app.activeRepository
        .flatMapLatest { repository -> repository.heading }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DeviceHeading(0f, "N", HeadingAccuracy.UNRELIABLE)
        )

    fun setMockMode(enabled: Boolean) {
        _mockConfig.value = _mockConfig.value.copy(mockMode = enabled)
        app.setMockMode(enabled)
    }

    fun setMockCenter(lat: Double, lon: Double) {
        _mockConfig.value = _mockConfig.value.copy(centerLat = lat, centerLon = lon)
        app.mockAircraftSource.updateCenter(lat, lon)
        app.mockRepository.simulateLocation(lat, lon)
    }

    fun setAnimationSpeed(speed: Float) {
        _mockConfig.value = _mockConfig.value.copy(animationSpeed = speed)
        val intervalMs = (1000f / speed).toLong().coerceIn(100L, 5000L)
        app.mockAircraftSource.setTickInterval(intervalMs)
    }

    fun setAircraftCountLimit(count: Int) {
        _mockConfig.value = _mockConfig.value.copy(aircraftCountLimit = count)
        app.mockAircraftSource.setCountLimit(count)
    }

    fun setSimulatedHeading(degrees: Float) {
        _mockConfig.value = _mockConfig.value.copy(simulatedHeading = degrees)
        app.mockRepository.simulateHeading(degrees)
    }

    fun resetMockToDefaults() {
        val defaults = MockConfig()
        _mockConfig.value = defaults
        app.mockAircraftSource.updateCenter(defaults.centerLat, defaults.centerLon)
        app.mockAircraftSource.setTickInterval(1000L)
        app.mockAircraftSource.setCountLimit(defaults.aircraftCountLimit)
        app.mockRepository.simulateHeading(defaults.simulatedHeading)
    }

    class Factory(private val app: AeroTrackApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DeveloperSettingsViewModel(app) as T
        }
    }
}