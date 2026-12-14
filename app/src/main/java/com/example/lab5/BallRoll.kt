package com.example.lab5

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// Orientacja kuli jako kwaternion. Każdy obrót odbywa się w osiach planszy.
internal class BallRoll {
    private var w = 1f
    private var x = 0f
    private var y = 0f
    private var z = 0f
    val matrix = FloatArray(16).apply {
        this[0] = 1f
        this[5] = 1f
        this[10] = 1f
        this[15] = 1f
    }

    fun roll(dx: Float, dy: Float, radius: Float) {
        val distance = sqrt(dx * dx + dy * dy)
        if (distance == 0f || radius <= 0f) return
        // Toczenie bez poślizgu: kąt = droga / promień, oś = (-dy, dx, 0).
        val halfAngle = distance / (2f * radius)
        val scale = sin(halfAngle) / distance
        val ax = -dy * scale
        val ay = dx * scale
        val aw = cos(halfAngle)
        val nw = aw * w - ax * x - ay * y
        val nx = aw * x + ax * w + ay * z
        val ny = aw * y + ay * w - ax * z
        val nz = aw * z + ax * y - ay * x
        val norm = sqrt(nw * nw + nx * nx + ny * ny + nz * nz)
        w = nw / norm
        x = nx / norm
        y = ny / norm
        z = nz / norm

        // OpenGL przechowuje kolejne kolumny macierzy w pamięci obok siebie.
        matrix[0] = 1f - 2f * (y * y + z * z)
        matrix[1] = 2f * (x * y + w * z)
        matrix[2] = 2f * (x * z - w * y)
        matrix[4] = 2f * (x * y - w * z)
        matrix[5] = 1f - 2f * (x * x + z * z)
        matrix[6] = 2f * (y * z + w * x)
        matrix[8] = 2f * (x * z + w * y)
        matrix[9] = 2f * (y * z - w * x)
        matrix[10] = 1f - 2f * (x * x + y * y)
    }
}
