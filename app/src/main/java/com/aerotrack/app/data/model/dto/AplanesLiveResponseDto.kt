package com.aerotrack.app.data.model.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName


data class AplanesLiveResponseDto(
    @SerializedName("ac")     val aircraft: List<AplanesLiveAircraftDto> = emptyList(),
    @SerializedName("msg")    val message: String,
    @SerializedName("now")    val now: Long,           // Unix epoch ms
    @SerializedName("total")  val total: Int,
    @SerializedName("ctime")  val cacheTime: Long,
    @SerializedName("ptime")  val processingTimeMs: Int
)

data class AplanesLiveAircraftDto(
    // Identity
    @SerializedName("hex")         val hex: String,            // ICAO 24-bit
    @SerializedName("flight")      val flight: String?,        // callsign (trim whitespace!)
    @SerializedName("r")           val registration: String?,  // tail number
    @SerializedName("t")           val typeCode: String?,      // ICAO type e.g. "B738"
    @SerializedName("desc")        val description: String?,   // "BOEING 737-800"
    @SerializedName("type")        val dataSource: String?,    // adsb_icao, mlat, tisb, etc.
    @SerializedName("dbFlags")     val dbFlags: Int?,

    // Position
    @SerializedName("lat")         val lat: Double?,
    @SerializedName("lon")         val lon: Double?,
    @SerializedName("alt_baro")    val altBaro: JsonElement?,  // CAREFUL: Int OR "ground"
    @SerializedName("alt_geom")    val altGeom: Int?,

    // Motion
    @SerializedName("gs")          val groundSpeed: Double?,   // knots
    @SerializedName("track")       val track: Double?,         // degrees 0-359
    @SerializedName("baro_rate")   val baroRate: Int?,         // fpm
    @SerializedName("geom_rate")   val geomRate: Int?,
    @SerializedName("roll")        val roll: Double?,

    // Heading (multiple sources)
    @SerializedName("mag_heading")  val magHeading: Double?,
    @SerializedName("true_heading") val trueHeading: Double?,

    // Nav
    @SerializedName("squawk")       val squawk: String?,
    @SerializedName("emergency")    val emergency: String?,
    @SerializedName("category")     val category: String?,     // A0-D7

    // Staleness
    @SerializedName("seen")         val seen: Double?,         // seconds ago
    @SerializedName("seen_pos")     val seenPos: Double?,      // seconds ago for position
    @SerializedName("lastPosition") val lastPosition: LastPositionDto?,

    // Signal
    @SerializedName("rssi")         val rssi: Double?,         // dBFS, always negative

    // Weather derived
    @SerializedName("wd")           val windDirection: Int?,
    @SerializedName("ws")           val windSpeed: Int?,
    @SerializedName("oat")          val outsideAirTemp: Double?,
)

data class LastPositionDto(
    @SerializedName("lat")      val lat: Double,
    @SerializedName("lon")      val lon: Double,
    @SerializedName("nic")      val nic: Int,
    @SerializedName("rc")       val rc: Int,
    @SerializedName("seen_pos") val seenPos: Double
)