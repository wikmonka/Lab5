package com.example.lab5

import kotlin.math.abs

data class BallPosition(val x: Float, val y: Float)

class BallMotion {
    // Pozycja od -1 (lewa lub dolna krawędź) do 1 (prawa lub górna krawędź).
    var position = 0f
        private set
    private var deviceSpeed = 0f
    private var quietSeconds = 0f

    fun stop() {
        deviceSpeed = 0f
        quietSeconds = 0f
    }

    fun rotate(rate: Float, dt: Float) {
        if (abs(rate) < 0.035f || dt <= 0f || dt > 0.1f) return
        // Obrót o ok. 29 stopni przesuwa piłkę od środka do brzegu.
        position = (position + rate * dt / 0.5f).coerceIn(-1f, 1f)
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
        position = (position + distance / 0.1f).coerceIn(-1f, 1f)
    }
}
