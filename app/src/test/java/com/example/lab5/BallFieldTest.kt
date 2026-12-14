package com.example.lab5

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BallFieldTest {
    private val field = BallField().apply { resize(2400, 1080, 1) }
    private val step = 1f / 120f

    private fun assertSeparated() {
        val positions = field.positions
        for (i in positions.indices) {
            val a = positions[i]
            assertTrue(a.x in -1f..1f && a.y in -1f..1f)
            for (j in 0 until i) {
                val b = positions[j]
                val dx = (a.x - b.x) * 960f
                val dy = (a.y - b.y) * 300f
                val distance = kotlin.math.hypot(dx, dy)
                assertTrue("distance=$distance, positions=$positions", distance >= 479f)
            }
        }
    }

    private fun fill() {
        val spots = listOf(
            240f to 240f, 720f to 240f, 1680f to 240f, 2160f to 240f,
            240f to 840f, 720f to 840f, 2160f to 840f
        )
        for ((x, y) in spots) {
            assertEquals(BallField.Placement.ADDED, field.addAt(x, y))
        }
    }

    @Test fun portraitAndLandscapeKeepTheSameEightBalls() {
        fill()
        val before = field.positions
        field.resize(1080, 2400, 0)
        assertEquals(8, field.positions.size)
        for (i in before.indices) {
            assertEquals(before[i].y, field.positions[i].x, 0.0001f)
            assertEquals(-before[i].x, field.positions[i].y, 0.0001f)
        }
        field.resize(2400, 1080, 1)
        assertSeparated()
        for (i in before.indices) {
            assertEquals(before[i].x, field.positions[i].x, 0.0001f)
            assertEquals(before[i].y, field.positions[i].y, 0.0001f)
        }
        assertEquals(0, field.wallHits)
    }

    @Test fun shortAxisInPortraitRespondsLikeTheShortAxisInLandscape() {
        val portrait = BallField().apply { resize(1080, 2400, 0) }
        field.resize(1080, 2400, 0)
        repeat(12) {
            portrait.advance(0.3f, 0.3f, step)
            field.advance(0.3f, 0.3f, step)
        }
        assertEquals(portrait.positions, field.positions)
        val center = field.positions.first()
        assertTrue(center.x > center.y)
    }

    @Test fun rotatingDuringMotionPreservesMomentum() {
        repeat(12) { field.advance(0.5f, 0f, step) }
        val x = field.positions.first().x
        field.resize(1080, 2400, 0)
        field.advance(0f, 0f, step)
        assertTrue(field.positions.first().y < -x)
    }

    @Test fun tapMustBeOnGrassAndNewBallsFitInsideField() {
        assertEquals(BallField.Placement.ON_BALL, field.addAt(1200f, 540f))
        assertEquals(BallField.Placement.ADDED, field.addAt(1500f, 540f))
        assertEquals(BallField.Placement.ADDED, field.addAt(5f, 6f))
        assertSeparated()
    }

    @Test fun limitAndResetPreserveOriginalBall() {
        fill()
        assertEquals(BallField.Placement.FULL, field.addAt(1680f, 840f))
        assertEquals(BallField.MAX_BALLS, field.positions.size)
        repeat(30) { field.advance(-0.2f, 0.3f, step) }
        val original = field.positions.first()
        field.clearExtras()
        assertEquals(listOf(original), field.positions)
        field.clearExtras()
        assertEquals(listOf(original), field.positions)
        assertEquals(BallField.Placement.ADDED, field.addAt(2200f, 540f))
    }

    @Test fun movingBallTransfersMomentumWithoutAWallEvent() {
        repeat(24) { field.advance(0.52f, 0f, step) }
        val x = field.positions.first().x * 960f + 1200f
        assertEquals(BallField.Placement.ADDED, field.addAt(x + 490f, 540f))
        repeat(3) {
            field.advance(0f, 0f, step)
            assertEquals(0, field.wallHits)
            assertEquals(0f, field.strongestHit, 0f)
            assertSeparated()
        }
        val previous = field.positions
        field.advance(0f, 0f, step)
        val firstTravel = field.positions[0].x - previous[0].x
        val secondTravel = field.positions[1].x - previous[1].x
        assertTrue(secondTravel > firstTravel && secondTravel > 0f)
    }

    @Test fun twoBallsCanScoreInTheSameFrame() {
        field.addAt(520f, 540f)
        var frames = 120
        while (field.wallHits == 0 && frames-- > 0) field.advance(0f, 0.52f, step)
        assertEquals(2, field.wallHits)
        assertTrue(field.strongestHit > 0f)
    }

    @Test fun rapidDirectionChangesKeepAllEightBallsSeparated() {
        fill()
        repeat(30) { n ->
            val x = if (n % 3 == 0) -1f else 0.75f
            val y = if (n % 2 == 0) -0.75f else 1f
            repeat(20) {
                field.advance(x, y, 1f / 30f)
                assertSeparated()
            }
        }
    }

    @Test fun packedCornerSettlesWithoutExtraPoints() {
        fill()
        repeat(720) {
            field.advance(0.7f, -0.5f, step)
            assertSeparated()
        }
        repeat(120) {
            field.advance(0.7f, -0.5f, step)
            assertEquals(0, field.wallHits)
            assertSeparated()
        }
    }
}
