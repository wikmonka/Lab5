package com.example.lab5

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal data class Point3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(p: Point3) = Point3(x + p.x, y + p.y, z + p.z)
    operator fun times(k: Float) = Point3(x * k, y * k, z * k)
    fun dot(p: Point3) = x * p.x + y * p.y + z * p.z
    fun cross(p: Point3) = Point3(y * p.z - z * p.y, z * p.x - x * p.z, x * p.y - y * p.x)
    fun unit() = this * (1f / sqrt(dot(this)))
}

// Ścięcie wierzchołków dwudziestościanu daje 12 czarnych i 20 białych łat.
internal fun ballPanels(): List<List<Point3>> {
    val points = buildList {
        add(Point3(0f, 0f, 1f))
        add(Point3(0f, 0f, -1f))
        for (i in 0 until 10) {
            val angle = PI * i / 5
            val z = if (i % 2 == 0) 1f else -1f
            add(Point3(2f * cos(angle).toFloat(), 2f * sin(angle).toFloat(), z).unit())
        }
    }
    fun cut(a: Point3, b: Point3) = (a * 2f + b).unit()

    return buildList {
        for ((i, a) in points.withIndex()) {
            // Tylko pięć sąsiednich wierzchołków leży na tej samej półkuli.
            val adjacent = points.filter { it != a && a.dot(it) > 0f }
            val yAxis = a.cross(adjacent.first())
            val xAxis = yAxis.cross(a)
            val ring = adjacent.sortedBy { atan2(yAxis.dot(it), xAxis.dot(it)) }
            add(ring.map { cut(a, it) })
            for (j in ring.indices) {
                val b = ring[j]
                val c = ring[(j + 1) % ring.size]
                // Każdą trójkątną ścianę przetwarzamy tylko z pierwszego wierzchołka.
                if (i < points.indexOf(b) && i < points.indexOf(c)) {
                    add(listOf(cut(a, b), cut(b, a), cut(b, c), cut(c, b), cut(c, a), cut(a, c)))
                }
            }
        }
    }
}
