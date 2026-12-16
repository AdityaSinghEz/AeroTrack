package com.aerotrack.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class GeoUtilsTest {
    @Test
    fun distanceToSamePointIsZero() {
        assertEquals(0.0, GeoUtils.distance(21.1458, 79.0882, 21.1458, 79.0882), 0.001)
    }

    @Test
    fun oneDegreeOfLatitudeIsAbout111Km() {
        assertEquals(111_195.0, GeoUtils.distance(0.0, 0.0, 1.0, 0.0), 10.0)
    }

    @Test
    fun bearingToCardinalPoints() {
        assertEquals(0.0, GeoUtils.bearing(0.0, 0.0, 1.0, 0.0), 0.01)
        assertEquals(90.0, GeoUtils.bearing(0.0, 0.0, 0.0, 1.0), 0.01)
        assertEquals(180.0, GeoUtils.bearing(0.0, 0.0, -1.0, 0.0), 0.01)
        assertEquals(270.0, GeoUtils.bearing(0.0, 0.0, 0.0, -1.0), 0.01)
    }

    @Test
    fun headingMapsToCompassPoint() {
        assertEquals("N", GeoUtils.headingToCompass(0f))
        assertEquals("NE", GeoUtils.headingToCompass(45f))
        assertEquals("E", GeoUtils.headingToCompass(90f))
        assertEquals("S", GeoUtils.headingToCompass(180f))
        assertEquals("W", GeoUtils.headingToCompass(270f))
        assertEquals("N", GeoUtils.headingToCompass(359f))
    }

    @Test
    fun headingOutsideZeroTo360IsNormalized() {
        assertEquals("W", GeoUtils.headingToCompass(-90f))
        assertEquals("NW", GeoUtils.headingToCompass(-45f))
        assertEquals("E", GeoUtils.headingToCompass(450f))
    }
}
