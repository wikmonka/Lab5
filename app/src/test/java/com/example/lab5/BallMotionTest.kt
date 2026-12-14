package com.example.lab5

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BallMotionTest {
    private val step = 1f / 120f

    @Test fun smallSensorNoiseDoesNotMoveTheBall() {
        val ball = BallMotion()
        repeat(120) {
            ball.tilt(0.01f, step)
            ball.tilt(-0.03f, step)
        }
        assertEquals(0f, ball.position, 0f)
    }

    @Test fun ballCoastsAfterInputStopsAndEventuallyRests() {
        val ball = BallMotion()
        repeat(15) { ball.tilt(0.28f, step) }
        val releasedAt = ball.position
        val speed = ball.velocity
        repeat(20) { ball.tilt(0f, step) }
        assertTrue(ball.position > releasedAt)
        assertTrue(ball.velocity > 0f && ball.velocity < speed)
        repeat(360) { ball.tilt(0f, step) }
        assertEquals(0f, ball.velocity, 0f)
    }

    @Test fun bothWallsReverseHalfTheIncomingSpeed() {
        for (direction in listOf(-1f, 1f)) {
            for (gain in listOf(1f, 1.75f)) {
                val ball = BallMotion(gain)
                for (i in 1..120) {
                    ball.tilt(direction * 0.52f, step)
                    if (ball.impactSpeed > 0f) break
                }
                assertTrue(ball.impactSpeed > 0f)
                assertEquals(-direction * ball.impactSpeed * 0.5f, ball.velocity, 0.00001f)
                assertTrue(ball.position * direction < 1f)
                val contact = ball.position
                ball.tilt(0f, step)
                assertTrue((ball.position - contact) * direction < 0f)
                assertEquals(0f, ball.impactSpeed, 0f)
            }
        }
    }

    @Test fun ballCanReachAWallAndBounceWithoutFurtherInput() {
        val ball = BallMotion()
        repeat(30) { ball.tilt(0.52f, step) }
        assertTrue(ball.position < 1f && ball.velocity > 0f)
        var hits = 0
        repeat(360) {
            ball.tilt(0f, step)
            if (ball.impactSpeed > 0f) hits++
        }
        assertEquals(1, hits)
        assertTrue(ball.position in 0f..0.95f)
    }

    @Test fun wallPressureSettlesAndReversingInputReleasesTheBall() {
        val ball = BallMotion()
        repeat(360) { ball.tilt(1f, step) }
        repeat(60) {
            ball.tilt(1f, step)
            assertEquals(0f, ball.impactSpeed, 0f)
            assertEquals(1f, ball.position, 0f)
        }
        ball.tilt(-0.28f, step)
        assertTrue(ball.position < 1f)
    }

    @Test fun trajectoryWithBouncesIsConsistentAcrossFrameRates() {
        fun simulate(hz: Int): BallMotion {
            val ball = BallMotion()
            repeat(hz) {
                ball.tilt(if (it < hz / 2) 0.52f else 0f, 1f / hz)
                assertTrue(ball.position in -1f..1f)
            }
            return ball
        }
        val reference = simulate(120)
        assertTrue(reference.velocity < 0f)
        for (hz in listOf(30, 60, 90)) {
            val ball = simulate(hz)
            assertEquals(reference.position, ball.position, 0.005f)
            assertEquals(reference.velocity, ball.velocity, 0.005f)
        }
    }

    @Test fun fastSwingsNeverMoveTheBallOutsideTheField() {
        val ball = BallMotion()
        repeat(120) {
            ball.tilt(if (it % 10 < 5) 1f else -1f, 0.1f)
            assertTrue(ball.position in -1f..1f)
        }
    }

    @Test fun shortAxisRespondsMoreStronglyToTilt() {
        val horizontal = BallMotion()
        val vertical = BallMotion(sensitivity = 1.75f)
        repeat(12) {
            horizontal.tilt(0.28f, step)
            vertical.tilt(0.28f, step)
        }
        assertEquals(horizontal.velocity * 1.75f, vertical.velocity, 0.0001f)
        assertEquals(horizontal.position * 1.75f, vertical.position, 0.0001f)
    }

    @Test fun sustainedTiltBouncesThenRestsWithoutChattering() {
        for (gain in listOf(1f, 1.75f)) {
            for (slope in listOf(-1f, -0.2f, 0.2f, 1f)) {
                val axis = BallMotion(gain)
                var hits = 0
                repeat(600) {
                    axis.tilt(slope, step)
                    if (axis.impactSpeed > 0f) hits++
                }
                assertTrue("hits=$hits, slope=$slope, gain=$gain", hits in 2..5)
                val wall = kotlin.math.sign(slope)
                repeat(240) {
                    axis.tilt(if (it % 2 == 0) slope else -wall * 0.05f, step)
                    assertEquals(wall, axis.position, 0f)
                    assertEquals(0f, axis.velocity, 0f)
                    assertEquals(0f, axis.impactSpeed, 0f)
                }
                axis.tilt(-slope, step)
                assertTrue(kotlin.math.abs(axis.position) < 1f)
            }
        }
    }

    @Test fun reboundKeepsMoreMomentumThenReturnsToNormalDrag() {
        val ball = BallMotion()
        for (i in 1..120) {
            ball.tilt(0.52f, step)
            if (ball.impactSpeed > 0f) break
        }
        val outgoing = -ball.velocity
        assertTrue(outgoing > 0f)
        assertEquals(ball.impactSpeed * 0.5f, outgoing, 0.00001f)
        repeat(24) { ball.tilt(0f, step) }
        assertTrue(-ball.velocity > outgoing * 0.75f)
        repeat(12) { ball.tilt(0f, step) }
        val speed = ball.velocity
        ball.tilt(0f, step)
        assertEquals(speed * kotlin.math.exp(-2.2f * step), ball.velocity, 0.00001f)
    }

    @Test fun onePulsePerCornerAndLongerPulseForHarderHits() {
        val impacts = ImpactDetector()
        val soft = impacts.durationMs(1f, 0f, 100_000_000L)
        assertTrue(soft in 40L..50L)
        assertEquals(0L, impacts.durationMs(0f, 3f, 120_000_000L))
        assertEquals(0L, impacts.durationMs(0f, 0f, 300_000_000L))
        assertEquals(78L, impacts.durationMs(2f, 8f, 500_000_000L))
    }
}
