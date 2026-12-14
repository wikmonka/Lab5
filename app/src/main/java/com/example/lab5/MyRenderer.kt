package com.example.lab5

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class MyRenderer(private val resources: Resources) : GLSurfaceView.Renderer {
    private val ball = SurfaceMesh.ball()
    private val shadow = SurfaceMesh.shadow()
    private lateinit var pitch: SurfaceMesh
    private var board = Board(0, 0)
    private val textures = IntArray(2)
    private var grassAspect = 1f
    @Volatile var position = BallPosition(0f, 0f)

    override fun onSurfaceCreated(gl: GL10, config: EGLConfig?) {
        gl.glGenTextures(textures.size, textures, 0)
        grassAspect = loadTexture(gl, textures[0], R.drawable.tekstura_murawa)
        loadTexture(gl, textures[1], R.drawable.tekstura_pilka)
        gl.glEnableClientState(GL10.GL_VERTEX_ARRAY)
        gl.glEnableClientState(GL10.GL_TEXTURE_COORD_ARRAY)
        gl.glEnableClientState(GL10.GL_COLOR_ARRAY)
        gl.glBlendFunc(GL10.GL_SRC_ALPHA, GL10.GL_ONE_MINUS_SRC_ALPHA)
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
        pitch = SurfaceMesh.grass(board, grassAspect)
        gl.glViewport(0, 0, width, height)
        gl.glMatrixMode(GL10.GL_PROJECTION)
        gl.glLoadIdentity()
        gl.glOrthof(-halfWidth, halfWidth, -halfHeight, halfHeight, -1f, 1f)
        gl.glMatrixMode(GL10.GL_MODELVIEW)
    }

    override fun onDrawFrame(gl: GL10) {
        gl.glLoadIdentity()
        gl.glEnable(GL10.GL_TEXTURE_2D)
        gl.glBindTexture(GL10.GL_TEXTURE_2D, textures[0])
        pitch.draw(gl)

        val center = position
        gl.glTranslatef(center.x * board.limitX, center.y * board.limitY, 0f)
        gl.glScalef(board.radius, board.radius, 1f)
        gl.glDisable(GL10.GL_TEXTURE_2D)
        gl.glEnable(GL10.GL_BLEND)
        shadow.draw(gl)
        gl.glDisable(GL10.GL_BLEND)
        gl.glEnable(GL10.GL_TEXTURE_2D)
        gl.glBindTexture(GL10.GL_TEXTURE_2D, textures[1])
        ball.draw(gl)
    }
}
