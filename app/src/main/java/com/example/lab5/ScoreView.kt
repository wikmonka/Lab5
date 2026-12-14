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

    fun avoidBalls(balls: List<BallPosition>, widthPx: Int, heightPx: Int) {
        if (width <= 0 || height <= 0 || widthPx <= 0 || heightPx <= 0) return
        if (board.width != widthPx || board.height != heightPx) {
            board = Board(widthPx, heightPx)
            translationX = 0f
            translationY = 0f
        }

        val minX = params.leftMargin
        val minY = params.topMargin
        val maxX = widthPx - params.rightMargin - width
        val maxY = heightPx - params.bottomMargin - height
        val currentX = minX + translationX.roundToInt()
        val currentY = minY + translationY.roundToInt()

        fun place(x: Int, y: Int): Boolean {
            if (x !in minX..maxX || y !in minY..maxY) return false
            if (balls.any { board.nearCounter(it, x, y, x + width, y + height, margin.toFloat()) }) {
                return false
            }
            translationX = (x - minX).toFloat()
            translationY = (y - minY).toFloat()
            return true
        }

        if (place(currentX, currentY)) return
        val oppositeX = if (currentX < widthPx / 2) maxX else minX
        val oppositeY = if (currentY < heightPx / 2) maxY else minY
        if (place(oppositeX, oppositeY)) return
        if (place(minX, minY) || place(maxX, maxY) || place(maxX, minY) || place(minX, maxY)) return
        // Przy zajętych rogach szukamy wolnego miejsca wzdłuż krawędzi i na murawie.
        for (row in 0..4) for (col in 1..7) {
            val x = minX + (maxX - minX) * col / 8
            val offset = (maxY - minY) * row / 8
            if (place(x, minY + offset) || place(x, maxY - offset)) return
        }
    }
}
