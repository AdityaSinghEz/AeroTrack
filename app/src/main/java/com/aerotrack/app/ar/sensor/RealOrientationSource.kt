package com.aerotrack.app.ar.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.aerotrack.app.ar.model.DeviceOrientation
import com.aerotrack.app.ar.model.OrientationAccuracy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

class RealOrientationSource(
    context: Context,
    private val useMagneticNorth: Boolean = true
) : OrientationSource, SensorEventListener {

    override val sourceName: String = if (useMagneticNorth) "REAL (Magnetic)" else "REAL (Game)"

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val rotationSensor: Sensor? = if (useMagneticNorth) {
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    } else {
        sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
    }

    private val _orientation = MutableStateFlow(DeviceOrientation.IDENTITY)
    override val orientation: StateFlow<DeviceOrientation> = _orientation.asStateFlow()

    private val _updateRateHz = MutableStateFlow(0f)
    override val updateRateHz: StateFlow<Float> = _updateRateHz.asStateFlow()

    // For calculating update rate
    private var updateCount = 0
    private var rateCalculationStartTime = 0L

    // Reusable arrays
    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var currentAccuracy = OrientationAccuracy.UNKNOWN

    override fun start() {
        rotationSensor?.let { sensor ->
            sensorManager.registerListener(
                this,
                sensor,
                SensorManager.SENSOR_DELAY_GAME
            )
            rateCalculationStartTime = System.currentTimeMillis()
            updateCount = 0
        }
    }

    override fun stop() {
        sensorManager.unregisterListener(this)
        _updateRateHz.value = 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR &&
            event.sensor.type != Sensor.TYPE_GAME_ROTATION_VECTOR) return

        // Convert quaternion to rotation matrix
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)

        // Remap coordinate system for portrait orientation
        val remappedMatrix = FloatArray(9)
        SensorManager.remapCoordinateSystem(
            rotationMatrix,
            SensorManager.AXIS_X,
            SensorManager.AXIS_Z,
            remappedMatrix
        )

        SensorManager.getOrientation(remappedMatrix, orientationAngles)

        val azimuthRad = orientationAngles[0]
        val pitchRad = orientationAngles[1]
        val rollRad = orientationAngles[2]

        var azimuthDeg = Math.toDegrees(azimuthRad.toDouble()).toFloat()
        val pitchDeg = Math.toDegrees(pitchRad.toDouble()).toFloat()
        val rollDeg = Math.toDegrees(rollRad.toDouble()).toFloat()

        if (azimuthDeg < 0) azimuthDeg += 360f

        _orientation.value = DeviceOrientation(
            azimuth = azimuthDeg,
            pitch = pitchDeg,
            roll = rollDeg,
            rotationMatrix = remappedMatrix.copyOf(),
            accuracy = currentAccuracy,
            timestamp = System.currentTimeMillis()
        )

        // Update rate calculation
        updateCount++
        val now = System.currentTimeMillis()
        val elapsed = now - rateCalculationStartTime
        if (elapsed >= 1000) {
            _updateRateHz.value = (updateCount * 1000f / elapsed).roundToInt().toFloat()
            updateCount = 0
            rateCalculationStartTime = now
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        currentAccuracy = when (accuracy) {
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> OrientationAccuracy.HIGH
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> OrientationAccuracy.MEDIUM
            SensorManager.SENSOR_STATUS_ACCURACY_LOW -> OrientationAccuracy.LOW
            SensorManager.SENSOR_STATUS_UNRELIABLE -> OrientationAccuracy.UNRELIABLE
            else -> OrientationAccuracy.UNKNOWN
        }
    }
}
