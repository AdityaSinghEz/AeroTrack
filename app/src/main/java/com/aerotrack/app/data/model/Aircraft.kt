package com.aerotrack.app.data.model

data class Aircraft(
    val id: String,
    val callsign: String,
    val latitude: Double?,
    val longitude: Double?,
    val altitude: Int,
    val track: Double,
    val groundSpeed: Double,
    val verticalRate: Int,

    val registration: String?,          // was only available in FR24 summary endpoint
    val typeCode: String?,              // e.g. "B738"
    val description: String?,           // e.g. "BOEING 737-800"
    val dataSourceType: DataSourceType, // data quality indicator
    val isPositionStale: Boolean,       // seen_pos > 60s
    val seenSeconds: Double,            // how long since last message
    val rssi: Double?,                  // signal strength, debug useful
    val isMilitary: Boolean,            // dbFlags & 1
)

enum class DataSourceType {
    ADSB_DIRECT,   // Best quality
    MLAT,          // Calculated, can have outliers
    TISB,          // Secondary radar, lower accuracy
    ADSC,          // Satellite, ocean coverage
    MODE_S_ONLY,   // No position
    OTHER,
    UNKNOWN
}