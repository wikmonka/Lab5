package com.example.lab5

import kotlin.math.atan2
import kotlin.math.sqrt

internal class Floodlight(val x: Float, val y: Float) {
    private val centerDistanceSquared = x * x + y * y
    val position = floatArrayOf(x, y, 1.25f * sqrt(centerDistanceSquared), 1f)

    // Kierunek od reflektora przez środek piłki, w układzie murawy.
    fun shadowAngle(ballX: Float, ballY: Float): Float =
        Math.toDegrees(atan2(ballY - y, ballX - x).toDouble()).toFloat()

    // Widoczna długość w promieniach piłki. Dla środka boiska wynosi 0,47.
    fun shadowLength(ballX: Float, ballY: Float): Float {
        val dx = ballX - x
        val dy = ballY - y
        val relativeDistanceSquared = (dx * dx + dy * dy) / centerDistanceSquared
        return 0.47f / (0.25f + 0.75f * relativeDistanceSquared)
    }
}
