package com.aerotrack.app.ar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.aerotrack.app.ar.model.OffScreenDirection
import com.aerotrack.app.ar.model.ScreenAircraft
import kotlin.math.abs

/**
 * AR overlay composable that renders aircraft markers on top of the camera preview.
 */
@Composable
fun ArOverlay(
    screenAircraft: List<ScreenAircraft>,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier.fillMaxSize()) {
        // Draw off-screen indicators first (behind visible markers)
        screenAircraft
            .filter { !it.isInFrustum && it.offScreenDirection != OffScreenDirection.BEHIND }
            .forEach { aircraft ->
                drawOffScreenIndicator(aircraft, textMeasurer)
            }

        // Draw visible aircraft markers
        screenAircraft
            .filter { it.isInFrustum }
            .forEach { aircraft ->
                drawAircraftMarker(aircraft, textMeasurer)
            }
    }
}

private fun DrawScope.drawAircraftMarker(
    aircraft: ScreenAircraft,
    textMeasurer: TextMeasurer
) {
    val center = Offset(aircraft.screenX, aircraft.screenY)

    // Size based on distance (closer = larger)
    val baseSize = 24f
    val distanceFactor = (1.0 / (aircraft.distanceKm / 10.0 + 1.0)).toFloat()
    val markerSize = baseSize * (0.5f + distanceFactor * 0.5f)

    // Colors
    val markerColor = when {
        aircraft.aircraft.isMilitary -> Color(0xFFFF4444)
        aircraft.aircraft.isPositionStale -> Color(0xFF888888)
        else -> Color(0xFF00E676)
    }
    val labelColor = Color.White
    val labelBgColor = Color.Black.copy(alpha = 0.7f)

    // Draw aircraft icon (arrow shape rotated to track heading)
    rotate(degrees = aircraft.aircraft.track.toFloat(), pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y - markerSize)
            lineTo(center.x + markerSize * 0.6f, center.y + markerSize * 0.4f)
            lineTo(center.x, center.y + markerSize * 0.1f)
            lineTo(center.x - markerSize * 0.6f, center.y + markerSize * 0.4f)
            close()
        }

        drawPath(path = path, color = markerColor, style = Fill)
        drawPath(path = path, color = Color.White, style = Stroke(width = 1.5f))
    }

    // Target ring
    drawCircle(
        color = markerColor.copy(alpha = 0.3f),
        radius = markerSize * 1.5f,
        center = center,
        style = Stroke(width = 1f)
    )

    // Labels
    val callsign = aircraft.aircraft.callsign
    val altText = if (aircraft.aircraft.altitude == 0) "GND"
    else "FL%03d".format(aircraft.aircraft.altitude / 100)
    val distText = "${"%.1f".format(aircraft.distanceKm)}km"

    val labelText = "$callsign · $altText"

    val labelMeasured = textMeasurer.measure(
        text = labelText,
        style = TextStyle(
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = labelColor
        )
    )

    val subLabelMeasured = textMeasurer.measure(
        text = distText,
        style = TextStyle(
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            color = labelColor.copy(alpha = 0.8f)
        )
    )

    val labelOffset = markerSize + 8f
    val labelX = center.x + labelOffset
    val labelY = center.y - labelMeasured.size.height / 2f

    val padding = 4f
    val bgWidth = maxOf(labelMeasured.size.width, subLabelMeasured.size.width) + padding * 2
    val bgHeight = labelMeasured.size.height + subLabelMeasured.size.height + padding * 2

    drawRoundRect(
        color = labelBgColor,
        topLeft = Offset(labelX - padding, labelY - padding),
        size = Size(bgWidth, bgHeight),
        cornerRadius = CornerRadius(4f, 4f)
    )

    drawText(textLayoutResult = labelMeasured, topLeft = Offset(labelX, labelY))
    drawText(textLayoutResult = subLabelMeasured, topLeft = Offset(labelX, labelY + labelMeasured.size.height))
}

