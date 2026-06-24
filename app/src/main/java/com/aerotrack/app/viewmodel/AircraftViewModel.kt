package com.aerotrack.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aerotrack.app.data.repository.AircraftRepository
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModelProvider
import com.aerotrack.app.AeroTrackApplication
import com.aerotrack.app.data.mock.MockDeviceStateRepository
import com.aerotrack.app.data.model.Aircraft
import com.aerotrack.app.data.model.DeviceHeading
import com.aerotrack.app.data.model.HeadingAccuracy
import com.aerotrack.app.data.model.Location
import com.aerotrack.app.data.remote.RetrofitClient
import com.aerotrack.app.data.repository.AplanesLiveAircraftRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

class AircraftViewModel(
    private val app: AeroTrackApplication
) : ViewModel() {

    private val aircraftRepository: AircraftRepository = AplanesLiveAircraftRepository(
        RetrofitClient.api
    )

    // UI State
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // expose location stream directly
    val location: StateFlow<Location?> = app.activeRepository.flatMapLatest { it.location }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val heading: StateFlow<DeviceHeading> = app.activeRepository
        .flatMapLatest { it.heading }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DeviceHeading(0f, "N", HeadingAccuracy.UNRELIABLE)
        )

    // single source of truth
    val aircraftList: StateFlow<List<Aircraft>> = app.activeRepository
        .flatMapLatest { repository ->
            if (repository is MockDeviceStateRepository) {
                app.mockAircraftSource.aircraft
            } else {
                app.realAircraftList
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        observeLocationForRealFetches()
    }

    private fun observeLocationForRealFetches() {
        viewModelScope.launch {
            app.activeRepository
                .flatMapLatest { repository ->
                    if (repository is MockDeviceStateRepository) {
                        flowOf(null)
                    } else {
                        repository.location
                    }
                }
                .collect { location ->
                    location ?: return@collect
                    fetchAircraft(location.lat, location.lon)
                }
        }
    }

    fun refresh() {
        val repo = app.activeRepository.value
        if (repo is com.aerotrack.app.data.mock.MockDeviceStateRepository) return

        val current = repo.location.value ?: return
        viewModelScope.launch {
            fetchAircraft(current.lat, current.lon)
        }
    }

    fun onLocationPermissionGranted(granted: Boolean) {
        app.activeRepository.value.onLocationPermissionResult(granted)
    }

    private suspend fun fetchAircraft(lat: Double, lon: Double, radiusNm: Int = 50) {
        _isLoading.value = true
        _error.value = null

        try {
            aircraftRepository
                .getAircraftNearLocation(
                    lat = lat,
                    lon = lon,
                    radiusNm = radiusNm
                )
                .onSuccess { list -> app.realAircraftList.value = list }
                .onFailure { _error.value = it.message ?: "Unknown error" }
        } catch (e: Exception) {
            _error.value = e.message ?: "Unknown error"
        } finally {
            _isLoading.value = false
        }
    }

    class Factory(
        private val app: AeroTrackApplication
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AircraftViewModel(app) as T
        }
    }
}