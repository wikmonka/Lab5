package com.example.lab5

import kotlin.math.PI
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class BallRollTest {
    private val quarter = (PI / 2).toFloat()

    @Test fun quarterTurnMovesFrontPanelAlongTravelDirection() {
        val right = BallRoll()
        right.roll(quarter * 240f, 0f, 240f)
        assertEquals(1f, right.matrix[8], 0.00001f)
        assertEquals(0f, right.matrix[10], 0.00001f)
        val down = BallRoll()
        down.roll(0f, -quarter * 240f, 240f)
        assertEquals(-1f, down.matrix[9], 0.00001f)
    }

    @Test fun samePathAtDifferentFrameRatesGivesSameOrientation() {
        val fast = BallRoll()
        val slow = BallRoll()
        fast.roll(180f, 240f, 100f)
        repeat(60) { slow.roll(3f, 4f, 100f) }
        assertArrayEquals(fast.matrix, slow.matrix, 0.00001f)
    }

    @Test fun reversingRollRestoresOrientationAndRestDoesNotSpin() {
        val ball = BallRoll()
        ball.roll(100f, 50f, 140f)
        ball.roll(0f, -120f, 140f)
        ball.roll(0f, 120f, 140f)
        ball.roll(-100f, -50f, 140f)
        ball.roll(0f, 0f, 140f)
        assertArrayEquals(BallRoll().matrix, ball.matrix, 0.00001f)
    }
}
