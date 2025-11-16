package com.golftracker

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

/**
 * Custom view to visualize the swing path with key positions
 */
class SwingPathView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var swingPath: List<SwingAnalyzer.TrackPoint> = emptyList()
    private var viewWidth = 0f
    private var viewHeight = 0f

    // Key swing positions
    private var addressIndex: Int = -1
    private var topOfBackswingIndex: Int = -1
    private var impactIndex: Int = -1
    private var followThroughIndex: Int = -1

    // Paints
    private val backswingPaint = Paint().apply {
        color = Color.rgb(252, 211, 77) // Yellow
        strokeWidth = 6f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val downswingPaint = Paint().apply {
        color = Color.rgb(239, 68, 68) // Red
        strokeWidth = 8f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val followThroughPaint = Paint().apply {
        color = Color.rgb(5, 150, 105) // Green
        strokeWidth = 6f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val pointPaint = Paint().apply {
        style = Paint.Style.FILL
    }

    private val pointStrokePaint = Paint().apply {
        color = Color.WHITE
        strokeWidth = 3f
        style = Paint.Style.STROKE
    }

    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 32f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val textBackgroundPaint = Paint().apply {
        style = Paint.Style.FILL
    }

    fun setSwingData(trackPoints: List<SwingAnalyzer.TrackPoint>) {
        this.swingPath = trackPoints

        if (trackPoints.isNotEmpty()) {
            detectKeyPositions()
        }

        invalidate()
    }

    private fun detectKeyPositions() {
        if (swingPath.isEmpty()) return

        // Address: First point
        addressIndex = 0

        // Top of backswing: Point with minimum X (furthest back for right-handed golfer)
        topOfBackswingIndex = swingPath.indices.minByOrNull { swingPath[it].x } ?: 0

        // Impact: Point with maximum speed
        impactIndex = swingPath.indices.maxByOrNull { swingPath[it].speed } ?: swingPath.lastIndex

        // Follow-through: Last point
        followThroughIndex = swingPath.lastIndex
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        viewWidth = w.toFloat()
        viewHeight = h.toFloat()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (swingPath.isEmpty()) return

        // Calculate bounds for scaling
        val bounds = calculateBounds()
        val scale = calculateScale(bounds)
        val offsetX = (viewWidth - (bounds.width() * scale)) / 2
        val offsetY = (viewHeight - (bounds.height() * scale)) / 2

        // Draw swing path in segments
        drawPathSegments(canvas, scale, offsetX, offsetY, bounds)

        // Draw key position markers
        drawKeyPositions(canvas, scale, offsetX, offsetY, bounds)
    }

    private fun calculateBounds(): RectF {
        if (swingPath.isEmpty()) return RectF()

        var minX = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE
        var minY = Float.MAX_VALUE
        var maxY = Float.MIN_VALUE

        swingPath.forEach { point ->
            minX = min(minX, point.x)
            maxX = kotlin.math.max(maxX, point.x)
            minY = min(minY, point.y)
            maxY = kotlin.math.max(maxY, point.y)
        }

        return RectF(minX, minY, maxX, maxY)
    }

    private fun calculateScale(bounds: RectF): Float {
        val padding = 80f
        val scaleX = (viewWidth - padding * 2) / bounds.width()
        val scaleY = (viewHeight - padding * 2) / bounds.height()
        return min(scaleX, scaleY)
    }

    private fun drawPathSegments(
        canvas: Canvas,
        scale: Float,
        offsetX: Float,
        offsetY: Float,
        bounds: RectF
    ) {
        val path = Path()

        // Backswing (address to top)
        if (topOfBackswingIndex > 0) {
            path.reset()
            for (i in 0..topOfBackswingIndex) {
                val point = transformPoint(swingPath[i], scale, offsetX, offsetY, bounds)
                if (i == 0) path.moveTo(point.x, point.y)
                else path.lineTo(point.x, point.y)
            }
            canvas.drawPath(path, backswingPaint)
        }

        // Downswing (top to impact)
        if (impactIndex > topOfBackswingIndex) {
            path.reset()
            for (i in topOfBackswingIndex..impactIndex) {
                val point = transformPoint(swingPath[i], scale, offsetX, offsetY, bounds)
                if (i == topOfBackswingIndex) path.moveTo(point.x, point.y)
                else path.lineTo(point.x, point.y)
            }
            canvas.drawPath(path, downswingPaint)
        }

        // Follow-through (impact to end)
        if (followThroughIndex > impactIndex) {
            path.reset()
            for (i in impactIndex..followThroughIndex) {
                val point = transformPoint(swingPath[i], scale, offsetX, offsetY, bounds)
                if (i == impactIndex) path.moveTo(point.x, point.y)
                else path.lineTo(point.x, point.y)
            }
            canvas.drawPath(path, followThroughPaint)
        }
    }

    private fun drawKeyPositions(
        canvas: Canvas,
        scale: Float,
        offsetX: Float,
        offsetY: Float,
        bounds: RectF
    ) {
        // Address
        if (addressIndex >= 0) {
            drawMarker(canvas, swingPath[addressIndex], "ADDRESS", Color.rgb(96, 165, 250),
                scale, offsetX, offsetY, bounds)
        }

        // Top of backswing
        if (topOfBackswingIndex >= 0) {
            drawMarker(canvas, swingPath[topOfBackswingIndex], "TOP", Color.rgb(252, 211, 77),
                scale, offsetX, offsetY, bounds)
        }

        // Impact
        if (impactIndex >= 0) {
            val impactPoint = swingPath[impactIndex]
            val speedMph = (impactPoint.speed * 2.237).toInt()
            drawMarker(canvas, impactPoint, "IMPACT\n${speedMph}mph", Color.rgb(239, 68, 68),
                scale, offsetX, offsetY, bounds, isLarge = true)
        }

        // Follow-through
        if (followThroughIndex >= 0 && followThroughIndex != impactIndex) {
            drawMarker(canvas, swingPath[followThroughIndex], "FINISH", Color.rgb(5, 150, 105),
                scale, offsetX, offsetY, bounds)
        }
    }

    private fun drawMarker(
        canvas: Canvas,
        point: SwingAnalyzer.TrackPoint,
        label: String,
        color: Int,
        scale: Float,
        offsetX: Float,
        offsetY: Float,
        bounds: RectF,
        isLarge: Boolean = false
    ) {
        val transformed = transformPoint(point, scale, offsetX, offsetY, bounds)
        val radius = if (isLarge) 28f else 20f

        // Draw outer circle
        pointStrokePaint.strokeWidth = if (isLarge) 4f else 3f
        canvas.drawCircle(transformed.x, transformed.y, radius, pointStrokePaint)

        // Draw inner circle
        pointPaint.color = color
        canvas.drawCircle(transformed.x, transformed.y, radius - 3, pointPaint)

        // Draw label
        val textY = transformed.y - radius - 20
        val lines = label.split("\n")

        lines.forEachIndexed { index, line ->
            val lineY = textY - (lines.size - 1 - index) * 38f

            // Text background
            val textWidth = textPaint.measureText(line)
            textBackgroundPaint.color = Color.argb(200, 0, 0, 0)
            canvas.drawRoundRect(
                transformed.x - textWidth / 2 - 12,
                lineY - 28,
                transformed.x + textWidth / 2 + 12,
                lineY + 8,
                8f, 8f,
                textBackgroundPaint
            )

            // Text
            canvas.drawText(line, transformed.x, lineY, textPaint)
        }
    }

    private fun transformPoint(
        point: SwingAnalyzer.TrackPoint,
        scale: Float,
        offsetX: Float,
        offsetY: Float,
        bounds: RectF
    ): PointF {
        val x = (point.x - bounds.left) * scale + offsetX
        val y = (point.y - bounds.top) * scale + offsetY
        return PointF(x, y)
    }
}
