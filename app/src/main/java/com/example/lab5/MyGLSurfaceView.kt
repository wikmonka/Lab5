package com.example.lab5

import android.content.Context
import android.opengl.GLSurfaceView

class MyGLSurfaceView(context: Context) : GLSurfaceView(context) {
    private val renderer = MyRenderer(resources)

    init {
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    fun moveBall(position: BallPosition) {
        renderer.position = position
        requestRender()
    }
}
