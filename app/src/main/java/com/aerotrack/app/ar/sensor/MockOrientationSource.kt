package com.aerotrack.app.ar.sensor

import com.aerotrack.app.ar.model.DeviceOrientation
import com.aerotrack.app.ar.model.OrientationAccuracy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.cos
import kotlin.math.sin

class MockOrientationSource : OrientationSource {

    override val sourceName: String = "MOCK"

    private val _orientation = MutableStateFlow(DeviceOrientation.IDENTITY)
    override val orientation: StateFlow<DeviceOrientation> = _orientation.asStateFlow()

    private val _updateRateHz = MutableStateFlow(60f)
    override val updateRateHz: StateFlow<Float> = _updateRateHz.asStateFlow()

    private var currentAzimuth = 0f
    private var currentPitch = 0f
    private var currentRoll = 0f

    override fun start() {
        updateOrientation()
    }

    override fun stop() {
        // No-op
    }

    fun setAzimuth(degrees: Float) {
        currentAzimuth = degrees.coerceIn(0f, 360f)
        updateOrientation()
    }

    fun setPitch(degrees: Float) {
        currentPitch = degrees.coerceIn(-90f, 90f)
        updateOrientation()
    }

    fun setRoll(degrees: Float) {
        currentRoll = degrees.coerceIn(-180f, 180f)
        updateOrientation()
    }

    fun setOrientation(azimuth: Float, pitch: Float, roll: Float) {
        currentAzimuth = azimuth.coerceIn(0f, 360f)
        currentPitch = pitch.coerceIn(-90f, 90f)
        currentRoll = roll.coerceIn(-180f, 180f)
        updateOrientation()
    }

    private fun updateOrientation() {
        val rotationMatrix = eulerToRotationMatrix(
            azimuthDeg = currentAzimuth,
            pitchDeg = currentPitch,
            rollDeg = currentRoll
        )

        _orientation.value = DeviceOrientation(
            azimuth = currentAzimuth,
            pitch = currentPitch,
            roll = currentRoll,
            rotationMatrix = rotationMatrix,
            accuracy = OrientationAccuracy.HIGH,
            timestamp = System.currentTimeMillis()
        )
    }

    private fun eulerToRotationMatrix(
        azimuthDeg: Float,
        pitchDeg: Float,
        rollDeg: Float
    ): FloatArray {
        val az = Math.toRadians(azimuthDeg.toDouble())
        val pi = Math.toRadians(pitchDeg.toDouble())
        val ro = Math.toRadians(rollDeg.toDouble())

        val cosAz = cos(az)
        val sinAz = sin(az)
        val cosPi = cos(pi)
        val sinPi = sin(pi)
        val cosRo = cos(ro)
        val sinRo = sin(ro)

        return floatArrayOf(
            (cosAz * cosRo + sinAz * sinPi * sinRo).toFloat(),
            (sinAz * cosPi).toFloat(),
            (-cosAz * sinRo + sinAz * sinPi * cosRo).toFloat(),

            (-sinAz * cosRo + cosAz * sinPi * sinRo).toFloat(),
            (cosAz * cosPi).toFloat(),
            (sinAz * sinRo + cosAz * sinPi * cosRo).toFloat(),

            (cosPi * sinRo).toFloat(),
            (-sinPi).toFloat(),
            (cosPi * cosRo).toFloat()
        )
    }
}
