package com.example.lab5

import kotlin.math.max

class GameScore {
    var hits = 0
        private set

    fun hit(): Boolean {
        hits++
        return hits % 10 == 0
    }
}

class CelebrationQueue(private val play: () -> Unit) {
    private var remaining = 0
    val playing get() = remaining > 0

    // Podczas radości odbicie jest nieme, ale kolejna dziesiątka nadal daje nagrodę.
    fun consumeHit(milestone: Boolean): Boolean {
        if (!playing) return false
        if (milestone) enqueue()
        return true
    }

    fun enqueue() {
        remaining++
        if (remaining == 1) play()
    }

    fun completed() {
        if (!playing) return
        remaining--
        if (playing) play()
    }
}

class Board(val width: Int, val height: Int) {
    val radius = max(width, height) * 0.1f
    val limitX = (width / 2f - radius).coerceAtLeast(0f)
    val limitY = (height / 2f - radius).coerceAtLeast(0f)

    fun nearCounter(
        ball: BallPosition, left: Int, top: Int, right: Int, bottom: Int, gap: Float
    ): Boolean {
        val x = width / 2f + ball.x * limitX
        val y = height / 2f - ball.y * limitY
        val dx = x - x.coerceIn(left.toFloat(), right.toFloat())
        val dy = y - y.coerceIn(top.toFloat(), bottom.toFloat())
        return dx * dx + dy * dy <= (radius + gap) * (radius + gap)
    }
}
