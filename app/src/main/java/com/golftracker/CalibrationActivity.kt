package com.golftracker

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.widget.NestedScrollView
import com.google.android.material.button.MaterialButton

class CalibrationActivity : AppCompatActivity() {

    private lateinit var scrollView: NestedScrollView
    private lateinit var previewView: PreviewView
    private lateinit var calibrationOverlay: CalibrationOverlay
    private lateinit var measurementValue: TextView
    private lateinit var calibrationResult: TextView
    private lateinit var resetButton: MaterialButton
    private lateinit var calibrateButton: MaterialButton

    private lateinit var prefs: SharedPreferences

    companion object {
        private const val TAG = "CalibrationActivity"
        private const val PREFS_NAME = "golf_tracker_prefs"
        private const val KEY_PIXELS_PER_METER = "pixels_per_meter"
        private const val KEY_IS_CALIBRATED = "is_calibrated"

        // Golf ball diameter in meters
        private const val GOLF_BALL_DIAMETER_M = 0.04267f // 42.67mm

        fun getPixelsPerMeter(context: Context): Float {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getFloat(KEY_PIXELS_PER_METER, 100f) // Default 100 if not calibrated
        }

        fun isCalibrated(context: Context): Boolean {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getBoolean(KEY_IS_CALIBRATED, false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calibration)

        scrollView = findViewById(R.id.scrollView)
        previewView = findViewById(R.id.previewView)
        calibrationOverlay = findViewById(R.id.calibrationOverlay)
        measurementValue = findViewById(R.id.measurementValue)
        calibrationResult = findViewById(R.id.calibrationResult)
        resetButton = findViewById(R.id.resetButton)
        calibrateButton = findViewById(R.id.calibrateButton)

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // Setup camera
        startCamera()

        // Setup overlay callbacks
        calibrationOverlay.onMeasurementChanged = { pixels ->
            updateMeasurement(pixels)
        }

        calibrationOverlay.onDrawingStateChanged = { isDrawing ->
            // Disable scrolling while drawing to prevent interference
            scrollView.isNestedScrollingEnabled = !isDrawing
            scrollView.requestDisallowInterceptTouchEvent(isDrawing)
        }

        // Button listeners
        resetButton.setOnClickListener {
            calibrationOverlay.reset()
            updateMeasurement(0f)
        }

        calibrateButton.setOnClickListener {
            saveCalibration()
        }

        // Show existing calibration if any
        if (isCalibrated(this)) {
            val existingCalibration = getPixelsPerMeter(this)
            calibrationResult.text = "Current calibration: ${existingCalibration.toInt()} pixels/meter\n" +
                    "Draw a new line to recalibrate"
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            // Preview
            val preview = Preview.Builder()
                .build()
                .also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

            // Select back camera
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview
                )
            } catch (exc: Exception) {
                Toast.makeText(this, "Failed to start camera", Toast.LENGTH_SHORT).show()
            }

        }, ContextCompat.getMainExecutor(this))
    }

    private fun updateMeasurement(pixels: Float) {
        if (pixels > 0) {
            measurementValue.text = "${pixels.toInt()} pixels"

            // Calculate what this means for calibration
            val pixelsPerMeter = pixels / GOLF_BALL_DIAMETER_M

            calibrationResult.text = "Golf ball diameter measured\n" +
                    "Calibration: ${pixelsPerMeter.toInt()} pixels per meter\n" +
                    "Camera distance: ~${String.format("%.1f", estimateDistance(pixelsPerMeter))}m"

            calibrateButton.isEnabled = pixels >= 10 // Minimum 10 pixels for valid measurement
        } else {
            measurementValue.text = "-- pixels"
            calibrationResult.text = "Draw line across golf ball diameter"
            calibrateButton.isEnabled = false
        }
    }

    private fun estimateDistance(pixelsPerMeter: Float): Float {
        // Rough estimate based on typical phone camera FOV
        // This is approximate but gives user an idea
        return 15000f / pixelsPerMeter // Rough formula based on typical phone camera
    }

    private fun saveCalibration() {
        val measuredPixels = calibrationOverlay.getMeasuredPixels()

        if (measuredPixels < 10) {
            Toast.makeText(this, "Measurement too small. Please measure the full golf ball diameter.", Toast.LENGTH_LONG).show()
            return
        }

        val pixelsPerMeter = measuredPixels / GOLF_BALL_DIAMETER_M

        // Save to preferences
        prefs.edit().apply {
            putFloat(KEY_PIXELS_PER_METER, pixelsPerMeter)
            putBoolean(KEY_IS_CALIBRATED, true)
            apply()
        }

        Toast.makeText(
            this,
            "✓ Calibration saved: ${pixelsPerMeter.toInt()} pixels/meter\n" +
                    "Your swing speeds will now be accurate!",
            Toast.LENGTH_LONG
        ).show()

        finish()
    }
}
