package com.example.lab5

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class MyRenderer(private val resources: Resources) : GLSurfaceView.Renderer {
    private val ball = SurfaceMesh.ball()
    private val rotations = Array(BallField.MAX_BALLS) { BallRoll() }
    private var previous = emptyList<BallPosition>()
    private val shadow = SurfaceMesh.shadow()
    private val contact = SurfaceMesh.contactShadow()
    private lateinit var lights: Array<Floodlight>
    private lateinit var pitch: SurfaceMesh
    private var board = Board(0, 0)
    private val textures = IntArray(2)
    private var grassAspect = 1f
    @Volatile var positions = listOf(BallPosition(0f, 0f))

    override fun onSurfaceCreated(gl: GL10, config: EGLConfig?) {
        gl.glGenTextures(textures.size, textures, 0)
        grassAspect = loadTexture(gl, textures[0], R.drawable.tekstura_murawa)
        loadTexture(gl, textures[1], R.drawable.tekstura_pilka)
        gl.glEnableClientState(GL10.GL_VERTEX_ARRAY)
        gl.glEnableClientState(GL10.GL_TEXTURE_COORD_ARRAY)
        gl.glEnableClientState(GL10.GL_COLOR_ARRAY)
        gl.glBlendFunc(GL10.GL_SRC_ALPHA, GL10.GL_ONE_MINUS_SRC_ALPHA)

        gl.glEnable(GL10.GL_NORMALIZE)
        gl.glLightModelfv(GL10.GL_LIGHT_MODEL_AMBIENT, floatArrayOf(0.34f, 0.34f, 0.34f, 1f), 0)
    }

    private fun loadTexture(gl: GL10, texture: Int, resource: Int): Float {
        val bitmap = BitmapFactory.decodeResource(resources, resource)
        try {
            gl.glBindTexture(GL10.GL_TEXTURE_2D, texture)
            gl.glTexParameterf(GL10.GL_TEXTURE_2D, GL10.GL_TEXTURE_MIN_FILTER, GL10.GL_LINEAR.toFloat())
            gl.glTexParameterf(GL10.GL_TEXTURE_2D, GL10.GL_TEXTURE_MAG_FILTER, GL10.GL_LINEAR.toFloat())
            gl.glTexParameterf(GL10.GL_TEXTURE_2D, GL10.GL_TEXTURE_WRAP_S, GL10.GL_CLAMP_TO_EDGE.toFloat())
            gl.glTexParameterf(GL10.GL_TEXTURE_2D, GL10.GL_TEXTURE_WRAP_T, GL10.GL_CLAMP_TO_EDGE.toFloat())
            GLUtils.texImage2D(GL10.GL_TEXTURE_2D, 0, bitmap, 0)
            return bitmap.width.toFloat() / bitmap.height
        } finally {
            bitmap.recycle()
        }
    }

    override fun onSurfaceChanged(gl: GL10, width: Int, height: Int) {
        val halfWidth = width / 2f
        val halfHeight = height / 2f
        board = Board(width, height)
        previous = positions
        pitch = SurfaceMesh.grass(board, grassAspect)
        gl.glViewport(0, 0, width, height)
        gl.glMatrixMode(GL10.GL_PROJECTION)
        gl.glLoadIdentity()
        gl.glOrthof(-halfWidth, halfWidth, -halfHeight, halfHeight, -board.radius * 2f, board.radius * 2f)
        gl.glMatrixMode(GL10.GL_MODELVIEW)
        gl.glLoadIdentity()
        lights = arrayOf(
            Floodlight(-halfWidth, halfHeight), Floodlight(halfWidth, halfHeight),
            Floodlight(-halfWidth, -halfHeight), Floodlight(halfWidth, -halfHeight)
        )
        val diffuse = floatArrayOf(0.2f, 0.2f, 0.2f, 1f)
        for (i in lights.indices) {
            val id = GL10.GL_LIGHT0 + i
            gl.glEnable(id)
            gl.glLightfv(id, GL10.GL_DIFFUSE, diffuse, 0)
            gl.glLightfv(id, GL10.GL_POSITION, lights[i].position, 0)
        }
    }

    private fun drawShadows(gl: GL10, x: Float, y: Float) {
        gl.glDisable(GL10.GL_TEXTURE_2D)
        gl.glEnable(GL10.GL_BLEND)
        contact.draw(gl)
        for (light in lights) {
            val length = light.shadowLength(x, y)
            gl.glPushMatrix()
            gl.glRotatef(light.shadowAngle(x, y), 0f, 0f, 1f)
            // Wewnętrzny koniec elipsy zostaje pod piłką, zewnętrzny się wydłuża.
            gl.glTranslatef(0.55f + length * 0.5f, 0f, 0f)
            gl.glScalef(0.45f + length * 0.5f, 0.43f, 1f)
            shadow.draw(gl)
            gl.glPopMatrix()
        }
        gl.glDisable(GL10.GL_BLEND)
        gl.glEnable(GL10.GL_TEXTURE_2D)
    }

    override fun onDrawFrame(gl: GL10) {
        gl.glLoadIdentity()
        gl.glEnable(GL10.GL_TEXTURE_2D)
        gl.glBindTexture(GL10.GL_TEXTURE_2D, textures[0])
        pitch.draw(gl)

        val frame = positions
        // Wszystkie cienie leżą na murawie, pod każdą z piłek.
        for (center in frame) {
            val x = center.x * board.limitX
            val y = center.y * board.limitY
            gl.glLoadIdentity()
            gl.glTranslatef(x, y, 0f)
            gl.glScalef(board.radius, board.radius, board.radius)
            drawShadows(gl, x, y)
        }

        gl.glBindTexture(GL10.GL_TEXTURE_2D, textures[1])
        gl.glEnable(GL10.GL_CULL_FACE)
        gl.glEnable(GL10.GL_COLOR_MATERIAL)
        gl.glEnable(GL10.GL_LIGHTING)
        gl.glEnableClientState(GL10.GL_NORMAL_ARRAY)
        for (i in frame.indices) {
            val center = frame[i]
            val last = previous.getOrNull(i)
            if (last == null) {
                rotations[i] = BallRoll()
            } else {
                rotations[i].roll(
                    (center.x - last.x) * board.limitX,
                    (center.y - last.y) * board.limitY,
                    board.radius
                )
            }
            gl.glLoadIdentity()
            gl.glTranslatef(center.x * board.limitX, center.y * board.limitY, 0f)
            gl.glScalef(board.radius, board.radius, board.radius)
            gl.glMultMatrixf(rotations[i].matrix, 0)
            ball.draw(gl, sphere = true)
        }
        previous = frame
        gl.glDisableClientState(GL10.GL_NORMAL_ARRAY)
        gl.glDisable(GL10.GL_LIGHTING)
        gl.glDisable(GL10.GL_COLOR_MATERIAL)
        gl.glDisable(GL10.GL_CULL_FACE)
    }
}
