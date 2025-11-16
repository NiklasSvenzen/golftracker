package com.golftracker

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Core swing analysis engine that processes video to extract swing metrics
 * Now with real color-based club tracking!
 */
class SwingAnalyzer(private val context: Context) {

    companion object {
        private const val TAG = "SwingAnalyzer"
        private const val FRAME_INTERVAL_MS = 100L // Sample every 100ms (~10fps) for faster processing

        // Calibration: pixels per meter (will be calculated from reference object)
        // Default assumes camera ~3m away with typical phone camera
        private const val DEFAULT_PIXELS_PER_METER = 100f
    }

    private val colorTracker = ColorTracker()

    data class SwingAnalysisResult(
        val clubHeadSpeed: Int,
        val swingTempo: String,
        val swingPath: List<TrackPoint> = emptyList(),
        val backswingDuration: Long = 0,
        val downswingDuration: Long = 0,
        val maxSpeedTime: Long = 0,
        val trackingQuality: String = "Good"
    )

    data class TrackPoint(
        val x: Float,
        val y: Float,
        val timestamp: Long,
        val speed: Float = 0f
    )

    data class FrameData(
        val bitmap: Bitmap,
        val timestamp: Long
    )

    /**
     * Analyzes a video and extracts swing metrics
     * @param startMs Start time in milliseconds (0 = start of video)
     * @param endMs End time in milliseconds (0 = end of video)
     */
    suspend fun analyzeVideo(
        videoUri: Uri,
        pixelsPerMeter: Float = DEFAULT_PIXELS_PER_METER,
        startMs: Int = 0,
        endMs: Int = 0
    ): SwingAnalysisResult {
        Log.d(TAG, "Starting video analysis for: $videoUri")
        Log.d(TAG, "Calibration: $pixelsPerMeter pixels per meter")
        if (startMs > 0 || endMs > 0) {
            Log.d(TAG, "Time range: ${startMs}ms to ${endMs}ms")
        }

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, videoUri)

            // Extract frames with timestamps
            Log.d(TAG, "Step 1: Extracting frames...")
            val frameData = extractFramesWithTimestamps(retriever, startMs, endMs)
            Log.d(TAG, "✓ Extracted ${frameData.size} frames")

            if (frameData.isEmpty()) {
                Log.e(TAG, "✗ No frames extracted from video")
                return createEmptyResult()
            }

