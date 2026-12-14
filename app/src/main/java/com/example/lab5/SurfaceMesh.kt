package com.example.lab5

import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Siatka prostokątna. Każdy wierzchołek zawiera pozycję XY, współrzędne UV i kolor RGBA.
internal class SurfaceMesh(columns: Int, rows: Int) {
    private val stride = 8 * Float.SIZE_BYTES
    private val vertices = ByteBuffer.allocateDirect((columns + 1) * (rows + 1) * stride)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val indices = ByteBuffer.allocateDirect(columns * rows * 6 * Short.SIZE_BYTES)
        .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
            for (row in 0 until rows) {
                for (col in 0 until columns) {
                    val a = row * (columns + 1) + col
                    val b = a + columns + 1
                    put(a.toShort()).put(b.toShort()).put((a + 1).toShort())
                    put((a + 1).toShort()).put(b.toShort()).put((b + 1).toShort())
                }
            }
            rewind()
        }

    private fun vertex(x: Float, y: Float, u: Float, v: Float, light: Float, alpha: Float) {
        vertices.put(x).put(y).put(u).put(v)
        vertices.put(light).put(light).put(light).put(alpha)
    }

    fun draw(gl: GL10) {
        vertices.position(0)
        gl.glVertexPointer(2, GL10.GL_FLOAT, stride, vertices)
        vertices.position(2)
        gl.glTexCoordPointer(2, GL10.GL_FLOAT, stride, vertices)
        vertices.position(4)
        gl.glColorPointer(4, GL10.GL_FLOAT, stride, vertices)
        gl.glDrawElements(GL10.GL_TRIANGLES, indices.capacity(), GL10.GL_UNSIGNED_SHORT, indices)
    }

    companion object {
        private const val SEGMENTS = 128
        private const val RINGS = 24

        fun grass(board: Board, aspect: Float): SurfaceMesh {
            // Odbicia lustrzane sąsiednich kafelków ukrywają szwy.
            val tileWidth = board.radius * 3f
            val tileHeight = tileWidth / aspect
            val columns = kotlin.math.ceil(board.width / tileWidth).toInt()
            val rows = kotlin.math.ceil(board.height / tileHeight).toInt()
            return SurfaceMesh(columns, rows).apply {
                for (row in 0..rows) {
                    for (col in 0..columns) {
                        val x = col * tileWidth - board.width / 2f
                        val y = board.height / 2f - row * tileHeight
                        vertex(x, y, (col % 2).toFloat(), (row % 2).toFloat(), 1f, 1f)
                    }
                }
            }
        }

        fun ball() = SurfaceMesh(SEGMENTS, RINGS).apply {
            for (ring in 0..RINGS) {
                val t = ring.toFloat() / RINGS
                val radius = sin(t * PI / 2).toFloat()
                val z = cos(t * PI / 2).toFloat()
                for (i in 0..SEGMENTS) {
                    val angle = 2 * PI * i / SEGMENTS
                    val dx = cos(angle).toFloat()
                    val dy = sin(angle).toFloat()
                    val x = dx * radius
                    val y = dy * radius
                    // Rzut półkuli z oświetleniem z lewej góry.
                    val diffuse = (-0.36f * x + 0.46f * y + 0.81f * z).coerceIn(0f, 1f)
                    val light = 0.44f + 0.56f * diffuse
                    vertex(x, y, 0.56f + dx * t * 0.43f, 0.54f - dy * t * 0.43f, light, 1f)
                }
            }
        }

        fun shadow() = SurfaceMesh(SEGMENTS, 2).apply {
            for (radius in floatArrayOf(0f, 0.86f, 1.12f)) {
                for (i in 0..SEGMENTS) {
                    val angle = 2 * PI * i / SEGMENTS
                    val x = cos(angle).toFloat() * radius + 0.055f
                    val y = sin(angle).toFloat() * radius - 0.09f
                    vertex(x, y, 0f, 0f, 0f, if (radius > 1f) 0f else 0.52f)
                }
            }
        }
    }
}
