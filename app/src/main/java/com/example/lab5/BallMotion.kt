package com.example.lab5

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ceil

data class BallPosition(val x: Float, val y: Float)

// Jedna oś ruchu. Jednostka drogi to odległość od środka do ściany.
class BallMotion {
    private companion object {
        const val RESTITUTION = 0.5f
        const val DRAG = 2.2f
        const val MAX_SPEED = 5.5f
        const val MAX_ACCELERATION = 20f
        const val MAX_STEP = 1f / 120f
    }

    var position = 0f
        private set
    var velocity = 0f
        private set
    var impactSpeed = 0f
        private set
    private var armed = true

    fun stop() {
        velocity = 0f
        impactSpeed = 0f
    }

    fun rotate(rate: Float, dt: Float) {
        // Żyroskop steruje przyspieszeniem. Po ustaniu obrotu działa tylko opór.
        advance(if (abs(rate) < 0.035f) 0f else rate * 6f, dt)
    }

    fun update(acceleration: Float, dt: Float) {
        advance(if (abs(acceleration) < 0.15f) 0f else acceleration * 3f, dt)
    }

    private fun advance(input: Float, dt: Float) {
        impactSpeed = 0f
        if (dt <= 0f || dt > 0.1f) return
        val acceleration = input.coerceIn(-MAX_ACCELERATION, MAX_ACCELERATION)
        val pushingWall = abs(position) == 1f && position * acceleration > 0f
        if (velocity == 0f && (acceleration == 0f || pushingWall)) return

        // Krótkie kroki utrzymują stabilny ruch również po pominięciu klatki.
        val steps = ceil(dt / MAX_STEP).toInt()
        val step = dt / steps
        val decay = exp(-DRAG * step)
        repeat(steps) {
            val previous = velocity
            velocity = (previous * decay + acceleration * (1f - decay) / DRAG)
                .coerceIn(-MAX_SPEED, MAX_SPEED)
            val delta = (previous + velocity) * 0.5f * step
            val next = position + delta
            if (abs(next) < 1f) {
                position = next
                if (abs(position) < 0.99f) armed = true
            } else {
                val wall = if (next > 0f) 1f else -1f
                if (!armed) {
                    // Docisk do ściany po wygaszeniu odbić, bez kolejnych punktów.
                    velocity = 0f
                    position = wall
                    return
                }
                bounce(wall, previous, delta, step)
            }
        }
        if (impactSpeed == 0f && acceleration == 0f && abs(velocity) < 0.01f) velocity = 0f
    }

    private fun bounce(wall: Float, previous: Float, delta: Float, step: Float) {
        val fraction = if (delta == 0f) 0f else ((wall - position) / delta).coerceIn(0f, 1f)
        impactSpeed = abs(previous + (velocity - previous) * fraction)
        armed = false
        // Pozostałą część kroku piłka pokonuje już w przeciwnym kierunku.
        velocity = -wall * impactSpeed * RESTITUTION
        position = wall + velocity * (1f - fraction) * step
    }
}

class ImpactDetector {
    private var lastImpact = 0L

    fun durationMs(speedX: Float, speedY: Float, timeNs: Long): Long {
        val speed = maxOf(speedX, speedY)
        if (speed <= 0f || (lastImpact != 0L && timeNs - lastImpact < 110_000_000L)) return 0
        lastImpact = timeNs
        return 40L + (38f * (speed / 5f).coerceAtMost(1f)).toLong()
    }
}
