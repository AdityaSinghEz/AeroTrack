package com.aerotrack.app.data.mock

import android.content.Context
import com.aerotrack.app.data.model.Aircraft
import com.aerotrack.app.data.model.DataSourceType
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

// --- JSON DTOs (only used inside this file) ---

private data class MockDataFile(
    @SerializedName("center") val center: MockCenter,
    @SerializedName("aircraft") val aircraft: List<MockAircraftDto>
)

private data class MockCenter(
    @SerializedName("lat") val lat: Double,
    @SerializedName("lon") val lon: Double
)

private data class MockAircraftDto(
    @SerializedName("id")              val id: String,
    @SerializedName("callsign")        val callsign: String,
    @SerializedName("registration")    val registration: String?,
    @SerializedName("typeCode")        val typeCode: String?,
    @SerializedName("description")     val description: String?,
    @SerializedName("latOffsetKm")     val latOffsetKm: Double,
    @SerializedName("lonOffsetKm")     val lonOffsetKm: Double,
    @SerializedName("altitudeFt")      val altitudeFt: Int,
    @SerializedName("groundSpeedKt")   val groundSpeedKt: Double,
    @SerializedName("trackDeg")        val trackDeg: Double,
    @SerializedName("verticalRateFpm") val verticalRateFpm: Int,
    @SerializedName("isMoving")        val isMoving: Boolean,
    @SerializedName("isMilitary")      val isMilitary: Boolean
)

// --- Runtime state for each aircraft ---

private data class AircraftState(
    val dto: MockAircraftDto,
    var currentLat: Double,
    var currentLon: Double
)

class MockAircraftSource(
    private val context: Context,
    private var tickIntervalMs: Long = 1000L
) {
    private val scope = CoroutineScope(Dispatchers.Default)
    private var animationJob: Job? = null

    private val _aircraft = MutableStateFlow<List<Aircraft>>(emptyList())
    val aircraft: StateFlow<List<Aircraft>> = _aircraft.asStateFlow()

    // Mutable so the dev screen can override it at runtime
    private var centerLat: Double = 21.1458
    private var centerLon: Double = 79.0882

    // Holds live positions for moving planes
    private var aircraftStates: List<AircraftState> = emptyList()
    private var countLimit: Int = Int.MAX_VALUE

    init {
        loadFromAssets()
    }

    private fun loadFromAssets() {
        val json = context.assets.open("mock_aircraft.json")
            .bufferedReader()
            .use { it.readText() }

        val file = Gson().fromJson(json, MockDataFile::class.java)

        centerLat = file.center.lat
        centerLon = file.center.lon

        // Convert each DTO into runtime state with an absolute starting position
        aircraftStates = file.aircraft.map { dto ->
            val (lat, lon) = offsetToLatLon(
                centerLat, centerLon,
                dto.latOffsetKm, dto.lonOffsetKm
            )
            AircraftState(dto = dto, currentLat = lat, currentLon = lon)
        }

        emitCurrentState()
    }

    fun setTickInterval(intervalMs: Long) {
        tickIntervalMs = intervalMs
        val wasRunning = animationJob?.isActive == true
        stop()
        if (wasRunning) start()
    }

    fun setCountLimit(limit: Int) {
        countLimit = limit
        emitCurrentState()
    }

    fun start() {
        animationJob?.cancel()
        animationJob = scope.launch {
            while (true) {
                delay(tickIntervalMs)
                tickMovingAircraft()
                emitCurrentState()
            }
        }
    }

    fun stop() {
        animationJob?.cancel()
        animationJob = null
    }

    // Called from DeveloperSettingsViewModel when center location is changed
    fun updateCenter(lat: Double, lon: Double) {
        // Recompute all absolute positions relative to the new center
        val file = loadFileFromAssets()
        centerLat = lat
        centerLon = lon
        aircraftStates = file.aircraft.map { dto ->
            val (newLat, newLon) = offsetToLatLon(lat, lon, dto.latOffsetKm, dto.lonOffsetKm)
            AircraftState(dto = dto, currentLat = newLat, currentLon = newLon)
        }
        emitCurrentState()
    }

    private fun loadFileFromAssets(): MockDataFile {
        val json = context.assets.open("mock_aircraft.json")
            .bufferedReader()
            .use { it.readText() }
        return Gson().fromJson(json, MockDataFile::class.java)
    }

    private fun tickMovingAircraft() {
        val elapsedHours = tickIntervalMs / 1000.0 / 3600.0

        aircraftStates.forEach { state ->
            if (!state.dto.isMoving) return@forEach

            val speedKmPerHour = state.dto.groundSpeedKt * 1.852
            val distanceKm = speedKmPerHour * elapsedHours
            val trackRad = Math.toRadians(state.dto.trackDeg)

            // Advance position along track heading
            // 1 degree latitude ≈ 111km, longitude varies with cos(lat)
            val deltaLat = (distanceKm * cos(trackRad)) / 111.0
            val deltaLon = (distanceKm * sin(trackRad)) /
                    (111.0 * cos(Math.toRadians(state.currentLat)))

            state.currentLat += deltaLat
            state.currentLon += deltaLon

            // Wrap: if plane drifts more than 400km from center, reset to
            // its original offset on the opposite side — keeps it in view
            val distFromCenter = haversineKm(
                state.currentLat, state.currentLon,
                centerLat, centerLon
            )
            if (distFromCenter > 400.0) {
                val (resetLat, resetLon) = offsetToLatLon(
                    centerLat, centerLon,
                    -state.dto.latOffsetKm,
                    -state.dto.lonOffsetKm
                )
                state.currentLat = resetLat
                state.currentLon = resetLon
            }
        }
    }

    private fun emitCurrentState() {
        _aircraft.value = aircraftStates.take(countLimit).map { state ->
            state.toAircraft()
        }
    }

    private fun AircraftState.toAircraft(): Aircraft {
        val callsign = dto.callsign.ifBlank { dto.id }
        return Aircraft(
            id              = dto.id,
            callsign        = callsign,
            latitude        = currentLat,
            longitude       = currentLon,
            altitude        = dto.altitudeFt,
            track           = dto.trackDeg,
            groundSpeed     = dto.groundSpeedKt,
            verticalRate    = dto.verticalRateFpm,
            registration    = dto.registration,
            typeCode        = dto.typeCode,
            description     = dto.description,
            dataSourceType  = DataSourceType.ADSB_DIRECT,
            isPositionStale = false,
            seenSeconds     = 0.0,
            rssi            = null,
            isMilitary      = dto.isMilitary
        )
    }

    // --- Geo helpers ---

    private fun offsetToLatLon(
        centerLat: Double,
        centerLon: Double,
        latOffsetKm: Double,
        lonOffsetKm: Double
    ): Pair<Double, Double> {
        val lat = centerLat + (latOffsetKm / 111.0)
        val lon = centerLon + (lonOffsetKm / (111.0 * cos(Math.toRadians(centerLat))))
        return Pair(lat, lon)
    }

    private fun haversineKm(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    }
}