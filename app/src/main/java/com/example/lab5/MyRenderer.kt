package com.example.lab5

import android.opengl.GLSurfaceView
import android.os.SystemClock
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class MyRenderer : GLSurfaceView.Renderer {
    private companion object {
        const val SEGMENTS = 128
        const val CROSSING_MS = 2000L
    }

    // Środek koła i zamknięty obwód o promieniu jednostkowym.
    private val circle = ByteBuffer.allocateDirect((SEGMENTS + 2) * 2 * Float.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer().apply {
            put(0f).put(0f)
            for (i in 0..SEGMENTS) {
                val angle = 2 * PI * i / SEGMENTS
                put(cos(angle).toFloat()).put(sin(angle).toFloat())
            }
            position(0)
        }

    private var radius = 0f
    private var limit = 0f
    private var lastFrame = -1L
    private var phase = CROSSING_MS / 2

    override fun onSurfaceCreated(gl: GL10, config: EGLConfig?) {
        gl.glClearColor(0f, 1f, 0f, 1f)
        gl.glColor4f(0f, 0f, 1f, 1f)
        gl.glEnableClientState(GL10.GL_VERTEX_ARRAY)
        gl.glVertexPointer(2, GL10.GL_FLOAT, 0, circle)
        lastFrame = -1L
    }

    override fun onSurfaceChanged(gl: GL10, width: Int, height: Int) {
        val halfWidth = width / 2f
        val halfHeight = height / 2f
        radius = maxOf(width, height) * 0.1f
        limit = halfWidth - radius

        gl.glViewport(0, 0, width, height)
        gl.glMatrixMode(GL10.GL_PROJECTION)
        gl.glLoadIdentity()
        gl.glOrthof(-halfWidth, halfWidth, -halfHeight, halfHeight, -1f, 1f)
        gl.glMatrixMode(GL10.GL_MODELVIEW)
    }

    override fun onDrawFrame(gl: GL10) {
        val now = SystemClock.uptimeMillis()
        if (lastFrame >= 0) {
            phase = (phase + (now - lastFrame)) % (2 * CROSSING_MS)
        }
        lastFrame = now

        // Pierwsza połowa cyklu prowadzi w prawo, druga w lewo.
        val progress = phase.toFloat() / CROSSING_MS
        val x = limit * (1f - 2f * abs(progress - 1f))

        gl.glClear(GL10.GL_COLOR_BUFFER_BIT)
        gl.glLoadIdentity()
        gl.glTranslatef(x, 0f, 0f)
        gl.glScalef(radius, radius, 1f)
        gl.glDrawArrays(GL10.GL_TRIANGLE_FAN, 0, SEGMENTS + 2)
    }
}
