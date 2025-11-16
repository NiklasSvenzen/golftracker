# Golf Tracker - Android Golf Swing Analyzer

A camera-based golf swing analysis app for Android that tracks swing mechanics and provides real-time feedback. Think of it as a "poor man's TrackMan" using your Samsung Galaxy S22's camera.

## Features

### Current Implementation
- **High-Speed Video Capture**: Records golf swings at high frame rates (up to 120fps on supported devices)
- **Swing Analysis Framework**: Foundation for analyzing club head speed, swing tempo, and swing path
- **Visual Alignment Guides**: On-screen guides to help position yourself correctly
- **Video Storage**: Automatically saves recordings to your device

### Planned Features
- **Club Head Tracking**: Real-time club position tracking using computer vision
- **Pose Detection**: Body mechanics analysis (hip rotation, shoulder turn, posture)
- **Swing Metrics**:
  - Club head speed calculation
  - Swing tempo (backswing:downswing ratio)
  - Swing plane visualization
- **Historical Analysis**: Compare swings over time
- **Ball Flight Tracking**: Initial trajectory analysis

## What Can Be Tracked vs TrackMan

### Camera-Based App CAN Track:
- ✅ Club head speed (calculated from video)
- ✅ Swing plane and path
- ✅ Swing tempo and timing
- ✅ Body positions and posture
- ✅ Club positions at key points
- ✅ Ball launch direction (initial trajectory)

### Camera CANNOT Track (requires radar):
- ❌ Ball spin rate (backspin/sidespin)
- ❌ Precise ball speed
- ❌ Carry distance / total distance
- ❌ Exact launch angle
- ❌ Smash factor

## Technical Stack

- **Language**: Kotlin
- **Min SDK**: 26 (Android 8.0)
- **Target SDK**: 34 (Android 14)
- **Key Libraries**:
  - CameraX for video capture
  - MediaPipe for pose detection
  - OpenCV for computer vision
  - Kotlin Coroutines for async operations

## Setup Instructions

### Prerequisites
1. **Android Studio** (Latest stable version recommended)
   - Download from: https://developer.android.com/studio

2. **Samsung Galaxy S22** (or compatible device)
   - Must support Camera2 API
   - High frame rate video recording capability

### Installation Steps

1. **Clone/Open the project**
   ```bash
   # If you haven't already, navigate to this directory in Android Studio
   # File -> Open -> Select the golftracker folder
   ```

2. **Sync Gradle**
   - Android Studio should automatically prompt to sync
   - If not: File -> Sync Project with Gradle Files

3. **Connect your device**
   - Enable Developer Options on your Samsung S22:
     - Settings -> About Phone -> Tap "Build Number" 7 times
   - Enable USB Debugging:
     - Settings -> Developer Options -> USB Debugging
   - Connect via USB cable

4. **Run the app**
   - Click the "Run" button (green play icon) in Android Studio
   - Select your Samsung S22 from the device list

## Project Structure

```
golftracker/
├── app/
│   ├── src/main/
│   │   ├── java/com/golftracker/
│   │   │   ├── MainActivity.kt          # App entry point
│   │   │   ├── CameraActivity.kt        # Video capture
│   │   │   ├── AnalysisActivity.kt      # Swing analysis display
│   │   │   └── SwingAnalyzer.kt         # Core analysis engine
│   │   ├── res/
│   │   │   ├── layout/                  # UI layouts
│   │   │   └── values/                  # Strings, colors, themes
│   │   └── AndroidManifest.xml
│   └── build.gradle
├── build.gradle
├── settings.gradle
└── README.md
```

## Current Development Status

### ✅ Completed
- [x] Project structure setup
- [x] Camera permission handling
- [x] High-speed video capture interface
- [x] Basic UI with Material Design
- [x] Video storage to device
- [x] Analysis activity framework

### 🚧 In Progress
- [ ] Camera2 API configuration for optimal frame rates
- [ ] MediaPipe integration for pose detection
- [ ] OpenCV club tracking implementation
- [ ] Swing metrics calculation algorithms

### 📋 To Do
- [ ] Machine learning model for club detection
- [ ] Calibration system for accurate measurements
- [ ] Historical swing comparison
- [ ] Settings and configuration
- [ ] Export functionality

## Usage

1. **Launch the app** and grant camera permissions
2. **Tap "Record Swing"** to open the camera
3. **Position your device**:
   - Place on a tripod or stable surface
   - Position camera perpendicular to your swing plane
   - Distance: ~10-15 feet away
   - Ensure full swing is in frame
4. **Tap the record button** and perform your swing
5. **Tap stop** when finished
6. **View analysis** (coming soon - will show automatically)

## Known Limitations

1. **Accuracy**: Camera-based tracking is inherently less accurate than radar systems
2. **Lighting**: Performance depends on good lighting conditions
3. **Frame Rate**: Actual FPS depends on device capabilities
4. **Calibration**: Measurements require proper camera positioning
5. **Ball Tracking**: Limited to visible trajectory in frame

## Contributing

This is a work in progress! Areas that need development:

1. **Computer Vision**: Implementing robust club and ball tracking
2. **Machine Learning**: Training models for club detection
3. **Calibration**: Developing automatic calibration system
4. **UI/UX**: Improving user interface and feedback
5. **Testing**: Testing on various devices and conditions

## License

[Add your license here]

## Acknowledgments

- MediaPipe by Google for pose detection capabilities
- OpenCV community for computer vision tools
- CameraX team for simplified camera APIs
