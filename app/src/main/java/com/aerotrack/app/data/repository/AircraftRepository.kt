package com.aerotrack.app.data.repository

import com.aerotrack.app.data.mapper.toDomain
import com.aerotrack.app.data.model.Aircraft
import com.aerotrack.app.data.model.dto.AplanesLiveAircraftDto
import com.aerotrack.app.data.remote.AplanesLiveApiService

interface AircraftRepository {
    suspend fun getAircraftNearLocation(lat: Double, lon: Double, radiusNm: Int): Result<List<Aircraft>>
}

class AplanesLiveAircraftRepository(
    private val api: AplanesLiveApiService
) : AircraftRepository {
    override suspend fun getAircraftNearLocation(
        lat: Double, lon: Double, radiusNm: Int
    ): Result<List<Aircraft>> = runCatching {
        val response = api.getAircraftNearPoint(lat, lon, radiusNm)
        response.aircraft
            .filter { it.hasValidPosition() }
            .map { it.toDomain() }
    }
}

private fun AplanesLiveAircraftDto.hasValidPosition(): Boolean {
    // Aircraft with no position data (mode_s only) are not useful for the radar view
    return (lat != null && lon != null) || lastPosition != null
}