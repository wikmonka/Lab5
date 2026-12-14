package com.example.lab5

import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Siatka prostokątna. Każdy wierzchołek zawiera pozycję XYZ, współrzędne UV i kolor RGBA.
internal class SurfaceMesh(columns: Int, rows: Int, patches: Int = 1) {
    private val stride = 9 * Float.SIZE_BYTES
    private val patchSize = (columns + 1) * (rows + 1)
    private val vertices = ByteBuffer.allocateDirect(patches * patchSize * stride)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val indices = ByteBuffer.allocateDirect(patches * columns * rows * 6 * Short.SIZE_BYTES)
        .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
            for (patch in 0 until patches) for (row in 0 until rows) {
                for (col in 0 until columns) {
                    val a = patch * patchSize + row * (columns + 1) + col
                    val b = a + columns + 1
                    put(a.toShort()).put(b.toShort()).put((a + 1).toShort())
                    put((a + 1).toShort()).put(b.toShort()).put((b + 1).toShort())
                }
            }
            rewind()
        }

    private fun vertex(x: Float, y: Float, u: Float, v: Float, light: Float, alpha: Float, z: Float = 0f) {
        vertices.put(x).put(y).put(z).put(u).put(v)
        vertices.put(light).put(light).put(light).put(alpha)
    }

    fun draw(gl: GL10, sphere: Boolean = false) {
        vertices.position(0)
        gl.glVertexPointer(3, GL10.GL_FLOAT, stride, vertices)
        // Na sferze jednostkowej normalna jest równa położeniu wierzchołka.
        if (sphere) gl.glNormalPointer(GL10.GL_FLOAT, stride, vertices)
        vertices.position(3)
        gl.glTexCoordPointer(2, GL10.GL_FLOAT, stride, vertices)
        vertices.position(5)
        gl.glColorPointer(4, GL10.GL_FLOAT, stride, vertices)
        gl.glDrawElements(GL10.GL_TRIANGLES, indices.capacity(), GL10.GL_UNSIGNED_SHORT, indices)
    }

    companion object {
        private const val SEGMENTS = 128
        private const val STEPS = 8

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

        fun ball(): SurfaceMesh {
            val panels = ballPanels()
            val mesh = SurfaceMesh(STEPS, STEPS, panels.sumOf { it.size })
            for (panel in panels) {
                val center = panel.reduce { a, b -> a + b }.unit()
                // Środki czarnego i białego pola w teksturze piłki.
                val u = if (panel.size == 5) 0.505f else 0.645f
                val angle = 2 * PI / panel.size
                for (i in panel.indices) {
                    val a = panel[i]
                    val b = panel[(i + 1) % panel.size]
                    val ua = cos(i * angle).toFloat()
                    val va = sin(i * angle).toFloat()
                    val ub = cos((i + 1) * angle).toFloat()
                    val vb = sin((i + 1) * angle).toFloat()
                    for (row in 0..STEPS) {
                        // Ostatni cienki pas przyciemnia szew między łatami.
                        val t = if (row == STEPS) 1f else row * 0.965f / (STEPS - 1)
                        val light = if (row == STEPS) 0.22f else 1f
                        for (col in 0..STEPS) {
                            val right = t * col / STEPS
                            val left = t - right
                            val p = (center * (1f - t) + a * left + b * right).unit()
                            val s = u + (ua * left + ub * right) * 0.058f
                            val v = 0.505f - (va * left + vb * right) * 0.058f
                            mesh.vertex(p.x, p.y, s, v, light, 1f, p.z)
                        }
                    }
                }
            }
            return mesh
        }

        fun shadow() = gradient(
            floatArrayOf(0f, 0.45f, 0.68f, 0.85f, 1f, 1.17f),
            floatArrayOf(0.66f, 0.60f, 0.49f, 0.30f, 0.1f, 0f)
        )

        fun contactShadow() = gradient(
            floatArrayOf(0f, 0.98f, 1.02f, 1.07f, 1.13f, 1.20f),
            floatArrayOf(0.60f, 0.50f, 0.33f, 0.17f, 0.05f, 0f)
        )

        private fun gradient(radii: FloatArray, opacity: FloatArray): SurfaceMesh {
            val mesh = SurfaceMesh(SEGMENTS, radii.lastIndex)
            for (ring in radii.indices) {
                for (i in 0..SEGMENTS) {
                    val angle = 2 * PI * i / SEGMENTS
                    val x = cos(angle).toFloat() * radii[ring]
                    val y = sin(angle).toFloat() * radii[ring]
                    mesh.vertex(x, y, 0f, 0f, 0f, opacity[ring])
                }
            }
            return mesh
        }
    }
}