            // Detect club color from first frame (center region)
            // TODO: In future, let user select the club head manually
            Log.d(TAG, "Step 2: Detecting club color...")
            val clubColor = try {
                colorTracker.detectTargetColor(
                    frameData.first().bitmap,
                    ColorTracker.Region(
                        frameData.first().bitmap.width / 2 - 75,
                        frameData.first().bitmap.height / 2 - 75,
                        150,
                        150
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "✗ Failed to detect club color", e)
                throw e
            }
            Log.d(TAG, "✓ Detected club color - H:${clubColor.hueMin.toInt()}-${clubColor.hueMax.toInt()}, " +
                    "S:${clubColor.satMin}-${clubColor.satMax}, V:${clubColor.valMin}-${clubColor.valMax}")

            // Track club through all frames
            Log.d(TAG, "Step 3: Tracking club through ${frameData.size} frames...")
            val trackedPoints = try {
                colorTracker.trackThroughFrames(
                    frameData.map { it.bitmap },
                    frameData.map { it.timestamp },
                    clubColor
                )
            } catch (e: Exception) {
                Log.e(TAG, "✗ Failed during tracking", e)
                throw e
            }
            Log.d(TAG, "✓ Tracked ${trackedPoints.size} points (${(trackedPoints.size.toFloat()/frameData.size*100).toInt()}% success rate)")

            if (trackedPoints.isEmpty()) {
                Log.e(TAG, "✗ No tracking points found - club not detected in any frame")
                return createEmptyResult()
            }

            // Smooth the track to reduce jitter
            Log.d(TAG, "Step 4: Smoothing track...")
            val smoothedPoints = colorTracker.smoothTrack(trackedPoints)

            // Convert to TrackPoints with speed
            Log.d(TAG, "Step 5: Calculating speeds...")
            val trackPoints = calculateSpeeds(smoothedPoints, pixelsPerMeter)

            // Calculate metrics
            Log.d(TAG, "Step 6: Calculating metrics...")
            val clubHeadSpeed = calculateMaxClubHeadSpeed(trackPoints)
            val tempo = calculateSwingTempo(trackPoints)
            val quality = assessTrackingQuality(trackedPoints)

            // Find swing phases
            Log.d(TAG, "Step 7: Analyzing swing phases...")
            val (backswingDuration, downswingDuration, maxSpeedTime) =
                analyzeSwingPhases(trackPoints)

            Log.d(TAG, "✓ Analysis complete!")

            return SwingAnalysisResult(
                clubHeadSpeed = clubHeadSpeed,
                swingTempo = tempo,
                swingPath = trackPoints,
                backswingDuration = backswingDuration,
                downswingDuration = downswingDuration,
                maxSpeedTime = maxSpeedTime,
                trackingQuality = quality
            )

        } catch (e: Exception) {
            Log.e(TAG, "Error analyzing video", e)
            return createEmptyResult()
        } finally {
            retriever.release()
        }
    }

    /**
     * Extract frames with their timestamps
     * @param startMs Start time in milliseconds (0 = start of video)
     * @param endMs End time in milliseconds (0 = end of video)
     */
    private fun extractFramesWithTimestamps(
        retriever: MediaMetadataRetriever,
        startMs: Int = 0,
        endMs: Int = 0
    ): List<FrameData> {
        val frames = mutableListOf<FrameData>()
        val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
        val duration = durationStr?.toLongOrNull() ?: 0L

        if (duration == 0L) {
            Log.e(TAG, "Video has zero duration")
            return emptyList()
        }

        // Determine extraction range
        val extractStartMs = if (startMs > 0) startMs.toLong() else 0L
        val extractEndMs = if (endMs > 0 && endMs > startMs) endMs.toLong() else duration

        Log.d(TAG, "Extracting frames from ${extractStartMs}ms to ${extractEndMs}ms (total video: ${duration}ms)")

        // Extract frames at intervals within the specified range
        var time = extractStartMs * 1000 // Convert to microseconds
        val endTimeMicros = extractEndMs * 1000 // Convert to microseconds

        while (time < endTimeMicros) {
            val frame = retriever.getFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST)
            if (frame != null) {
                // Scale down frame for faster processing
                val scaledFrame = Bitmap.createScaledBitmap(
                    frame,
                    frame.width / 2,
                    frame.height / 2,
                    true
                )
                frames.add(FrameData(scaledFrame, time / 1000)) // Convert back to ms
            }
            time += FRAME_INTERVAL_MS * 1000 // Convert to microseconds
        }

        return frames
    }

    /**
     * Calculate instantaneous speed for each tracked point
     */
    private fun calculateSpeeds(
        points: List<ColorTracker.TrackedPoint>,
        pixelsPerMeter: Float
    ): List<TrackPoint> {
        if (points.size < 2) {
            return points.map { TrackPoint(it.x, it.y, it.timestamp, 0f) }
        }

        return points.mapIndexed { index, point ->
            val speed = if (index == 0) {
                0f
            } else {
                val prev = points[index - 1]
                val dx = point.x - prev.x
                val dy = point.y - prev.y
                val distancePixels = sqrt(dx * dx + dy * dy)
                val distanceMeters = distancePixels / pixelsPerMeter
                val timeSeconds = (point.timestamp - prev.timestamp) / 1000f

                if (timeSeconds > 0) {
                    distanceMeters / timeSeconds // meters per second
                } else {
                    0f
                }
            }

            TrackPoint(point.x, point.y, point.timestamp, speed)
        }
    }

    /**
     * Find maximum club head speed and convert to mph
     */
    private fun calculateMaxClubHeadSpeed(trackPoints: List<TrackPoint>): Int {
        if (trackPoints.isEmpty()) return 0

        val maxSpeedMetersPerSec = trackPoints.maxOfOrNull { it.speed } ?: 0f

        // Convert m/s to mph (1 m/s = 2.237 mph)
        val speedMph = maxSpeedMetersPerSec * 2.237f

        Log.d(TAG, "Max speed: $maxSpeedMetersPerSec m/s = $speedMph mph")

        // Typical club speeds: 70-100 mph for amateurs, 100-120 for good players, 120-140 for pros
        // If result seems unrealistic, it's likely calibration issue
        return speedMph.toInt().coerceIn(0, 200)
    }

    /**
     * Calculate swing tempo (backswing:downswing ratio)
     */
    private fun calculateSwingTempo(trackPoints: List<TrackPoint>): String {
        if (trackPoints.size < 3) return "--:--"

        // Find the top of backswing (point with minimum X coordinate, assuming right-handed)
        // and impact (point with maximum speed)
        val topOfBackswingIndex = trackPoints.indices.minByOrNull { trackPoints[it].x } ?: 0
        val impactIndex = trackPoints.indices.maxByOrNull { trackPoints[it].speed } ?: trackPoints.lastIndex

        if (impactIndex <= topOfBackswingIndex) {
            return "--:--"
        }

        // Calculate durations
        val backswingTime = trackPoints[topOfBackswingIndex].timestamp
        val downswingTime = trackPoints[impactIndex].timestamp - trackPoints[topOfBackswingIndex].timestamp

        if (downswingTime == 0L) return "--:--"

        val ratio = backswingTime.toFloat() / downswingTime.toFloat()

        // Typical ratios: 2:1 to 4:1, with 3:1 being ideal
        return String.format("%.1f:1", ratio)
    }

    /**
     * Analyze swing phases and timing
     */
    private fun analyzeSwingPhases(trackPoints: List<TrackPoint>): Triple<Long, Long, Long> {
        if (trackPoints.isEmpty()) return Triple(0, 0, 0)

        val topIndex = trackPoints.indices.minByOrNull { trackPoints[it].x } ?: 0
        val impactIndex = trackPoints.indices.maxByOrNull { trackPoints[it].speed } ?: trackPoints.lastIndex

        val backswingDuration = if (topIndex > 0) {
            trackPoints[topIndex].timestamp - trackPoints[0].timestamp
        } else 0L

        val downswingDuration = if (impactIndex > topIndex) {
            trackPoints[impactIndex].timestamp - trackPoints[topIndex].timestamp
        } else 0L

        val maxSpeedTime = trackPoints[impactIndex].timestamp

        return Triple(backswingDuration, downswingDuration, maxSpeedTime)
    }

    /**
     * Assess tracking quality based on confidence scores
     */
    private fun assessTrackingQuality(points: List<ColorTracker.TrackedPoint>): String {
        if (points.isEmpty()) return "Failed"

        val avgConfidence = points.map { it.confidence }.average()

        return when {
            avgConfidence > 0.7 -> "Excellent"
            avgConfidence > 0.5 -> "Good"
            avgConfidence > 0.3 -> "Fair"
            else -> "Poor"
        }
    }

    private fun createEmptyResult() = SwingAnalysisResult(
        clubHeadSpeed = 0,
        swingTempo = "--:--",
        swingPath = emptyList(),
        trackingQuality = "Failed"
    )
}
