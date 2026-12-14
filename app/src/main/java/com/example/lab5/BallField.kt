package com.example.lab5

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sqrt

internal class BallField {
    companion object {
        const val MAX_BALLS = 8
        private const val RESTITUTION = 0.78f
    }

    enum class Placement { ADDED, ON_BALL, NO_SPACE, FULL }

    private class Body(position: BallPosition, portrait: Boolean = false) {
        var x = BallMotion(if (portrait) 1.75f else 1f, position.x)
        var y = BallMotion(if (portrait) 1f else 1.75f, position.y)
        var wallSpeed = 0f

        fun turnLeft() {
            val oldX = x
            x = y
            x.reverseAxis()
            y = oldX
        }
    }

    private var board = Board(0, 0)
    private var lastRotation = 0
    private val balls = mutableListOf(Body(BallPosition(0f, 0f)))
    var positions = listOf(BallPosition(0f, 0f))
        private set
    var wallHits = 0
        private set
    var strongestHit = 0f
        private set

    fun resize(width: Int, height: Int, rotation: Int = 0) {
        if (width <= 0 || height <= 0) return
        if (board.width == width && board.height == height && lastRotation == rotation) return
        // Obrót osi przenosi razem pozycję, prędkość i czułość krótszego boku.
        val turns = when {
            board.width == 0 -> if (height > width) 1 else 0
            else -> (rotation - lastRotation + 4) % 4
        }
        repeat(turns) { for (ball in balls) ball.turnLeft() }
        lastRotation = rotation
        board = Board(width, height)
        if (board.limitX > 0f && board.limitY > 0f) {
            resolveCollisions()
            publish()
        }
    }

    fun stop() {
        for (ball in balls) {
            ball.x.stop()
            ball.y.stop()
        }
    }

    fun clearExtras() {
        balls.subList(1, balls.size).clear()
        publish()
    }

    private fun publish() {
        // Renderer OpenGL dostaje spójną migawkę, bez dostępu do stanu fizyki.
        val unchanged = positions.size == balls.size && balls.indices.all {
            positions[it].x == balls[it].x.position && positions[it].y == balls[it].y.position
        }
        if (unchanged) return
        positions = balls.map { BallPosition(it.x.position, it.y.position) }
    }

    fun addAt(screenX: Float, screenY: Float): Placement {
        val r = board.radius
        val lx = board.limitX
        val ly = board.limitY
        if (lx <= 0f || ly <= 0f) return Placement.NO_SPACE
        val x = screenX - board.width * 0.5f
        val y = board.height * 0.5f - screenY
        if (!clearance(x, y, r)) return Placement.ON_BALL
        if (balls.size >= MAX_BALLS) return Placement.FULL

        val targetX = x.coerceIn(-lx, lx)
        val targetY = y.coerceIn(-ly, ly)
        var bestX = targetX
        var bestY = targetY
        if (!clearance(targetX, targetY, 2f * r)) {
            // Szukamy tylko w sąsiedztwie dotknięcia, maksymalnie o średnicę dalej.
            var best = 4f * r * r
            var found = false
            for (i in -16..16) for (j in -16..16) {
                val cx = (targetX + i * r / 8f).coerceIn(-lx, lx)
                val cy = (targetY + j * r / 8f).coerceIn(-ly, ly)
                val d2 = (cx - x) * (cx - x) + (cy - y) * (cy - y)
                if (d2 < best && clearance(cx, cy, 2f * r)) {
                    best = d2
                    bestX = cx
                    bestY = cy
                    found = true
                }
            }
            if (!found) return Placement.NO_SPACE
        }
        balls.add(Body(BallPosition(bestX / lx, bestY / ly), board.height > board.width))
        publish()
        return Placement.ADDED
    }

    private fun clearance(x: Float, y: Float, distance: Float): Boolean {
        for (ball in balls) {
            val dx = x - ball.x.position * board.limitX
            val dy = y - ball.y.position * board.limitY
            if (dx * dx + dy * dy < distance * distance) return false
        }
        return true
    }

    fun advance(tiltX: Float, tiltY: Float, dt: Float) {
        wallHits = 0
        strongestHit = 0f
        if (dt <= 0f || dt > 0.1f || board.limitX <= 0f || board.limitY <= 0f) return
        val steps = ceil(dt * 120f).toInt()
        val step = dt / steps
        for (ball in balls) ball.wallSpeed = 0f
        repeat(steps) {
            for (ball in balls) {
                ball.x.tilt(tiltX, step)
                ball.y.tilt(tiltY, step)
                ball.wallSpeed = maxOf(ball.wallSpeed, ball.x.impactSpeed, ball.y.impactSpeed)
            }
            resolveCollisions()
        }
        // Narożnik liczy się raz, różne piłki w tej samej klatce osobno.
        for (ball in balls) {
            if (ball.wallSpeed > 0f) wallHits++
            strongestHit = maxOf(strongestHit, ball.wallSpeed)
        }
        publish()
    }

    private fun resolveCollisions() {
        if (balls.size < 2) return
        // Kilka przejść rozdziela także grupę piłek dociśniętych do narożnika.
        repeat(12) {
            var changed = false
            for (i in 0 until balls.lastIndex) for (j in i + 1..balls.lastIndex) {
                if (collide(balls[i], balls[j])) changed = true
            }
            if (!changed) return
        }
    }

    private fun collide(a: Body, b: Body): Boolean {
        // Obliczenia w pikselach zachowują kołowe zderzenia na prostokątnym boisku.
        val lx = board.limitX
        val ly = board.limitY
        val dx = (b.x.position - a.x.position) * lx
        val dy = (b.y.position - a.y.position) * ly
        val diameter = 2f * board.radius
        val d2 = dx * dx + dy * dy
        if (d2 >= diameter * diameter) return false
        val distance = sqrt(d2)
        val nx = if (distance == 0f) 1f else dx / distance
        val ny = if (distance == 0f) 0f else dy / distance
        val relative = (b.x.velocity - a.x.velocity) * lx * nx +
            (b.y.velocity - a.y.velocity) * ly * ny
        val overlap = diameter - distance
        if (overlap < 0.01f && relative >= -0.01f) return false

        // Ściana może blokować tylko jedną składową przesunięcia.
        val ax = if (a.x.position * nx < 0f && abs(a.x.position) == 1f) 0f else nx
        val ay = if (a.y.position * ny < 0f && abs(a.y.position) == 1f) 0f else ny
        val bx = if (b.x.position * nx > 0f && abs(b.x.position) == 1f) 0f else nx
        val by = if (b.y.position * ny > 0f && abs(b.y.position) == 1f) 0f else ny
        val weight = ((ax + bx) * nx + (ay + by) * ny).coerceAtLeast(0.25f)
        val separation = overlap / weight
        val elasticity = if (relative < -board.radius * 0.35f) RESTITUTION else 0f
        val impulse = if (relative < 0f) -(1f + elasticity) * relative / weight else 0f
        a.x.resolveContact(-ax * separation / lx, -ax * impulse / lx)
        a.y.resolveContact(-ay * separation / ly, -ay * impulse / ly)
        b.x.resolveContact(bx * separation / lx, bx * impulse / lx)
        b.y.resolveContact(by * separation / ly, by * impulse / ly)
        return true
    }
}
