package com.aerotrack.app.ui.screen

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aerotrack.app.AeroTrackApplication
import com.aerotrack.app.core.GeoUtils
import com.aerotrack.app.data.model.Aircraft
import com.aerotrack.app.data.model.Location
import com.aerotrack.app.ui.components.DataChip
import com.aerotrack.app.ui.components.ExpandedDetail
import com.aerotrack.app.ui.components.MiniChip
import com.aerotrack.app.ui.components.formatVerticalRate
import com.aerotrack.app.ui.components.verticalRateColor
import com.aerotrack.app.viewmodel.AircraftViewModel
import kotlin.math.cos
import kotlin.math.sin

// Radar constants
private const val RADAR_RANGE_NM  = 50f
private const val LABEL_RANGE_NM  = 20f   // only show labels inside this range
private const val NM_TO_KM        = 1.852f
private const val SWEEP_DURATION_MS = 4000

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadarScreen() {
    val context = LocalContext.current
    val app     = context.applicationContext as AeroTrackApplication

    val viewModel: AircraftViewModel = viewModel(
        factory = AircraftViewModel.Factory(app)
    )

    val aircraftList by viewModel.aircraftList.collectAsStateWithLifecycle()
    val location     by viewModel.location.collectAsStateWithLifecycle()
    val heading      by viewModel.heading.collectAsStateWithLifecycle()

    // Sweep animation — one full rotation every SWEEP_DURATION_MS
    val infiniteTransition = rememberInfiniteTransition(label = "sweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue   = 0f,
        targetValue    = 360f,
        animationSpec  = infiniteRepeatable(
            animation  = tween(SWEEP_DURATION_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweepAngle"
    )

    // Bottom sheet state
    var selectedAircraft by remember { mutableStateOf<Aircraft?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    val textMeasurer = rememberTextMeasurer()

    // Theme colors extracted here — Canvas lambdas can't call @Composable functions
    val colorScheme         = MaterialTheme.colorScheme
    val radarBackground     = colorScheme.surface
    val ringColor           = colorScheme.outline.copy(alpha = 0.25f)
    val cardinalColor       = colorScheme.onSurface.copy(alpha = 0.5f)
    val sweepColor          = colorScheme.primary
    val dotColor            = colorScheme.primary
    val militaryDotColor    = colorScheme.error
    val labelCallsignColor  = colorScheme.onSurface
    val labelAltColor       = colorScheme.onSurfaceVariant
    val centerDotColor      = colorScheme.primary
    val staleColor          = colorScheme.outline

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Radar") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.surface
                ),
                actions = {
                    // Heading badge
                    Surface(
                        color = colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "${heading.degrees.toInt()}° ${heading.compassPoint}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = colorScheme.onSecondaryContainer
                        )
                    }
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        // Handle aircraft tap — find closest aircraft to tap point
                        // Full tap detection is handled inside the canvas draw block
                        // via a separate pointer input modifier below
                        indication = null,
                        interactionSource = remember {
                            androidx.compose.foundation.interaction.MutableInteractionSource()
                        }
                    ) { /* handled by pointerInput below */ }
            ) {
                val center   = Offset(size.width / 2f, size.height / 2f)
                val radarRadius = minOf(size.width, size.height) / 2f * 0.9f

                // px per nm
                val scale = radarRadius / RADAR_RANGE_NM

                // The entire radar rotates so the device heading points up
                // rotate(-heading) means north drifts behind as you turn right
                rotate(
                    degrees = -heading.degrees,
                    pivot   = center
                ) {
                    drawRadarBackground(center, radarRadius, radarBackground)
                    drawRangeRings(center, radarRadius, scale, ringColor, textMeasurer)
                    drawCardinalLabels(center, radarRadius, cardinalColor, textMeasurer)
                    drawSweepLine(center, radarRadius, sweepAngle, sweepColor)
                    drawAircraft(
                        aircraft        = aircraftList,
                        userLocation    = location,
                        center          = center,
                        scale           = scale,
                        textMeasurer    = textMeasurer,
                        dotColor        = dotColor,
                        militaryColor   = militaryDotColor,
                        callsignColor   = labelCallsignColor,
                        altColor        = labelAltColor,
                        staleColor      = staleColor
                    )
                }

                // Center dot — drawn outside the rotation so it's always on top
                drawCircle(
                    color  = centerDotColor,
                    radius = 6f,
                    center = center
                )
            }

            // Tap detection overlay — separate from Canvas drawing
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        Modifier.pointerInput(aircraftList, location, heading.degrees) {
                           detectTapGestures { tapOffset ->
                                val center      = Offset(size.width / 2f, size.height / 2f)
                                val radarRadius = minOf(size.width, size.height) / 2f * 0.9f
                                val scale       = radarRadius / RADAR_RANGE_NM
                                val loc         = location ?: return@detectTapGestures

                                // Find aircraft closest to the tap point
                                val tapped = aircraftList
                                    .filter { it.latitude != null && it.longitude != null }
                                    .minByOrNull { plane ->
                                        val pos = aircraftScreenPosition(
                                            plane, loc, center, scale, heading.degrees
                                        ) ?: return@minByOrNull Float.MAX_VALUE
                                        (pos - tapOffset).getDistance()
                                    }

                                // Only register tap if within 30px of a blip
                                tapped?.let { plane ->
                                    val pos = aircraftScreenPosition(
                                        plane, loc, center, scale, heading.degrees
                                    )
                                    if (pos != null && (pos - tapOffset).getDistance() < 30f) {
                                        selectedAircraft = plane
                                    }
                                }
                            }
                        }
                    )
            )

            // Aircraft count badge
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
                color = colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "${aircraftList.size} within ${RADAR_RANGE_NM.toInt()}nm",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onPrimaryContainer
                )
            }
        }
    }

    // Bottom sheet
    if (selectedAircraft != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedAircraft = null },
            sheetState       = sheetState,
            dragHandle       = { BottomSheetDefaults.DragHandle() }
        ) {
            AircraftBottomSheetContent(
                plane        = selectedAircraft!!,
                userLocation = location
            )
        }
    }
}

