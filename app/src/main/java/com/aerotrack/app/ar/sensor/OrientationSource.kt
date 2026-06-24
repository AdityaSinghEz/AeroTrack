package com.aerotrack.app.ar.sensor

import com.aerotrack.app.ar.model.DeviceOrientation
import kotlinx.coroutines.flow.StateFlow

interface OrientationSource {
    val orientation: StateFlow<DeviceOrientation>
    val updateRateHz: StateFlow<Float>
    val sourceName: String

    fun start()
    fun stop()
}
