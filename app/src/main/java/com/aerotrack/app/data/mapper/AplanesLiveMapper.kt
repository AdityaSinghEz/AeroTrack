package com.aerotrack.app.data.mapper

import com.aerotrack.app.data.model.Aircraft
import com.aerotrack.app.data.model.DataSourceType
import com.aerotrack.app.data.model.dto.AplanesLiveAircraftDto
import com.google.gson.JsonPrimitive


fun AplanesLiveAircraftDto.toDomain(): Aircraft {
    return Aircraft(
        id          = hex,
        callsign    = flight?.trim() ?: hex,   // fallback to hex if no callsign
        registration = registration,
        typeCode    = typeCode,
        description = description,
        latitude    = resolveLatitude(),
        longitude   = resolveLongitude(),
        altitude    = resolveAltitude(),        // handles "ground" case
        track       = track ?: 0.0,
        groundSpeed = groundSpeed ?: 0.0,
        verticalRate = baroRate ?: 0,
        dataSourceType = dataSource?.toDataSourceType() ?: DataSourceType.UNKNOWN,
        isPositionStale = (seenPos ?: Double.MAX_VALUE) > 60.0,
        seenSeconds  = seen ?: 0.0,
        rssi         = rssi,
        isMilitary   = (dbFlags ?: 0) and 1 != 0,
    )
}

// "ground" string → 0, Int → feet
private fun AplanesLiveAircraftDto.resolveAltitude(): Int {
    return when (val raw = altBaro) {
        is JsonPrimitive -> if (raw.isString) 0 else raw.asInt
        else -> altGeom ?: 0
    }
}

// Use live position; fall back to lastPosition if stale
private fun AplanesLiveAircraftDto.resolveLatitude(): Double? =
    lat ?: lastPosition?.lat

private fun AplanesLiveAircraftDto.resolveLongitude(): Double? =
    lon ?: lastPosition?.lon

private fun String.toDataSourceType(): DataSourceType = when (this) {
    "adsb_icao"   -> DataSourceType.ADSB_DIRECT
    "mlat"        -> DataSourceType.MLAT
    "tisb_icao"   -> DataSourceType.TISB
    "adsc"        -> DataSourceType.ADSC
    "mode_s"      -> DataSourceType.MODE_S_ONLY   // no position
    else          -> DataSourceType.OTHER
}