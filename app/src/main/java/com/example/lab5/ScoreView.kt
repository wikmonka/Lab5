package com.example.lab5

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.WindowInsets
import android.widget.FrameLayout
import androidx.appcompat.widget.AppCompatTextView
import kotlin.math.roundToInt

class ScoreView(context: Context) : AppCompatTextView(context) {
    private val dp = resources.displayMetrics.density
    private val margin = (16 * dp).roundToInt()
    private var board = Board(0, 0)
    private val topLeft = Gravity.TOP or Gravity.LEFT
    private val bottomRight = Gravity.BOTTOM or Gravity.RIGHT
    private val params = FrameLayout.LayoutParams(
        FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, topLeft
    )

    init {
        text = 0.toString()
        textSize = 26f
        typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        includeFontPadding = false
        minWidth = (72 * dp).roundToInt()
        setPadding(margin, margin / 2, margin, margin / 2)
        background = GradientDrawable().apply {
            setColor(0xF5101C42.toInt())
            cornerRadius = 24 * dp
        }
        params.setMargins(margin, margin, margin, margin)
        layoutParams = params
        setOnApplyWindowInsetsListener { _, insets ->
            val cutout = insets.getInsets(WindowInsets.Type.displayCutout())
            params.setMargins(
                margin + cutout.left, margin + cutout.top,
                margin + cutout.right, margin + cutout.bottom
            )
            requestLayout()
            insets
        }
    }

    fun avoidBall(ball: BallPosition, widthPx: Int, heightPx: Int) {
        if (!isLaidOut || isLayoutRequested) return
        if (board.width != widthPx || board.height != heightPx) board = Board(widthPx, heightPx)
        if (board.nearCounter(ball, left, top, right, bottom, 16 * dp)) {
            params.gravity = if (params.gravity == topLeft) bottomRight else topLeft
            layoutParams = params
        }
    }
}
