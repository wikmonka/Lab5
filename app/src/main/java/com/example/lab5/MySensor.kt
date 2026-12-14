package com.example.lab5

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.HapticFeedbackConstants
import android.view.Surface

class MySensor(activity: MainActivity, private val surface: MyGLSurfaceView) : SensorEventListener {
    private val manager = activity.getSystemService(SensorManager::class.java)
    private val sensor = manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        ?: manager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val horizontal = BallMotion()
    private val vertical = BallMotion()
    private val impacts = ImpactDetector()
    private var lastTime = 0L
    private var gravityX = 0f
    private var gravityY = 0f

    fun start() {
        sensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    fun stop() {
        manager.unregisterListener(this)
        lastTime = 0L
        horizontal.stop()
        vertical.stop()
    }

    override fun onSensorChanged(event: SensorEvent) {
        val rotation = surface.display?.rotation
        val a = event.values[0]
        val b = event.values[1]
        val x = when (rotation) {
            Surface.ROTATION_90 -> b
            Surface.ROTATION_180 -> -a
            Surface.ROTATION_270 -> -b
            else -> a
        }
        val y = when (rotation) {
            Surface.ROTATION_90 -> -a
            Surface.ROTATION_180 -> -b
            Surface.ROTATION_270 -> a
            else -> b
        }
        val dt = (event.timestamp - lastTime) * 1e-9f
        val reset = lastTime == 0L || dt > 0.1f || dt <= 0f
        lastTime = event.timestamp
        if (reset) {
            gravityX = x
            gravityY = y
            horizontal.stop()
            vertical.stop()
            return
        }

        val oldX = horizontal.position
        val oldY = vertical.position
        if (event.sensor.type == Sensor.TYPE_GYROSCOPE) {
            // Piłka przesuwa się w stronę opuszczanej krawędzi.
            horizontal.rotate(y, dt)
            vertical.rotate(-x, dt)
        } else {
            if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                val alpha = dt / (0.8f + dt)
                gravityX += alpha * (x - gravityX)
                gravityY += alpha * (y - gravityY)
            } else {
                gravityX = 0f
                gravityY = 0f
            }
            horizontal.update(x - gravityX, dt)
            vertical.update(y - gravityY, dt)
        }
        if (oldX != horizontal.position || oldY != vertical.position) {
            val next = BallPosition(horizontal.position, vertical.position)
            surface.moveBall(next)
            if (impacts.hit(oldX, oldY, next, event.timestamp)) {
                surface.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
