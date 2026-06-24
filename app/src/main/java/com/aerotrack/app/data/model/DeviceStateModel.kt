package com.aerotrack.app.data.model

data class Location(val lat: Double, val lon: Double)

data class DeviceHeading(
    val degrees: Float,
    val compassPoint: String,
    val accuracy: HeadingAccuracy
)

enum class HeadingAccuracy { HIGH, MEDIUM, LOW, UNRELIABLE }

data class DeviceState (
    val location: Location?,
    val heading: DeviceHeading,
    val locationPermissionGranted: Boolean
)