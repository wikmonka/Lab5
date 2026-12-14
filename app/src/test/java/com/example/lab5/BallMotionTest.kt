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
        val stopped = x.position
        x.rotate(0f, 0.02f)
        assertEquals(stopped, x.position, 0f)
    }

    @Test fun oneImpactPerContactIncludingCorners() {
        val impacts = ImpactDetector()
        assertTrue(impacts.hit(0.9f, 0.9f, BallPosition(1f, 0.95f), 100_000_000L))
        assertFalse(impacts.hit(1f, 0.95f, BallPosition(1f, 1f), 120_000_000L))
        assertFalse(impacts.hit(1f, 1f, BallPosition(1f, 0.5f), 300_000_000L))
        assertTrue(impacts.hit(1f, -0.9f, BallPosition(1f, -1f), 500_000_000L))
        assertTrue(impacts.hit(-0.9f, -1f, BallPosition(-1f, -1f), 900_000_000L))
    }
}
