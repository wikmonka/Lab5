package com.example.lab5

import android.os.Bundle
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {
    private lateinit var surface: MyGLSurfaceView

    private lateinit var sensor: MySensor
    private lateinit var sounds: GameSounds
    private val score = GameScore()
    private val field = BallField()
    private var notice: Toast? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        surface = MyGLSurfaceView(this).apply { keepScreenOn = true }
        val counter = ScoreView(this)
        setContentView(FrameLayout(this).apply {
            addView(surface)
            addView(counter)
        })
        sounds = GameSounds(this)
        fun showField() {
            surface.showBalls(field.positions)
            counter.avoidBalls(field.positions, surface.width, surface.height)
        }
        surface.addOnLayoutChangeListener { _, l, t, r, b, _, _, _, _ ->
            field.resize(r - l, b - t, surface.display.rotation)
            showField()
        }
        counter.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            counter.avoidBalls(field.positions, surface.width, surface.height)
        }
        surface.onTap = { x, y ->
            when (field.addAt(x, y)) {
                BallField.Placement.ADDED -> showField()
                BallField.Placement.FULL -> message(getString(R.string.ball_limit, BallField.MAX_BALLS))
                BallField.Placement.NO_SPACE -> message(getString(R.string.no_space))
                BallField.Placement.ON_BALL -> Unit
            }
        }
        surface.onHold = {
            field.clearExtras()
            notice?.cancel()
            showField()
        }
        sensor = MySensor(this, surface, field) {
            repeat(field.wallHits) {
                sounds.bounce(score.hit())
            }
            if (field.wallHits > 0) counter.text = score.hits.toString()
            showField()
        }
        WindowCompat.getInsetsController(window, surface).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun message(text: String) {
        notice?.cancel()
        notice = Toast.makeText(this, text, Toast.LENGTH_SHORT).also { it.show() }
    }

    override fun onResume() {
        super.onResume()
        surface.onResume()
        sounds.resume()
        sensor.start()
    }

    override fun onPause() {
        sensor.stop()
        sounds.pause()
        surface.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        sounds.release()
        super.onDestroy()
    }
}
