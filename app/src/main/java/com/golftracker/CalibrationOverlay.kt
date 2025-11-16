package com.golftracker

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.sqrt

/**
 * Custom view for drawing measurement line on camera preview
 */
class CalibrationOverlay @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var startPoint: PointF? = null
    private var endPoint: PointF? = null
    private var isDrawing = false
    private var isLongPressing = false
    private var longPressPoint: PointF? = null
    private var longPressProgress = 0f
    private val longPressHandler = Handler(Looper.getMainLooper())
    private var longPressStartTime = 0L

    companion object {
        private const val LONG_PRESS_DURATION = 1000L // 1 second
        private const val LONG_PRESS_UPDATE_INTERVAL = 16L // ~60fps
    }

    var onMeasurementChanged: ((Float) -> Unit)? = null
    var onDrawingStateChanged: ((Boolean) -> Unit)? = null

    private val linePaint = Paint().apply {
        color = Color.rgb(5, 150, 105) // Golf green
        strokeWidth = 8f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val pointPaint = Paint().apply {
        color = Color.WHITE
        strokeWidth = 4f
        style = Paint.Style.FILL
    }

    private val circlePaint = Paint().apply {
        color = Color.rgb(5, 150, 105)
        strokeWidth = 4f
        style = Paint.Style.STROKE
    }

    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 40f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val textBackgroundPaint = Paint().apply {
        color = Color.argb(200, 5, 150, 105)
        style = Paint.Style.FILL
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                // Start long press detection
                longPressPoint = PointF(event.x, event.y)
                longPressStartTime = System.currentTimeMillis()
                longPressProgress = 0f
                isLongPressing = true

                // Start updating the progress indicator
                updateLongPressProgress()

                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (isDrawing) {
                    // Already drawing - update the line
                    endPoint = PointF(event.x, event.y)
                    val distance = calculateDistance()
                    onMeasurementChanged?.invoke(distance)
                    invalidate()
                    return true
                } else if (isLongPressing) {
                    // Check if finger moved too much during long press
                    val moveDistance = calculateMoveDistance(longPressPoint, PointF(event.x, event.y))
                    if (moveDistance > 50f) {
                        // Cancel long press if finger moved too much
                        resetLongPress()
                    }
                    return true
                }
            }
            MotionEvent.ACTION_UP -> {
                if (isDrawing) {
                    // Finish drawing
                    isDrawing = false
                    onDrawingStateChanged?.invoke(false)
                    val distance = calculateDistance()
                    onMeasurementChanged?.invoke(distance)
                    invalidate()
                    return true
                } else if (isLongPressing) {
                    // Long press was not completed
                    resetLongPress()
                    return true
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                resetLongPress()
                if (isDrawing) {
                    isDrawing = false
                    onDrawingStateChanged?.invoke(false)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun updateLongPressProgress() {
        if (!isLongPressing) return

        val elapsed = System.currentTimeMillis() - longPressStartTime
        longPressProgress = (elapsed.toFloat() / LONG_PRESS_DURATION).coerceIn(0f, 1f)

        if (longPressProgress >= 1f) {
            // Long press completed - start drawing
            startDrawing()
        } else {
            // Continue updating
            invalidate()
            longPressHandler.postDelayed({ updateLongPressProgress() }, LONG_PRESS_UPDATE_INTERVAL)
        }
    }

    private fun startDrawing() {
        isLongPressing = false
        isDrawing = true
        startPoint = longPressPoint
        endPoint = longPressPoint
        longPressPoint = null
        onDrawingStateChanged?.invoke(true)
        invalidate()
    }

    private fun resetLongPress() {
        isLongPressing = false
        longPressPoint = null
        longPressProgress = 0f
        longPressHandler.removeCallbacksAndMessages(null)
        invalidate()
    }

    private fun calculateMoveDistance(p1: PointF?, p2: PointF): Float {
        if (p1 == null) return 0f
        val dx = p2.x - p1.x
        val dy = p2.y - p1.y
        return sqrt(dx * dx + dy * dy)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Draw long press progress indicator
        if (isLongPressing) {
            val point = longPressPoint
            if (point != null) {
                val radius = 60f
                val progressRadius = radius * 0.8f

                // Draw outer circle (background)
                val outerPaint = Paint().apply {
                    color = Color.argb(150, 255, 255, 255)
                    style = Paint.Style.STROKE
                    strokeWidth = 8f
                }
                canvas.drawCircle(point.x, point.y, radius, outerPaint)

                // Draw progress arc
                val progressPaint = Paint().apply {
                    color = Color.rgb(5, 150, 105) // Golf green
                    style = Paint.Style.STROKE
                    strokeWidth = 12f
                    strokeCap = Paint.Cap.ROUND
                }
                val sweepAngle = 360f * longPressProgress
                canvas.drawArc(
                    point.x - progressRadius,
                    point.y - progressRadius,
                    point.x + progressRadius,
                    point.y + progressRadius,
                    -90f, // Start at top
                    sweepAngle,
                    false,
                    progressPaint
                )

                // Draw center text
                val textPaint = Paint().apply {
                    color = Color.WHITE
                    textSize = 32f
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                }
                val progressPercent = (longPressProgress * 100).toInt()
                canvas.drawText("$progressPercent%", point.x, point.y + 12, textPaint)
            }
            return // Don't draw anything else while long pressing
        }

        val start = startPoint
        val end = endPoint

        if (start != null && end != null) {
            // Draw measurement line
            canvas.drawLine(start.x, start.y, end.x, end.y, linePaint)

            // Draw start and end circles
            canvas.drawCircle(start.x, start.y, 20f, pointPaint)
            canvas.drawCircle(start.x, start.y, 20f, circlePaint)

            canvas.drawCircle(end.x, end.y, 20f, pointPaint)
            canvas.drawCircle(end.x, end.y, 20f, circlePaint)

            // Draw distance text
            val distance = calculateDistance()
            if (distance > 0) {
                val midX = (start.x + end.x) / 2
                val midY = (start.y + end.y) / 2

                val text = "${distance.toInt()} px"
                val textWidth = textPaint.measureText(text)
                val textHeight = 50f

                // Draw background for text
                canvas.drawRoundRect(
                    midX - textWidth / 2 - 20,
                    midY - textHeight / 2,
                    midX + textWidth / 2 + 20,
                    midY + textHeight / 2,
                    15f,
                    15f,
                    textBackgroundPaint
                )

                // Draw text
                canvas.drawText(text, midX, midY + 15, textPaint)
            }
        } else {
            // Show hint when no measurement has been drawn
            val hintPaint = Paint().apply {
                color = Color.WHITE
                textSize = 48f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                alpha = 200
            }
            val hintBackgroundPaint = Paint().apply {
                color = Color.argb(180, 0, 0, 0)
                style = Paint.Style.FILL
            }

            val hint = "Hold & Drag to Measure"
            val hintWidth = hintPaint.measureText(hint)
            val centerX = width / 2f
            val centerY = height / 2f

            // Draw background
            canvas.drawRoundRect(
                centerX - hintWidth / 2 - 30,
                centerY - 60,
                centerX + hintWidth / 2 + 30,
                centerY + 50,
                20f, 20f,
                hintBackgroundPaint
            )

            // Draw hint text
            canvas.drawText(hint, centerX, centerY - 10, hintPaint)

            // Draw smaller instruction below
            val subHintPaint = Paint().apply {
                color = Color.WHITE
                textSize = 28f
                textAlign = Paint.Align.CENTER
                alpha = 180
            }
            canvas.drawText("Press and hold for 1 second", centerX, centerY + 30, subHintPaint)
        }
    }

    private fun calculateDistance(): Float {
        val start = startPoint ?: return 0f
        val end = endPoint ?: return 0f

        val dx = end.x - start.x
        val dy = end.y - start.y

        return sqrt(dx * dx + dy * dy)
    }

    fun reset() {
        startPoint = null
        endPoint = null
        isDrawing = false
        resetLongPress()
        onDrawingStateChanged?.invoke(false)
        invalidate()
    }

    fun getMeasuredPixels(): Float {
        return calculateDistance()
    }
}
