package com.example.lab5

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FloodlightTest {
    @Test fun centerHasFourEqualShadowsInDifferentDirections() {
        val lights = listOf(
            Floodlight(-1200f, 540f), Floodlight(1200f, 540f),
            Floodlight(-1200f, -540f), Floodlight(1200f, -540f)
        )
        assertEquals(4, lights.map { it.shadowAngle(0f, 0f) }.distinct().size)
        for (light in lights) assertEquals(0.47f, light.shadowLength(0f, 0f), 0.0001f)
    }

    @Test fun movingTowardsAnyCornerLengthensItsShadowAndShortensTheOpposite() {
        for (sx in listOf(-1f, 1f)) for (sy in listOf(-1f, 1f)) {
            val near = Floodlight(1200f * sx, 540f * sy)
            val far = Floodlight(-1200f * sx, -540f * sy)
            var previousNear = near.shadowLength(0f, 0f)
            var previousFar = far.shadowLength(0f, 0f)
            for (i in 1..10) {
                val x = 96f * sx * i
                val y = 30f * sy * i
                val longer = near.shadowLength(x, y)
                val shorter = far.shadowLength(x, y)
                assertTrue(longer > previousNear)
                assertTrue(shorter > 0f && shorter < previousFar)
                previousNear = longer
                previousFar = shorter
            }
            assertTrue(previousNear > 1.5f)
            assertTrue(previousFar < 0.2f)
        }
    }

    @Test fun upperLeftLightCastsShadowDownAndRight() {
        val light = Floodlight(-1200f, 540f)
        assertEquals(-45f, light.shadowAngle(-960f, 300f), 0.001f)
    }
}
