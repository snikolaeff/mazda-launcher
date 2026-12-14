package org.devines.carlauncher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import kotlin.math.atan2

class VolumeKnobView(context: Context) : View(context) {

    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var lastAngle = 0f
    private var accumulatedAngle = 0f

    private val stepAngle = 12f
    private var showVolume = false

    private val handler = Handler(Looper.getMainLooper())

    // Фон индикатора громкости
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xCC000000.toInt()
    }

    // Текст индикатора
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 16f * resources.displayMetrics.density
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }

    private val hideIndicator = Runnable {
        showVolume = false
        invalidate()
    }

    init {
        isClickable = true
        isFocusable = true
        setWillNotDraw(false)
        contentDescription = "Управление громкостью"
    }

    private fun getAngle(x: Float, y: Float): Float {
        val cx = width / 2f
        val cy = height / 2f

        return Math.toDegrees(
            atan2(
                (y - cy).toDouble(),
                (x - cx).toDouble()
            )
        ).toFloat()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {

            MotionEvent.ACTION_DOWN -> {
                lastAngle = getAngle(event.x, event.y)
                accumulatedAngle = 0f
                parent?.requestDisallowInterceptTouchEvent(true)

                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val currentAngle = getAngle(event.x, event.y)

                var delta = currentAngle - lastAngle

                if (delta > 180f) delta -= 360f
                if (delta < -180f) delta += 360f

                accumulatedAngle += delta
                lastAngle = currentAngle

                val steps = (accumulatedAngle / stepAngle).toInt()

                if (steps != 0) {
                    val current = audioManager.getStreamVolume(
                        AudioManager.STREAM_MUSIC
                    )

                    val maximum = audioManager.getStreamMaxVolume(
                        AudioManager.STREAM_MUSIC
                    )

                    val newVolume = (current + steps).coerceIn(0, maximum)

                    audioManager.setStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        newVolume,
                        0
                    )

                    accumulatedAngle -= steps * stepAngle

                    showVolume = true
                    handler.removeCallbacks(hideIndicator)
                    handler.postDelayed(hideIndicator, 1100)

                    invalidate()
                }

                return true
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }

        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Сенсорная область полностью прозрачная.
        // Рисуем только индикатор громкости при вращении.

        if (!showVolume) return

        val centerX = width / 2f
        val density = resources.displayMetrics.density

        val volume = audioManager.getStreamVolume(
            AudioManager.STREAM_MUSIC
        )

        val text = "VOL $volume"
        val textWidth = textPaint.measureText(text)

        val padding = 12f * density
        val boxHeight = 30f * density
        val boxCenterY = height * 0.88f

        val rect = RectF(
            centerX - textWidth / 2f - padding,
            boxCenterY - boxHeight,
            centerX + textWidth / 2f + padding,
            boxCenterY
        )

        canvas.drawRoundRect(
            rect,
            12f,
            12f,
            backgroundPaint
        )

        canvas.drawText(
            text,
            centerX,
            boxCenterY - 9f * density,
            textPaint
        )
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(hideIndicator)
        super.onDetachedFromWindow()
    }
}
