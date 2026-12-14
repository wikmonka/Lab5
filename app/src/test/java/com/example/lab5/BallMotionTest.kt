package com.example.lab5

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BallMotionTest {
    @Test fun noiseDoesNotMoveBallAndRestStopsDrift() {
        val ball = BallMotion()
        repeat(50) { ball.update(0.1f, 0.02f) }
        assertEquals(0f, ball.position, 0f)
        ball.update(2f, 0.02f)
        repeat(10) { ball.update(0f, 0.02f) }
        val stopped = ball.position
        repeat(50) { ball.update(0f, 0.02f) }
        assertEquals(stopped, ball.position, 0f)
    }

    @Test fun displacementScalesWithAcceleration() {
        val ball = BallMotion()
        repeat(5) { ball.update(2f, 0.02f) }
        assertEquals(0.1f, ball.position, 0.0001f)
    }

    @Test fun bothEdgesHoldUntilDirectionReverses() {
        for (direction in listOf(-1f, 1f)) {
            val ball = BallMotion()
            repeat(15) { ball.update(direction * 3f, 0.02f) }
            assertEquals(direction, ball.position, 0f)
            repeat(15) { ball.update(-direction * 3f, 0.02f) }
            assertEquals(direction, ball.position, 0f)
            ball.update(-direction * 3f, 0.02f)
            assertTrue(ball.position * direction < 1f)
        }
    }

    @Test fun gyroStopsAtEdgeAndAllowsSlidingAndReversal() {
        val x = BallMotion()
        val y = BallMotion()
        repeat(30) {
            x.rotate(1f, 0.02f)
            y.rotate(0.01f, 0.02f)
        }
        assertEquals(1f, x.position, 0f)
        assertEquals(0f, y.position, 0f)
        x.rotate(1f, 0.02f)
        y.rotate(-1f, 0.02f)
        assertEquals(1f, x.position, 0f)
        assertTrue(y.position < 0f)
        x.rotate(-1f, 0.02f)
        assertTrue(x.position < 1f)
        repeat(15) { x.rotate(0f, 0.02f) }
        val stopped = x.position
        x.rotate(0f, 0.02f)
        assertEquals(stopped, x.position, 0f)
    }

    @Test fun gyroSmoothsSuddenInputIndependentlyOfRefreshRate() {
        val ball = BallMotion()
        ball.rotate(1f, 0.01f)
        assertTrue(ball.position in 0.001f..0.01f)
        fun travel(hz: Int): Float {
            val axis = BallMotion()
            repeat(hz / 4) { axis.rotate(1f, 1f / hz) }
            return axis.position
        }
        assertEquals(travel(60), travel(120), 0.0001f)
        assertEquals(0.452f, travel(60), 0.001f)
    }

    @Test fun wallContactRequiresLeavingBeforeAnotherImpact() {
        val ball = BallMotion()
        repeat(6) { ball.rotate(5f, 0.02f) }
        ball.rotate(5f, 0.02f)
        assertTrue(ball.impactSpeed > 0f)
        ball.rotate(5f, 0.02f)
        assertEquals(0f, ball.impactSpeed, 0f)
        ball.rotate(-2f, 0.02f)
        ball.rotate(5f, 0.02f)
        assertTrue(ball.impactSpeed > 0f)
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
