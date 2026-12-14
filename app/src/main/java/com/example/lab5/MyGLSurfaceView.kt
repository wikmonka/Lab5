package com.example.lab5

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import android.view.ViewConfiguration
import kotlin.math.hypot

class MyGLSurfaceView(context: Context) : GLSurfaceView(context) {
    private val renderer = MyRenderer(resources)
    private val slop = ViewConfiguration.get(context).scaledTouchSlop * 2f
    private var downX = 0f
    private var downY = 0f
    private var pressed = false
    private val clearBalls = Runnable {
        if (pressed) {
            pressed = false
            onHold()
        }
    }

    var onTap: (Float, Float) -> Unit = { _, _ -> }
    var onHold: () -> Unit = {}

    init {
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    fun showBalls(positions: List<BallPosition>) {
        renderer.positions = positions
        requestRender()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                pressed = true
                postDelayed(clearBalls, HOLD_MS)
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> cancelPress()
            MotionEvent.ACTION_MOVE -> {
                if (hypot(event.x - downX, event.y - downY) > slop) cancelPress()
            }
            MotionEvent.ACTION_UP -> {
                if (pressed) {
                    val duration = event.eventTime - event.downTime
                    cancelPress()
                    when {
                        duration >= HOLD_MS -> onHold()
                        duration < 500L -> performClick()
                    }
                }
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        onTap(downX, downY)
        return true
    }

    private fun cancelPress() {
        pressed = false
        removeCallbacks(clearBalls)
    }

    override fun onPause() {
        cancelPress()
        super.onPause()
    }

    private companion object {
        const val HOLD_MS = 5_000L
    }
}
