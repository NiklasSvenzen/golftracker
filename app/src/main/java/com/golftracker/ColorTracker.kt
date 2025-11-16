package com.golftracker

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Tracks a colored object (golf club head) through video frames
 * Uses HSV color space for better color matching under varying lighting
 */
class ColorTracker {

    companion object {
        private const val TAG = "ColorTracker"
    }

    data class TrackedPoint(
        val x: Float,
        val y: Float,
        val timestamp: Long,
        val confidence: Float = 1.0f
    )

    data class ColorRange(
        val hueMin: Float,
        val hueMax: Float,
        val satMin: Float,
        val satMax: Float,
        val valMin: Float,
        val valMax: Float
    )

    /**
     * Automatically detect the dominant moving object in the first frame
     * This assumes the club is the primary moving object
     */
    fun detectTargetColor(frame: Bitmap, sampleRegion: Region? = null): ColorRange {
        val region = sampleRegion ?: Region(
            x = frame.width / 2 - 50,
            y = frame.height / 2 - 50,
            width = 100,
            height = 100
        )

        val colors = mutableListOf<HSV>()

        // Sample colors from the region
        for (x in region.x until (region.x + region.width).coerceAtMost(frame.width)) {
            for (y in region.y until (region.y + region.height).coerceAtMost(frame.height)) {
                val pixel = frame.getPixel(x, y)
                val hsv = rgbToHSV(pixel)
                colors.add(hsv)
            }
        }

        // Calculate average color and create range with tolerance
        val avgHue = colors.map { it.h }.average().toFloat()
        val avgSat = colors.map { it.s }.average().toFloat()
        val avgVal = colors.map { it.v }.average().toFloat()

        // Create range with ±20% tolerance
        return ColorRange(
            hueMin = (avgHue - 20).coerceAtLeast(0f),
            hueMax = (avgHue + 20).coerceAtMost(360f),
            satMin = (avgSat - 0.2f).coerceAtLeast(0f),
            satMax = (avgSat + 0.2f).coerceAtMost(1f),
            valMin = (avgVal - 0.2f).coerceAtLeast(0f),
            valMax = (avgVal + 0.2f).coerceAtMost(1f)
        )
    }

    /**
     * Track the target color in a frame and return its centroid
     */
    fun trackInFrame(
        frame: Bitmap,
        colorRange: ColorRange,
        timestamp: Long,
        previousPoint: TrackedPoint? = null
    ): TrackedPoint? {

        val matchingPixels = mutableListOf<Pair<Int, Int>>()
        val scaleFactor = 4 // Process every 4th pixel for performance

        // Search region: if we have previous point, search nearby; otherwise search full frame
        val searchRegion = previousPoint?.let {
            val searchRadius = 200 // pixels
            Region(
                x = (it.x.toInt() - searchRadius).coerceAtLeast(0),
                y = (it.y.toInt() - searchRadius).coerceAtLeast(0),
                width = (searchRadius * 2).coerceAtMost(frame.width),
                height = (searchRadius * 2).coerceAtMost(frame.height)
            )
        } ?: Region(0, 0, frame.width, frame.height)

        // Find all pixels matching the target color
        var x = searchRegion.x
        while (x < (searchRegion.x + searchRegion.width).coerceAtMost(frame.width)) {
            var y = searchRegion.y
            while (y < (searchRegion.y + searchRegion.height).coerceAtMost(frame.height)) {
                val pixel = frame.getPixel(x, y)
                val hsv = rgbToHSV(pixel)

                if (isColorMatch(hsv, colorRange)) {
                    matchingPixels.add(Pair(x, y))
                }
                y += scaleFactor
            }
            x += scaleFactor
        }

        if (matchingPixels.isEmpty()) {
            Log.w(TAG, "No matching pixels found at timestamp $timestamp")
            return null
        }

        // Calculate centroid of matching pixels
        val centroidX = matchingPixels.map { it.first }.average().toFloat()
        val centroidY = matchingPixels.map { it.second }.average().toFloat()

        // Calculate confidence based on cluster size and compactness
        val confidence = calculateConfidence(matchingPixels, centroidX, centroidY)

        return TrackedPoint(centroidX, centroidY, timestamp, confidence)
    }

    /**
     * Track through multiple frames
     */
    fun trackThroughFrames(
        frames: List<Bitmap>,
        timestamps: List<Long>,
        colorRange: ColorRange
    ): List<TrackedPoint> {
        val points = mutableListOf<TrackedPoint>()
        var previousPoint: TrackedPoint? = null

        frames.forEachIndexed { index, frame ->
            val timestamp = timestamps.getOrNull(index) ?: (index * 33L) // default 30fps
            val point = trackInFrame(frame, colorRange, timestamp, previousPoint)

            if (point != null) {
                points.add(point)
                previousPoint = point
            } else {
                Log.w(TAG, "Lost tracking at frame $index")
            }
        }

        Log.d(TAG, "Tracked ${points.size} points across ${frames.size} frames")
        return points
    }

    /**
     * Smooth tracked points to reduce jitter
     */
    fun smoothTrack(points: List<TrackedPoint>, windowSize: Int = 5): List<TrackedPoint> {
        if (points.size < windowSize) return points

        return points.mapIndexed { index, point ->
            val start = (index - windowSize / 2).coerceAtLeast(0)
            val end = (index + windowSize / 2).coerceAtMost(points.size - 1)

            val window = points.subList(start, end + 1)
            val avgX = window.map { it.x }.average().toFloat()
            val avgY = window.map { it.y }.average().toFloat()

            TrackedPoint(avgX, avgY, point.timestamp, point.confidence)
        }
    }

    // Helper classes and functions

    data class Region(val x: Int, val y: Int, val width: Int, val height: Int)

    data class HSV(val h: Float, val s: Float, val v: Float)

    private fun rgbToHSV(color: Int): HSV {
        val r = Color.red(color) / 255f
        val g = Color.green(color) / 255f
        val b = Color.blue(color) / 255f

        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min

        // Hue calculation
        val h = when {
            delta == 0f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0) it + 360f else it }

        // Saturation calculation
        val s = if (max == 0f) 0f else delta / max

        // Value calculation
        val v = max

        return HSV(h, s, v)
    }

    private fun isColorMatch(hsv: HSV, range: ColorRange): Boolean {
        // Handle hue wrap-around (red is at 0 and 360)
        val hueMatch = if (range.hueMin > range.hueMax) {
            hsv.h >= range.hueMin || hsv.h <= range.hueMax
        } else {
            hsv.h in range.hueMin..range.hueMax
        }

        return hueMatch &&
                hsv.s in range.satMin..range.satMax &&
                hsv.v in range.valMin..range.valMax
    }

    private fun calculateConfidence(
        pixels: List<Pair<Int, Int>>,
        centroidX: Float,
        centroidY: Float
    ): Float {
        if (pixels.isEmpty()) return 0f

        // Confidence based on:
        // 1. Number of matching pixels (more is better, up to a point)
        // 2. Compactness of cluster (tighter is better)

        val sizeScore = (pixels.size / 100f).coerceIn(0f, 1f)

        val avgDistance = pixels.map { (x, y) ->
            sqrt((x - centroidX).pow(2) + (y - centroidY).pow(2))
        }.average().toFloat()

        val compactScore = (1f / (1f + avgDistance / 50f)).coerceIn(0f, 1f)

        return (sizeScore * 0.4f + compactScore * 0.6f)
    }
}
