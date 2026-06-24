package com.aerotrack.app.ar.engine

data class Vector3(
    val x: Double,
    val y: Double,
    val z: Double
) {
    operator fun plus(other: Vector3) = Vector3(x + other.x, y + other.y, z + other.z)
    operator fun minus(other: Vector3) = Vector3(x - other.x, y - other.y, z - other.z)
    operator fun times(scalar: Double) = Vector3(x * scalar, y * scalar, z * scalar)

    fun dot(other: Vector3): Double = x * other.x + y * other.y + z * other.z

    fun length(): Double = kotlin.math.sqrt(x * x + y * y + z * z)

    fun normalized(): Vector3 {
        val len = length()
        return if (len > 0) Vector3(x / len, y / len, z / len) else this
    }
}
