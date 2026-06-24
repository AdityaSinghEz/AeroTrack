package com.aerotrack.app.ar.model

import com.aerotrack.app.data.model.Aircraft

data class DeviceOrientation(
    val azimuth: Float,      // 0-360° from North
    val pitch: Float,        // -90 to +90° from horizontal
    val roll: Float,         // -180 to +180° from upright
    val rotationMatrix: FloatArray,  // 3x3 rotation matrix for transformations
    val accuracy: OrientationAccuracy,
    val timestamp: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DeviceOrientation) return false
        return azimuth == other.azimuth &&
                pitch == other.pitch &&
                roll == other.roll &&
                rotationMatrix.contentEquals(other.rotationMatrix)
    }

    override fun hashCode(): Int {
        var result = azimuth.hashCode()
        result = 31 * result + pitch.hashCode()
        result = 31 * result + roll.hashCode()
        result = 31 * result + rotationMatrix.contentHashCode()
        return result
    }

    companion object {
        val IDENTITY = DeviceOrientation(
            azimuth = 0f,
            pitch = 0f,
            roll = 0f,
            rotationMatrix = floatArrayOf(
                1f, 0f, 0f,
                0f, 1f, 0f,
                0f, 0f, 1f
            ),
            accuracy = OrientationAccuracy.UNKNOWN
        )
    }
}

enum class OrientationAccuracy {
    HIGH,       // Sensor calibrated, reliable
    MEDIUM,     // Usable but may drift
    LOW,        // Magnetic interference likely
    UNRELIABLE, // Sensor uncalibrated
    UNKNOWN     // No accuracy info available
}

data class CameraFov(
    val horizontalDegrees: Float,
    val verticalDegrees: Float
) {
    companion object {
        // Reasonable defaults for most phone cameras
        val DEFAULT = CameraFov(
            horizontalDegrees = 66f,
            verticalDegrees = 50f
        )
    }
}

data class ScreenAircraft(
    val aircraft: Aircraft,

    val screenX: Float,
    val screenY: Float,

    val distanceKm: Double,
    val bearingDeg: Double,       // Compass bearing from user to aircraft
    val elevationDeg: Double,     // Angle above horizon

    val isInFrustum: Boolean,
    val offScreenDirection: OffScreenDirection?
) {
    val renderPriority: Double
        get() = -distanceKm  // Negative so closer = higher priority
}

enum class OffScreenDirection {
    LEFT,
    RIGHT,
    UP,
    DOWN,
    BEHIND  // Aircraft is behind the camera
}

data class ArDebugState(
    val azimuth: Float = 0f,
    val pitch: Float = 0f,
    val roll: Float = 0f,
    val orientationAccuracy: OrientationAccuracy = OrientationAccuracy.UNKNOWN,
    val orientationSource: String = "UNKNOWN",
    val sensorUpdateRateHz: Float = 0f,

    val userLat: Double? = null,
    val userLon: Double? = null,
    val userAltM: Double? = null,

    val fovH: Float = 0f,
    val fovV: Float = 0f,
    val screenWidth: Int = 0,
    val screenHeight: Int = 0,

    val totalAircraft: Int = 0,
    val aircraftInFrustum: Int = 0,
    val nearestAircraft: NearestAircraftDebug? = null
)

data class NearestAircraftDebug(
    val callsign: String,
    val distanceKm: Double,
    val altitudeFt: Int,
    val bearingDeg: Double,
    val elevationDeg: Double,
    val screenX: Float,
    val screenY: Float,
    val isVisible: Boolean
)

enum class ArSensorMode {
    REAL,   
    MOCK,   
    HYBRID  
}
