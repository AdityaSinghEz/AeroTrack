package com.aerotrack.app.data.remote

import com.aerotrack.app.data.model.dto.AplanesLiveResponseDto
import retrofit2.http.GET
import retrofit2.http.Path

interface AplanesLiveApiService {
    @GET("point/{lat}/{lon}/{radius}")
    suspend fun getAircraftNearPoint(
        @Path("lat")    lat: Double,
        @Path("lon")    lon: Double,
        @Path("radius") radiusNm: Int = 50
    ): AplanesLiveResponseDto

    @GET("hex/{hex}")
    suspend fun getAircraftByHex(@Path("hex") hex: String): AplanesLiveResponseDto

    @GET("callsign/{callsign}")
    suspend fun getAircraftByCallsign(@Path("callsign") callsign: String): AplanesLiveResponseDto
}