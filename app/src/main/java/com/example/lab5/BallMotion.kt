package com.example.lab5

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.sign
import kotlin.math.sqrt

data class BallPosition(val x: Float, val y: Float)

// Jedna oś ruchu. Jednostka drogi to odległość od środka do ściany.
class BallMotion(private val sensitivity: Float = 1f, initialPosition: Float = 0f) {
    private companion object {
        const val RESTITUTION = 0.5f
        const val DRAG = 2.2f
        const val REBOUND_DRAG = 0.6f
        const val REBOUND_SECONDS = 0.28f
        const val MAX_SPEED = 5.5f
        const val MAX_ACCELERATION = 20f
        const val DEAD_ZONE = 0.04f
        const val RELEASE_TILT = 0.065f
        const val MAX_STEP = 1f / 120f
    }

    var position = initialPosition
        private set
    var velocity = 0f
        private set
    var impactSpeed = 0f
        private set
    private val speedLimit = MAX_SPEED * sqrt(sensitivity)
    private var armed = true
    private var reboundTime = 0f

    // Korekta kontaktu z drugą piłką nie jest uderzeniem o ścianę.
    internal fun resolveContact(displacement: Float, velocityChange: Float) {
        position = (position + displacement).coerceIn(-1f, 1f)
        velocity = (velocity + velocityChange).coerceIn(-speedLimit, speedLimit)
        if (abs(position) < 0.99f) armed = true
    }

    internal fun reverseAxis() {
        position = -position
        velocity = -velocity
    }

    fun stop() {
        reboundTime = 0f
        velocity = 0f
        impactSpeed = 0f
    }

    // downhill to składowa grawitacji wzdłuż ekranu, wyrażona w jednostkach g.
    fun tilt(downhill: Float, dt: Float) {
        impactSpeed = 0f
        if (dt <= 0f || dt > 0.1f) return
        val restingAtWall = abs(position) == 1f && velocity == 0f
        if (restingAtWall && abs(downhill) < RELEASE_TILT) return
        val slope = (abs(downhill) - DEAD_ZONE).coerceAtLeast(0f)
        val acceleration = sign(downhill) * (slope * 25f).coerceAtMost(MAX_ACCELERATION) * sensitivity
        val pushingWall = abs(position) == 1f && position * acceleration > 0f
        if (velocity == 0f && (acceleration == 0f || pushingWall)) return

        // Krótkie kroki utrzymują stabilny ruch również po pominięciu klatki.
        val steps = ceil(dt / MAX_STEP).toInt()
        val step = dt / steps
        repeat(steps) {
            // Po odbiciu opór stopniowo wraca do normalnej wartości.
            val drag = DRAG - (DRAG - REBOUND_DRAG) * (reboundTime / REBOUND_SECONDS)
            val decay = exp(-drag * step)
            reboundTime = (reboundTime - step).coerceAtLeast(0f)
            val previous = velocity
            velocity = (previous * decay + acceleration * (1f - decay) / drag)
                .coerceIn(-speedLimit, speedLimit)
            val delta = (previous + velocity) * 0.5f * step
            val next = position + delta
            if (abs(next) < 1f) {
                position = next
                if (abs(position) < 0.99f) armed = true
            } else {
                val wall = if (next > 0f) 1f else -1f
                if (!armed) {
                    // Docisk do ściany po wygaszeniu odbić, bez kolejnych punktów.
                    reboundTime = 0f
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
        reboundTime = REBOUND_SECONDS * (impactSpeed / 0.5f).coerceAtMost(1f)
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
