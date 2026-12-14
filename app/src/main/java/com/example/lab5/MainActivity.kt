package com.example.lab5

import android.os.Bundle
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {
    private lateinit var surface: MyGLSurfaceView

    private lateinit var sensor: MySensor
    private lateinit var sounds: GameSounds
    private val score = GameScore()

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
        sensor = MySensor(this, surface) { position, hit ->
            counter.avoidBall(position, surface.width, surface.height)
            if (hit) {
                val milestone = score.hit()
                counter.text = score.hits.toString()
                sounds.bounce(milestone)
            }
        }
        WindowCompat.getInsetsController(window, surface).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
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
