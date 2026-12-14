package com.example.lab5

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface

class MySensor(activity: MainActivity, private val surface: MyGLSurfaceView) : SensorEventListener {
    private val manager = activity.getSystemService(SensorManager::class.java)
    private val sensor = manager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val motion = BallMotion()
    private var lastTime = 0L
    private var gravity = 0f

    fun start() {
        sensor?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    fun stop() {
        manager.unregisterListener(this)
        lastTime = 0L
        motion.stop()
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = when (surface.display?.rotation) {
            Surface.ROTATION_90 -> event.values[1]
            Surface.ROTATION_180 -> -event.values[0]
            Surface.ROTATION_270 -> -event.values[1]
            else -> event.values[0]
        }
        val dt = (event.timestamp - lastTime) * 1e-9f
        lastTime = event.timestamp
        if (dt > 0.1f) {
            gravity = x
            motion.stop()
            return
        }

        // Zwykły akcelerometr mierzy również grawitację.
        val acceleration = if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            gravity += dt / (0.8f + dt) * (x - gravity)
            x - gravity
        } else x

        val previous = motion.position
        motion.update(acceleration, dt)
        if (motion.position != previous) surface.moveBall(motion.position)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
