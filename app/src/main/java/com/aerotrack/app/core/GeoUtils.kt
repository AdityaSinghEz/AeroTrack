package com.aerotrack.app.core

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {
    private const val EARTH_RADIUS = 6371e3 // 6,371,000 m

    fun distance(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {

        /**
         * Haversine Formula
         *   a = sin²(∆Φ/2) + cos(Φ₁)•cos(Φ₂)•sin²(∆λ/2)
         *   c = 2•atan2(√a, √(1-a))
         *   d = R•c
         * */

        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val phiDel = Math.toRadians(lat2 - lat1)
        val lambdaDel = Math.toRadians(lon2 - lon1)

        val a =
            sin(phiDel / 2) * sin(phiDel / 2) + cos(phi1) * cos(phi2) * sin(
                lambdaDel / 2
            ) * sin(lambdaDel / 2)

        val c = 2 * atan2(sqrt(a), sqrt(1 - a))

        return EARTH_RADIUS * c
    }

    fun bearing(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val lambdaDel = Math.toRadians(lon2 - lon1)

        val y = sin(lambdaDel) * cos(phi2)

        val x =
            cos(phi1) * sin(phi2) -
                    sin(phi1) * cos(phi2) * cos(lambdaDel)

        val theta = atan2(y, x)

        return (Math.toDegrees(theta) + 360) % 360
    }

    fun headingToCompass(heading: Float): String {

        val dirs = listOf(
            "N","NE","E","SE","S","SW","W","NW"
        )

        val normalized = ((heading % 360) + 360) % 360
        val index = ((normalized + 22.5) / 45).toInt() % 8

        return dirs[index]
    }
}