private fun DrawScope.drawOffScreenIndicator(
    aircraft: ScreenAircraft,
    textMeasurer: TextMeasurer
) {
    val direction = aircraft.offScreenDirection ?: return

    val edgePadding = 60f
    val arrowSize = 20f

    val (indicatorX, indicatorY, rotation) = when (direction) {
        OffScreenDirection.LEFT -> Triple(
            edgePadding,
            aircraft.screenY.coerceIn(edgePadding, size.height - edgePadding),
            -90f
        )
        OffScreenDirection.RIGHT -> Triple(
            size.width - edgePadding,
            aircraft.screenY.coerceIn(edgePadding, size.height - edgePadding),
            90f
        )
        OffScreenDirection.UP -> Triple(
            aircraft.screenX.coerceIn(edgePadding, size.width - edgePadding),
            edgePadding,
            0f
        )
        OffScreenDirection.DOWN -> Triple(
            aircraft.screenX.coerceIn(edgePadding, size.width - edgePadding),
            size.height - edgePadding,
            180f
        )
        OffScreenDirection.BEHIND -> return
    }

    val center = Offset(indicatorX, indicatorY)
    val color = when {
        aircraft.aircraft.isMilitary -> Color(0xFFFF4444)
        else -> Color(0xFF00E676).copy(alpha = 0.7f)
    }

    rotate(degrees = rotation, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y - arrowSize)
            lineTo(center.x + arrowSize * 0.6f, center.y + arrowSize * 0.3f)
            lineTo(center.x - arrowSize * 0.6f, center.y + arrowSize * 0.3f)
            close()
        }

        drawPath(path = path, color = color, style = Fill)
        drawPath(path = path, color = Color.White.copy(alpha = 0.5f), style = Stroke(width = 1f))
    }

    // Mini label
    val labelText = aircraft.aircraft.callsign.take(6)
    val labelMeasured = textMeasurer.measure(
        text = labelText,
        style = TextStyle(fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = Color.White)
    )

    val labelX = when (direction) {
        OffScreenDirection.LEFT -> center.x + arrowSize
        OffScreenDirection.RIGHT -> center.x - arrowSize - labelMeasured.size.width
        else -> center.x - labelMeasured.size.width / 2f
    }

    val labelY = when (direction) {
        OffScreenDirection.UP -> center.y + arrowSize
        OffScreenDirection.DOWN -> center.y - arrowSize - labelMeasured.size.height
        else -> center.y - labelMeasured.size.height / 2f
    }

    drawRoundRect(
        color = Color.Black.copy(alpha = 0.6f),
        topLeft = Offset(labelX - 3f, labelY - 2f),
        size = Size(labelMeasured.size.width + 6f, labelMeasured.size.height + 4f),
        cornerRadius = CornerRadius(3f, 3f)
    )

    drawText(textLayoutResult = labelMeasured, topLeft = Offset(labelX, labelY))
}

/**
 * Center crosshair overlay.
 */
@Composable
fun CenterCrosshair(
    modifier: Modifier = Modifier,
    color: Color = Color.White.copy(alpha = 0.5f)
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val centerX = size.width / 2
        val centerY = size.height / 2
        val crosshairSize = 30f
        val gap = 8f

        drawLine(color, Offset(centerX - crosshairSize, centerY), Offset(centerX - gap, centerY), 1.5f)
        drawLine(color, Offset(centerX + gap, centerY), Offset(centerX + crosshairSize, centerY), 1.5f)
        drawLine(color, Offset(centerX, centerY - crosshairSize), Offset(centerX, centerY - gap), 1.5f)
        drawLine(color, Offset(centerX, centerY + gap), Offset(centerX, centerY + crosshairSize), 1.5f)
        drawCircle(color = color, radius = 3f, center = Offset(centerX, centerY))
    }
}

/**
 * Horizon line indicator showing device pitch.
 */
@Composable
fun HorizonIndicator(
    pitch: Float,
    modifier: Modifier = Modifier,
    color: Color = Color.White.copy(alpha = 0.3f)
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val centerY = size.height / 2
        val pixelsPerDegree = size.height / 50f
        val horizonOffset = pitch * pixelsPerDegree
        val horizonY = centerY + horizonOffset

        if (horizonY > 0 && horizonY < size.height) {
            drawLine(color, Offset(0f, horizonY), Offset(size.width, horizonY), 1f)
        }
    }
}
