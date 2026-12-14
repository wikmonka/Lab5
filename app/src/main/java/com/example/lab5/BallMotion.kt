package com.example.lab5

import kotlin.math.abs
import kotlin.math.exp

data class BallPosition(val x: Float, val y: Float)

class BallMotion {
    // Pozycja od -1 (lewa lub dolna krawędź) do 1 (prawa lub górna krawędź).
    var position = 0f
        private set
    private var angularSpeed = 0f
    private var deviceSpeed = 0f
    private var quietSeconds = 0f

    var impactSpeed = 0f
        private set
    private var armed = true

    private fun move(delta: Float, dt: Float) {
        val old = position
        position = (old + delta).coerceIn(-1f, 1f)
        if (abs(position) < 0.98f) armed = true
        // Drganie samego telefonu nie powinno wywołać kolejnego uderzenia.
        impactSpeed = if (armed && abs(position) == 1f && position != old) {
            armed = false
            abs(delta) / dt
        } else 0f
    }

    fun stop() {
        angularSpeed = 0f
        impactSpeed = 0f
        deviceSpeed = 0f
        quietSeconds = 0f
    }

    fun rotate(rate: Float, dt: Float) {
        if (dt <= 0f || dt > 0.1f) {
            stop()
            return
        }
        val target = if (abs(rate) < 0.035f) 0f else rate
        // Filtr o stałej czasowej 24 ms. Całkujemy prędkość w obrębie klatki,
        // aby ten sam obrót dawał to samo przesunięcie przy 60 i 120 Hz.
        val tau = 0.024f
        val change = (target - angularSpeed) * (1f - exp(-dt / tau))
        val angle = target * dt - change * tau
        angularSpeed += change
        if (target == 0f && abs(angularSpeed) < 0.01f) angularSpeed = 0f
        move(angle / 0.5f, dt)
        if (position * angularSpeed > 0f && abs(position) == 1f) angularSpeed = 0f
    }

    fun update(acceleration: Float, dt: Float) {
        if (dt <= 0f || dt > 0.1f) {
            stop()
            return
        }
        val a = if (abs(acceleration) < 0.15f) 0f else acceleration
        quietSeconds = if (a == 0f) quietSeconds + dt else 0f
        if (quietSeconds >= 0.1f) {
            stop()
            return
        }

        // Przy ścianie nadal mierzymy ruch telefonu, aby samo hamowanie
        // nie przesunęło piłki w przeciwną stronę.
        val previousSpeed = deviceSpeed
        deviceSpeed += a * dt
        val distance = (previousSpeed + deviceSpeed) * 0.5f * dt
        // Przesunięcie telefonu o 10 cm odpowiada połowie toru.
        move(distance / 0.1f, dt)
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
