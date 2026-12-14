package com.example.lab5

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BallPanelsTest {
    @Test fun allPanelsFaceOutAndShareEdgesWithoutGaps() {
        val panels = ballPanels()
        assertEquals(12, panels.count { it.size == 5 })
        assertEquals(20, panels.count { it.size == 6 })
        val edges = mutableSetOf<Pair<Point3, Point3>>()
        for (panel in panels) {
            val center = panel.reduce { a, b -> a + b }.unit()
            for (i in panel.indices) {
                val a = panel[i]
                val b = panel[(i + 1) % panel.size]
                assertEquals(1f, a.dot(a), 0.00001f)
                assertTrue(a.cross(b).dot(center) > 0f)
                assertTrue(edges.add(a to b))
            }
        }
        assertEquals(180, edges.size)
        assertTrue(edges.all { (a, b) -> (b to a) in edges })
    }
}
