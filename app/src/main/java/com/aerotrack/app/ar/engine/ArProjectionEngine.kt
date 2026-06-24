package com.aerotrack.app.ar.engine

import com.aerotrack.app.ar.model.CameraFov
import com.aerotrack.app.ar.model.DeviceOrientation
import com.aerotrack.app.ar.model.OffScreenDirection
import com.aerotrack.app.ar.model.ScreenAircraft
import com.aerotrack.app.data.model.Aircraft
import com.aerotrack.app.data.model.Location
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sqrt
import kotlin.math.tan

object ArProjectionEngine {
    private const val R0 = 6_371_000.0
    private const val K1 = 0.3048
    fun projectToScreen(aircraft: List<Aircraft>, userLocation: Location, orientation: DeviceOrientation, fov: CameraFov, screenWidth: Float, screenHeight: Float): List<ScreenAircraft> {
        val z9 = 0.0
        return aircraft.mapNotNull { p -> g1(p, userLocation.lat, userLocation.lon, z9, orientation, fov, screenWidth, screenHeight) }.sortedByDescending { it.renderPriority }
    }
    private fun g1(a: Aircraft, b: Double, c: Double, d: Double, e: DeviceOrientation, f: CameraFov, g: Float, h: Float): ScreenAircraft? {
        val i = a.latitude ?: return null; val j = a.longitude ?: return null; val k = a.altitude * K1
        val l = h1(i, j, k, b, c, d)
        val m = sqrt(l.x * l.x + l.y * l.y + l.z * l.z); val n = m / 1000.0; val o = sqrt(l.x * l.x + l.y * l.y)
        val p2 = atan2(l.x, l.y); val q = (Math.toDegrees(p2) + 360) % 360
        val r = atan2(l.z, o); val s = Math.toDegrees(r)
        val t = h2(l, e.rotationMatrix)
        val u = h3(t, f, g, h)
        return ScreenAircraft(aircraft = a, screenX = u.screenX, screenY = u.screenY, distanceKm = n, bearingDeg = q, elevationDeg = s, isInFrustum = u.isInFrustum, offScreenDirection = u.offScreenDirection)
    }
    private fun h1(a1: Double, a2: Double, a3: Double, a4: Double, a5: Double, a6: Double): V3 {
        val r1 = Math.toRadians(a4); val m1 = R0 * Math.PI / 180.0; val m2 = m1 * cos(r1)
        return V3((a2 - a5) * m2, (a1 - a4) * m1, a3 - a6)
    }
    private fun h2(v: V3, r: FloatArray): V3 {
        val x = v.x * r[0] + v.y * r[3] + v.z * r[6]; val y = v.x * r[1] + v.y * r[4] + v.z * r[7]; val z = v.x * r[2] + v.y * r[5] + v.z * r[8]
        return V3(x, z, y)
    }
    private fun h3(c: V3, f: CameraFov, w: Float, h: Float): PR {
        if (c.z <= 0) {
            val d = when { c.z < -abs(c.x) && c.z < -abs(c.y) -> OffScreenDirection.BEHIND; c.x < 0 -> OffScreenDirection.LEFT; else -> OffScreenDirection.RIGHT }
            return PR(w / 2, h / 2, false, d)
        }
        val nx = c.x / c.z; val ny = c.y / c.z
        val th = tan(Math.toRadians(f.horizontalDegrees / 2.0)); val tv = tan(Math.toRadians(f.verticalDegrees / 2.0))
        val ex = nx / th; val ey = ny / tv
        val ok = abs(ex) <= 1.0 && abs(ey) <= 1.0
        val od = if (!ok) { when { ex < -1.0 -> OffScreenDirection.LEFT; ex > 1.0 -> OffScreenDirection.RIGHT; ey < -1.0 -> OffScreenDirection.DOWN; ey > 1.0 -> OffScreenDirection.UP; else -> null } } else null
        val sx = ((ex + 1.0) / 2.0 * w).toFloat(); val sy = ((1.0 - ey) / 2.0 * h).toFloat()
        return PR(sx, sy, ok, od)
    }
    private data class PR(val screenX: Float, val screenY: Float, val isInFrustum: Boolean, val offScreenDirection: OffScreenDirection?)
    private data class V3(val x: Double, val y: Double, val z: Double)
}