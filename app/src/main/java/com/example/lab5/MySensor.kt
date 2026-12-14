package com.example.lab5

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import android.view.Choreographer
import android.view.Surface

class MySensor(
    activity: MainActivity,
    private val surface: MyGLSurfaceView,
    private val onMove: (BallPosition, Boolean) -> Unit
) : SensorEventListener, Choreographer.FrameCallback {
    private val frames = Choreographer.getInstance()
    private val vibrator = activity.getSystemService(VibratorManager::class.java).defaultVibrator
    private val vibrationAttributes = VibrationAttributes.Builder()
        .setUsage(VibrationAttributes.USAGE_MEDIA)
        .build()
    private val manager = activity.getSystemService(SensorManager::class.java)
    private val sensor = manager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        ?: manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val horizontal = BallMotion()
    // W poziomym układzie oś Y ma krótszy rozbieg.
    private val vertical = BallMotion(sensitivity = 1.75f)
    private val impacts = ImpactDetector()
    private var lastFrame = 0L
    private var lastSample = 0L
    private var inputX = 0f
    private var inputY = 0f
    private val rotationMatrix = FloatArray(9)

    fun start() {
        val input = sensor ?: return
        if (manager.registerListener(this, input, 8_000)) {
            frames.postFrameCallback(this)
        }
    }

    fun stop() {
        manager.unregisterListener(this)
        frames.removeFrameCallback(this)
        lastFrame = 0L
        lastSample = 0L
        horizontal.stop()
        vertical.stop()
    }

    override fun onSensorChanged(event: SensorEvent) {
        // Trzeci wiersz macierzy opisuje pion w układzie urządzenia.
        val upX: Float
        val upY: Float
        if (event.sensor.type == Sensor.TYPE_GAME_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            upX = rotationMatrix[6]
            upY = rotationMatrix[7]
        } else {
            upX = event.values[0] / SensorManager.GRAVITY_EARTH
            upY = event.values[1] / SensorManager.GRAVITY_EARTH
        }
        // OpenGL: dodatnia oś X wskazuje w prawo, a Y do góry.
        val rotation = surface.display?.rotation
        val downhillX = when (rotation) {
            Surface.ROTATION_90 -> upY
            Surface.ROTATION_180 -> upX
            Surface.ROTATION_270 -> -upY
            else -> -upX
        }
        val downhillY = when (rotation) {
            Surface.ROTATION_90 -> -upX
            Surface.ROTATION_180 -> upY
            Surface.ROTATION_270 -> upX
            else -> -upY
        }
        val dt = (event.timestamp - lastSample) * 1e-9f
        val smoothing = if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) 0.1f else 0.035f
        val alpha = if (lastSample == 0L || dt > 0.25f) 1f else dt / (smoothing + dt)
        inputX += alpha * (downhillX - inputX)
        inputY += alpha * (downhillY - inputY)
        lastSample = event.timestamp
    }

    override fun doFrame(frameTimeNanos: Long) {
        frames.postFrameCallback(this)
        val previousFrame = lastFrame
        lastFrame = frameTimeNanos
        if (previousFrame == 0L) return
        val dt = (frameTimeNanos - previousFrame) * 1e-9f
        // Brak nowej próbki oznacza brak sterowania, a nie utratę pędu.
        if (lastSample == 0L || SystemClock.elapsedRealtimeNanos() - lastSample > 250_000_000L) {
            inputX = 0f
            inputY = 0f
        }

        val oldX = horizontal.position
        val oldY = vertical.position
        horizontal.tilt(inputX, dt)
        vertical.tilt(inputY, dt)
        val hit = horizontal.impactSpeed > 0f || vertical.impactSpeed > 0f
        if (!hit && oldX == horizontal.position && oldY == vertical.position) return
        val position = BallPosition(horizontal.position, vertical.position)
        surface.moveBall(position)

        val duration = impacts.durationMs(horizontal.impactSpeed, vertical.impactSpeed, frameTimeNanos)
        if (duration > 0 && vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createOneShot(duration, 255), vibrationAttributes)
        }
        // Limit częstotliwości wibracji nie ogranicza punktów ani dźwięku.
        onMove(position, hit)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