// --- Bottom sheet content ---

@Composable
private fun AircraftBottomSheetContent(
    plane: Aircraft,
    userLocation: Location?
) {
    val distanceKm = userLocation?.let { loc ->
        GeoUtils.distance(
            loc.lat, loc.lon,
            plane.latitude ?: 0.0,
            plane.longitude ?: 0.0
        ) / 1000.0
    }
    val bearing = userLocation?.let { loc ->
        GeoUtils.bearing(
            loc.lat, loc.lon,
            plane.latitude ?: 0.0,
            plane.longitude ?: 0.0
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = plane.callsign,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (plane.isMilitary) {
                        androidx.compose.foundation.layout.Spacer(
                            modifier = Modifier.padding(start = 8.dp)
                        )
                        MiniChip(
                            label = "MIL",
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    }
                }
                Text(
                    text = buildString {
                        plane.typeCode?.let { append(it) }
                        if (!plane.typeCode.isNullOrBlank() &&
                            !plane.description.isNullOrBlank()) append(" · ")
                        plane.description?.let { append(it) }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = distanceKm?.let { "${"%.1f".format(it)} km" } ?: "--",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = bearing?.let {
                        "${"%.0f".format(it)}° ${GeoUtils.headingToCompass(it.toFloat())}"
                    } ?: "--",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Core data strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DataChip(
                label = "ALT",
                value = if (plane.altitude == 0) "GND"
                else "${"%,d".format(plane.altitude)} ft"
            )
            DataChip(label = "SPD", value = "${"%.0f".format(plane.groundSpeed)} kt")
            DataChip(label = "TRK", value = "${plane.track.toInt()}°")
            DataChip(
                label = "V/S",
                value = formatVerticalRate(plane.verticalRate),
                valueColor = verticalRateColor(plane.verticalRate)
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))

        ExpandedDetail(plane = plane)
    }
}

// --- Canvas draw functions ---

private fun DrawScope.drawRadarBackground(
    center: Offset,
    radius: Float,
    background: Color
) {
    drawCircle(color = background, radius = radius, center = center)
}

private fun DrawScope.drawRangeRings(
    center: Offset,
    radarRadius: Float,
    scale: Float,
    ringColor: Color,
    textMeasurer: TextMeasurer
) {
    // Rings at 10nm, 20nm, 30nm, 40nm, 50nm
    listOf(10f, 20f, 30f, 40f, 50f).forEach { rangeNm ->
        val r = rangeNm * scale
        drawCircle(
            color  = ringColor,
            radius = r,
            center = center,
            style  = Stroke(width = 1f)
        )
        // Range label at the top of each ring
        val labelText = "${rangeNm.toInt()}nm"
        val measured  = textMeasurer.measure(
            text  = labelText,
            style = TextStyle(fontSize = 8.sp, color = ringColor)
        )
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(
                center.x - measured.size.width / 2f,
                center.y - r - measured.size.height - 2f
            )
        )
    }
}

private fun DrawScope.drawCardinalLabels(
    center: Offset,
    radarRadius: Float,
    color: Color,
    textMeasurer: TextMeasurer
) {
    val offset = radarRadius + 16.dp.toPx()
    val cardinals = mapOf(
        "N" to 0f,
        "E" to 90f,
        "S" to 180f,
        "W" to 270f
    )
    cardinals.forEach { (label, angleDeg) ->
        val rad      = Math.toRadians(angleDeg.toDouble() - 90)
        val measured = textMeasurer.measure(
            text  = label,
            style = TextStyle(
                fontSize   = 11.sp,
                fontWeight = FontWeight.Bold,
                color      = color
            )
        )
        drawText(
            textLayoutResult = measured,
            topLeft = Offset(
                (center.x + offset * cos(rad) - measured.size.width / 2f).toFloat(),
                (center.y + offset * sin(rad) - measured.size.height / 2f).toFloat()
            )
        )
    }
}

private fun DrawScope.drawSweepLine(
    center: Offset,
    radius: Float,
    sweepAngle: Float,
    color: Color
) {
    // Trailing gradient fade — 90° arc behind the sweep line
    rotate(degrees = sweepAngle, pivot = center) {
        // Sweep line
        drawLine(
            color       = color.copy(alpha = 0.9f),
            start       = center,
            end         = Offset(center.x, center.y - radius),
            strokeWidth = 2f
        )
        // Trailing glow — drawn as a filled arc segment
        drawArc(
            brush      = Brush.sweepGradient(
                0.0f  to Color.Transparent,
                0.25f to color.copy(alpha = 0.15f),
                1.0f  to Color.Transparent,
                center = center
            ),
            startAngle = -90f - 60f,  // 60° trailing arc
            sweepAngle = 60f,
            useCenter  = true,
            size       = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
            topLeft    = Offset(center.x - radius, center.y - radius)
        )
    }
}

private fun DrawScope.drawAircraft(
    aircraft: List<Aircraft>,
    userLocation: Location?,
    center: Offset,
    scale: Float,
    textMeasurer: TextMeasurer,
    dotColor: Color,
    militaryColor: Color,
    callsignColor: Color,
    altColor: Color,
    staleColor: Color
) {
    val loc = userLocation ?: return

    aircraft.forEach { plane ->
        val planeLat = plane.latitude  ?: return@forEach
        val planeLon = plane.longitude ?: return@forEach

        val distanceKm = GeoUtils.distance(
            loc.lat, loc.lon, planeLat, planeLon
        ) / 1000.0
        val distanceNm = distanceKm / NM_TO_KM

        // Skip if outside radar range
        if (distanceNm > RADAR_RANGE_NM) return@forEach

        val bearingDeg = GeoUtils.bearing(loc.lat, loc.lon, planeLat, planeLon)
        val bearingRad = Math.toRadians(bearingDeg - 90.0)

        val x = (center.x + distanceNm * scale * cos(bearingRad)).toFloat()
        val y = (center.y + distanceNm * scale * sin(bearingRad)).toFloat()
        val blipCenter = Offset(x, y)

        val blipColor = when {
            plane.isPositionStale -> staleColor
            plane.isMilitary      -> militaryColor
            else                  -> dotColor
        }

        // Directional arrow pointing in the aircraft's track direction
        drawAircraftArrow(
            center    = blipCenter,
            trackDeg  = plane.track.toFloat(),
            color     = blipColor,
            size      = 10f
        )

        // Labels only within LABEL_RANGE_NM
        if (distanceNm <= LABEL_RANGE_NM) {
            val labelOffset = 14f

            // Callsign
            val callsignMeasured = textMeasurer.measure(
                text  = plane.callsign,
                style = TextStyle(
                    fontSize   = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color      = callsignColor
                )
            )
            drawText(
                textLayoutResult = callsignMeasured,
                topLeft = Offset(
                    x + labelOffset,
                    y - callsignMeasured.size.height / 2f - 4f
                )
            )

            // Altitude
            val altText = if (plane.altitude == 0) "GND"
            else "${plane.altitude / 100}FL"   // e.g. 35000 → FL350 displayed as 350
            val altMeasured = textMeasurer.measure(
                text  = altText,
                style = TextStyle(
                    fontSize = 8.sp,
                    color    = altColor
                )
            )
            drawText(
                textLayoutResult = altMeasured,
                topLeft = Offset(
                    x + labelOffset,
                    y + altMeasured.size.height / 2f - 2f
                )
            )
        }
    }
}

// Draws a small directional arrow rotated to the aircraft's track
private fun DrawScope.drawAircraftArrow(
    center: Offset,
    trackDeg: Float,
    color: Color,
    size: Float
) {
    withTransform(
        transformBlock = {
            rotate(degrees = trackDeg, pivot = center)
        }
    ) {
        val path = Path().apply {
            // Arrow pointing up (track = 0° = north)
            moveTo(center.x,          center.y - size)          // tip
            lineTo(center.x - size * 0.5f, center.y + size * 0.5f) // bottom-left
            lineTo(center.x,          center.y)                  // center notch
            lineTo(center.x + size * 0.5f, center.y + size * 0.5f) // bottom-right
            close()
        }
        drawPath(path = path, color = color)
    }
}

// Calculates where an aircraft would appear on screen given rotation
private fun aircraftScreenPosition(
    plane: Aircraft,
    userLocation: Location,
    center: Offset,
    scale: Float,
    headingDeg: Float
): Offset? {
    val planeLat = plane.latitude  ?: return null
    val planeLon = plane.longitude ?: return null

    val distanceKm = GeoUtils.distance(
        userLocation.lat, userLocation.lon, planeLat, planeLon
    ) / 1000.0
    val distanceNm = distanceKm / NM_TO_KM

    if (distanceNm > RADAR_RANGE_NM) return null

    val bearingDeg = GeoUtils.bearing(
        userLocation.lat, userLocation.lon, planeLat, planeLon
    )
    // Account for map rotation — the canvas is rotated by -headingDeg
    val adjustedBearingRad = Math.toRadians(bearingDeg - headingDeg - 90.0)

    return Offset(
        x = (center.x + distanceNm * scale * cos(adjustedBearingRad)).toFloat(),
        y = (center.y + distanceNm * scale * sin(adjustedBearingRad)).toFloat()
    )
}