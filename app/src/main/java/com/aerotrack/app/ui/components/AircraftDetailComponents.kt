package com.aerotrack.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aerotrack.app.data.model.Aircraft
import com.aerotrack.app.data.model.DataSourceType

// --- Expanded aircraft detail ---

@Composable
fun ExpandedDetail(plane: Aircraft) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        DetailSection("Position") {
            DetailRow(
                "Latitude",
                plane.latitude?.let { "%.5f°".format(it) } ?: "--"
            )
            DetailRow(
                "Longitude",
                plane.longitude?.let { "%.5f°".format(it) } ?: "--"
            )
            DetailRow(
                "Position age",
                if (plane.isPositionStale) "Stale (>60s)" else "Fresh"
            )
        }

        HorizontalDivider()

        DetailSection("Identity") {
            DetailRow("Registration", plane.registration ?: "--")
            DetailRow("ICAO Type", plane.typeCode ?: "--")
            DetailRow("Description", plane.description ?: "--")
        }

        HorizontalDivider()

        DetailSection("Signal & Source") {
            DetailRow("Data Source", plane.dataSourceType.label())
            DetailRow(
                "Signal (RSSI)",
                plane.rssi?.let { "${"%.1f".format(it)} dBFS" } ?: "--"
            )
            DetailRow(
                "Last seen",
                "${"%.0f".format(plane.seenSeconds)}s ago"
            )
        }
    }
}

@Composable
fun DetailSection(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        content()
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun DataChip(
    label: String,
    value: String,
    valueColor: Color? = null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun MiniChip(
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(containerColor)
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = contentColor,
            letterSpacing = 0.5.sp
        )
    }
}

// --- Helpers ---

fun formatVerticalRate(fpm: Int): String {
    if (fpm == 0) return "─"
    val abs = Math.abs(fpm)
    return "${if (fpm > 0) "↑" else "↓"} ${"%,d".format(abs)}"
}

@Composable
fun verticalRateColor(fpm: Int): Color {
    return when {
        fpm > 200  -> Color(0xFF00C853)
        fpm < -200 -> Color(0xFFFF5252)
        else       -> MaterialTheme.colorScheme.onSurface
    }
}

fun DataSourceType.label(): String = when (this) {
    DataSourceType.ADSB_DIRECT -> "ADS-B (Direct)"
    DataSourceType.MLAT        -> "MLAT"
    DataSourceType.TISB        -> "TIS-B"
    DataSourceType.ADSC        -> "ADS-C (Satellite)"
    DataSourceType.MODE_S_ONLY -> "Mode S (No position)"
    DataSourceType.OTHER       -> "Other"
    DataSourceType.UNKNOWN     -> "Unknown"
}