package com.example.lab5

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {
    private lateinit var surface: MyGLSurfaceView

    private lateinit var sensor: MySensor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        surface = MyGLSurfaceView(this)
        setContentView(surface)
        sensor = MySensor(this, surface)
        WindowCompat.getInsetsController(window, surface).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onResume() {
        super.onResume()
        surface.onResume()
        sensor.start()
    }

    override fun onPause() {
        sensor.stop()
        surface.onPause()
        super.onPause()
    }
}
