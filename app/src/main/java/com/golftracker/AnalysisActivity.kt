package com.golftracker

import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class AnalysisActivity : AppCompatActivity() {

    private lateinit var videoView: VideoView
    private lateinit var swingPathView: SwingPathView
    private lateinit var playButton: FloatingActionButton
    private lateinit var clubSpeedValue: TextView
    private lateinit var swingTempoValue: TextView
    private lateinit var statusText: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var saveButton: MaterialButton
    private lateinit var backButton: MaterialButton

    // Trimming UI elements
    private lateinit var trimmingCard: CardView
    private lateinit var metricsCard: CardView
    private lateinit var startSeekBar: SeekBar
    private lateinit var endSeekBar: SeekBar
    private lateinit var startTimeText: TextView
    private lateinit var endTimeText: TextView
    private lateinit var analyzeButton: MaterialButton

    private var videoUri: Uri? = null
    private lateinit var swingAnalyzer: SwingAnalyzer
    private var isPlaying = false
    private var analysisResult: SwingAnalyzer.SwingAnalysisResult? = null
    private var videoDurationMs: Int = 0
    private var selectedStartMs: Int = 0
    private var selectedEndMs: Int = 0

    companion object {
        private const val TAG = "AnalysisActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_analysis)

        // Get video URI from intent
        val uriString = intent.getStringExtra("videoUri")
        videoUri = if (uriString != null) Uri.parse(uriString) else null

        // Initialize views
        videoView = findViewById(R.id.videoView)
        swingPathView = findViewById(R.id.swingPathView)
        playButton = findViewById(R.id.playButton)
        clubSpeedValue = findViewById(R.id.clubSpeedValue)
        swingTempoValue = findViewById(R.id.swingTempoValue)
        statusText = findViewById(R.id.statusText)
        progressBar = findViewById(R.id.progressBar)
        saveButton = findViewById(R.id.saveButton)
        backButton = findViewById(R.id.backButton)

        // Initialize trimming UI
        trimmingCard = findViewById(R.id.trimmingCard)
        metricsCard = findViewById(R.id.metricsCard)
        startSeekBar = findViewById(R.id.startSeekBar)
        endSeekBar = findViewById(R.id.endSeekBar)
        startTimeText = findViewById(R.id.startTimeText)
        endTimeText = findViewById(R.id.endTimeText)
        analyzeButton = findViewById(R.id.analyzeButton)

        swingAnalyzer = SwingAnalyzer(this)

        // Initially hide metrics card, show trimming card
        metricsCard.visibility = View.GONE
        trimmingCard.visibility = View.VISIBLE

        // Setup video
        videoUri?.let { uri ->
            setupVideo(uri)
        } ?: run {
            statusText.text = "No video to analyze"
            progressBar.visibility = View.GONE
            analyzeButton.isEnabled = false
        }

        // Setup trimming controls
        setupTrimmingControls()

        // Button listeners
        saveButton.setOnClickListener {
            Toast.makeText(this, "Analysis saved!", Toast.LENGTH_SHORT).show()
            finish()
        }

        backButton.setOnClickListener {
            finish()
        }

        playButton.setOnClickListener {
            toggleVideoPlayback()
        }
    }

    private fun setupVideo(uri: Uri) {
        try {
            Log.d(TAG, "Setting up video with URI: $uri")

            // Make VideoView visible and focusable
            videoView.setZOrderOnTop(false)
            videoView.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            videoView.setVideoURI(uri)
            videoView.requestFocus()

            videoView.setOnPreparedListener { mediaPlayer ->
                Log.d(TAG, "Video prepared successfully - Duration: ${mediaPlayer.duration}ms, " +
                        "Width: ${mediaPlayer.videoWidth}, Height: ${mediaPlayer.videoHeight}")

                mediaPlayer.isLooping = false
                playButton.visibility = View.VISIBLE

                // Store video duration
                videoDurationMs = mediaPlayer.duration

                // Initialize seekbars with video duration
                startSeekBar.max = videoDurationMs
                endSeekBar.max = videoDurationMs
                startSeekBar.progress = 0
                endSeekBar.progress = videoDurationMs

                selectedStartMs = 0
                selectedEndMs = videoDurationMs

                updateTimeTexts()

                // Enable analyze button
                analyzeButton.isEnabled = true

                // Start and immediately pause to show first frame
                videoView.start()
                videoView.pause()
                videoView.seekTo(100) // Seek to 100ms to ensure frame is loaded

                Log.d(TAG, "Video first frame should be visible now")
            }

            videoView.setOnInfoListener { _, what, extra ->
                Log.d(TAG, "Video info: what=$what, extra=$extra")
                false
            }

            videoView.setOnErrorListener { _, what, extra ->
                Log.e(TAG, "Video error: what=$what, extra=$extra")
                Log.e(TAG, "Error types: MEDIA_ERROR_UNKNOWN=1, MEDIA_ERROR_SERVER_DIED=100")
                Toast.makeText(this, "Error loading video (code: $what)", Toast.LENGTH_LONG).show()
                playButton.visibility = View.GONE
                true
            }

            videoView.setOnCompletionListener {
                // Loop the video
                videoView.seekTo(0)
                videoView.start()
                Log.d(TAG, "Video looping")
            }

        } catch (e: Exception) {
            Log.e(TAG, "Exception setting up video", e)
            Toast.makeText(this, "Could not load video: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun toggleVideoPlayback() {
        if (isPlaying) {
            videoView.pause()
            playButton.setImageResource(android.R.drawable.ic_media_play)
            isPlaying = false
        } else {
            videoView.start()
            playButton.setImageResource(android.R.drawable.ic_media_pause)
            isPlaying = true
        }
    }

    private fun analyzeSwing(uri: Uri, startMs: Int = 0, endMs: Int = 0) {
        lifecycleScope.launch {
            try {
                // Show progress UI
                progressBar.visibility = View.VISIBLE
                progressBar.progress = 0

                // Step 1: Starting analysis
                val duration = if (endMs > startMs) (endMs - startMs) / 1000.0 else videoDurationMs / 1000.0
                updateStatus("Starting analysis (${String.format("%.1f", duration)}s selected)...", 10)
                delay(300)

                // Step 2: Extract frames
                updateStatus("Extracting video frames...", 20)
                delay(300)

                // Get calibration value
                val pixelsPerMeter = CalibrationActivity.getPixelsPerMeter(this@AnalysisActivity)
                val isCalibrated = CalibrationActivity.isCalibrated(this@AnalysisActivity)

                Log.d(TAG, "Using calibration: $pixelsPerMeter pixels/meter (calibrated: $isCalibrated)")
                Log.d(TAG, "Analyzing video from ${startMs}ms to ${endMs}ms")

                // Step 3: Perform analysis in background with 120 second timeout
                val result = try {
                    withTimeout(120000L) { // 120 seconds max
                        withContext(Dispatchers.Default) {
                            // Update progress during analysis
                            launch(Dispatchers.Main) {
                                delay(1000)
                                updateStatus("Detecting club color...", 40)
                                delay(2000)
                                updateStatus("Tracking club through frames...", 60)
                                delay(2000)
                                updateStatus("Calculating metrics...", 80)
                            }

                            // Actual analysis
                            Log.d(TAG, "Starting video analysis...")
                            val analysisResult = try {
                                swingAnalyzer.analyzeVideo(uri, pixelsPerMeter, startMs, endMs)
                            } catch (e: Exception) {
                                Log.e(TAG, "Error in analyzeVideo", e)
                                throw e
                            }
                            Log.d(TAG, "Video analysis completed")
                            analysisResult
                        }
                    }
                } catch (e: TimeoutCancellationException) {
                    Log.e(TAG, "Analysis timed out after 120 seconds")
                    throw Exception("Analysis took too long (>120s). Try recording a shorter swing or check lighting conditions.")
                }

                // Step 4: Complete
                updateStatus("Finalizing results...", 95)
                delay(300)

                // Store result
                analysisResult = result

                // Update UI with results
                clubSpeedValue.text = "${result.clubHeadSpeed} mph"

                // Enhanced tempo display
                val tempoEvaluation = evaluateTempo(result.swingTempo)
                swingTempoValue.text = "${result.swingTempo}\n$tempoEvaluation"

                // Show swing path visualization
                swingPathView.setSwingData(result.swingPath)

                // Final status with quality
                val qualityColor = when (result.trackingQuality) {
                    "Excellent", "Good" -> "✓"
                    "Fair" -> "⚠"
                    else -> "✗"
                }
                updateStatus("$qualityColor Analysis complete - Quality: ${result.trackingQuality}", 100)

                progressBar.visibility = View.GONE

                Log.d(TAG, "Analysis complete: Speed=${result.clubHeadSpeed} mph, " +
                        "Tempo=${result.swingTempo}, Quality=${result.trackingQuality}, " +
                        "Tracked points: ${result.swingPath.size}, " +
                        "Backswing: ${result.backswingDuration}ms, Downswing: ${result.downswingDuration}ms")

            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Analysis timed out", e)
                statusText.text = "⏱ Timeout: Analysis took too long"
                clubSpeedValue.text = "-- mph"
                swingTempoValue.text = "--:--"
                progressBar.visibility = View.GONE
                Toast.makeText(this@AnalysisActivity,
                    "Analysis timed out. Try a shorter video or better lighting.",
                    Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Log.e(TAG, "Analysis failed", e)
                e.printStackTrace()

                val errorMsg = when {
                    e.message?.contains("No frames") == true -> "Could not extract frames from video"
                    e.message?.contains("tracking") == true -> "Failed to track club. Try adding colored tape to club head."
                    else -> e.message ?: "Unknown error"
                }

                statusText.text = "✗ Error: $errorMsg"
                clubSpeedValue.text = "-- mph"
                swingTempoValue.text = "--:--"
                progressBar.visibility = View.GONE

                Toast.makeText(this@AnalysisActivity,
                    "Analysis failed: $errorMsg\nCheck Logcat for details",
                    Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun updateStatus(message: String, progress: Int) {
        statusText.text = message
        progressBar.progress = progress
        Log.d(TAG, "Progress: $progress% - $message")
    }

    override fun onPause() {
        super.onPause()
        if (isPlaying) {
            videoView.pause()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        videoView.stopPlayback()
    }

    private fun evaluateTempo(tempoString: String): String {
        // Parse "X.X:1" format tempo ratio
        val ratio = tempoString.replace(":1", "").toFloatOrNull() ?: return "Unable to evaluate"

        return when {
            ratio in 2.5f..3.5f -> "✓ Excellent tempo"
            ratio in 2.0f..2.5f -> "↑ Slightly fast"
            ratio < 2.0f -> "⚠ Too rushed"
            ratio in 3.5f..4.5f -> "↓ Slightly slow"
            else -> "⚠ Too slow"
        }
    }

    private fun setupTrimmingControls() {
        // Start seekbar listener
        startSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    selectedStartMs = progress
                    // Ensure start is before end
                    if (selectedStartMs >= selectedEndMs) {
                        selectedStartMs = (selectedEndMs - 100).coerceAtLeast(0)
                        startSeekBar.progress = selectedStartMs
                    }
                    updateTimeTexts()
                    // Seek video to show selected start frame
                    if (!isPlaying) {
                        videoView.seekTo(selectedStartMs)
                    }
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                if (isPlaying) {
                    videoView.pause()
                    isPlaying = false
                    playButton.setImageResource(android.R.drawable.ic_media_play)
                }
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // End seekbar listener
        endSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    selectedEndMs = progress
                    // Ensure end is after start
                    if (selectedEndMs <= selectedStartMs) {
                        selectedEndMs = (selectedStartMs + 100).coerceAtMost(videoDurationMs)
                        endSeekBar.progress = selectedEndMs
                    }
                    updateTimeTexts()
                    // Seek video to show selected end frame
                    if (!isPlaying) {
                        videoView.seekTo(selectedEndMs)
                    }
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                if (isPlaying) {
                    videoView.pause()
                    isPlaying = false
                    playButton.setImageResource(android.R.drawable.ic_media_play)
                }
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Analyze button listener
        analyzeButton.setOnClickListener {
            // Hide trimming card, show metrics card
            trimmingCard.visibility = View.GONE
            metricsCard.visibility = View.VISIBLE

            // Start analysis with selected time range
            videoUri?.let { uri ->
                analyzeSwing(uri, selectedStartMs, selectedEndMs)
            }
        }
    }

    private fun updateTimeTexts() {
        startTimeText.text = String.format("%.1fs", selectedStartMs / 1000.0)
        endTimeText.text = String.format("%.1fs", selectedEndMs / 1000.0)
    }
}
