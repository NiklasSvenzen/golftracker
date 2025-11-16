# Golf Tracker - Usage Guide

## Phase 2A Complete: Color-Based Club Tracking

Your app now has **real swing analysis capabilities**! Here's what's been implemented and how to use it.

## What's New

### Implemented Features:
1. ✅ **Color-based club tracking** - Automatically detects and tracks club head through video
2. ✅ **Club head speed calculation** - Measures maximum club speed in mph
3. ✅ **Swing tempo analysis** - Calculates backswing:downswing ratio
4. ✅ **Tracking quality assessment** - Tells you how reliable the analysis is
5. ✅ **Automatic analysis** - After recording, analysis runs automatically

## How to Use

### Step 1: Setup Your Recording Position

**Camera Placement:**
- Place your phone on a tripod or stable surface
- Position camera **perpendicular** to your swing plane (side view)
- Distance: **10-15 feet** away from where you'll swing
- Ensure your entire swing fits in the frame
- Landscape orientation works best

**Lighting:**
- Record in **good, consistent lighting**
- Avoid direct sunlight in camera lens
- Early morning or late afternoon outdoor lighting is ideal
- Or use consistent indoor lighting

### Step 2: Prepare Your Club

For best tracking results:

**Option 1: Use Colored Tape (Recommended)**
- Wrap a bright colored tape (red, yellow, or orange) around the club head
- Color should contrast with background
- About 2-3 inches of tape around the club face/head

**Option 2: Natural Club Color**
- The app will attempt to track your club's natural color
- Works best with shiny or brightly colored clubs
- May be less reliable than using colored tape

### Step 3: Record Your Swing

1. Open the app and tap **"Record Swing"**
2. Position yourself in frame with club at address
3. Tap the **camera button** to start recording
4. Perform your swing
5. Tap **stop** after follow-through
6. The app will automatically begin analysis

### Step 4: Review Results

The analysis screen shows:

**Club Head Speed:**
- Measured in mph
- Typical ranges:
  - Beginners: 60-80 mph
  - Average golfers: 80-95 mph
  - Good players: 95-110 mph
  - Advanced/pros: 110-130+ mph

**Swing Tempo:**
- Shown as ratio (e.g., "3.0:1")
- Ideal tempo is around **3:1** (backswing 3x longer than downswing)
- Common ratios: 2:1 to 4:1

**Tracking Quality:**
- Excellent: Very reliable results
- Good: Reliable results
- Fair: Results may have some error
- Poor: Consider re-recording with better lighting/setup

## Understanding the Results

### Why Might Speed Seem Off?

The app uses a default calibration that assumes:
- Camera is ~3 meters (10 feet) away
- Standard phone camera lens

**If your speeds seem too high or too low:**
1. Ensure camera distance is correct (10-15 feet)
2. Make sure entire swing is visible
3. Check that club is being tracked correctly
4. Consider re-recording with colored tape on club head

*Note: Calibration feature coming soon for more accurate measurements!*

### Tips for Best Results

**DO:**
- ✅ Use a tripod or stable surface
- ✅ Record in consistent lighting
- ✅ Keep camera still during swing
- ✅ Position camera perpendicular to swing plane
- ✅ Make sure entire swing fits in frame
- ✅ Use brightly colored tape on club head
- ✅ Perform a smooth, full swing

**DON'T:**
- ❌ Hold the phone while recording
- ❌ Record in changing/flickering light
- ❌ Get too close (minimum 10 feet)
- ❌ Record from front or behind (use side view)
- ❌ Cut off club head or follow-through
- ❌ Use in very low light conditions
- ❌ Rush the swing

## How the Tracking Works

### Color Detection:
1. App samples the center region of the first frame
2. Detects the dominant color (your club)
3. Creates a color range to track

### Frame-by-Frame Tracking:
1. Processes video at ~30fps
2. Finds pixels matching club color in each frame
3. Calculates centroid (center point) of matching pixels
4. Smooths the track to reduce jitter

### Speed Calculation:
1. Measures distance club moves between frames (in pixels)
2. Converts pixels to real-world distance using calibration
3. Calculates speed (distance ÷ time)
4. Finds maximum speed across all frames
5. Converts to mph

### Tempo Calculation:
1. Finds top of backswing (furthest point back)
2. Finds impact (point of maximum speed)
3. Calculates time for each phase
4. Expresses as ratio

## Troubleshooting

### "Tracking Quality: Poor" or "Failed"

**Possible causes:**
- Club color similar to background
- Insufficient lighting
- Motion blur (swing too fast for frame rate)
- Club head goes out of frame
- Camera too far away

**Solutions:**
- Add colored tape to club head
- Improve lighting
- Move camera slightly closer
- Check camera angle
- Record at slightly slower swing speed for testing

### Speed Seems Unrealistic

**Too High (>140 mph for non-pros):**
- Camera might be closer than 10 feet
- Tracking wrong object (ball, hands, etc.)
- Try with colored tape on club head only

**Too Low (<60 mph for normal swing):**
- Camera might be too far away
- Lost tracking during downswing
- Check that club is visible throughout swing

### Tempo Seems Wrong

- Make sure full swing is captured
- Check that backswing starts in frame
- Ensure you complete follow-through

## Coming Next: Phase 2B+

**Next features in development:**
- 📹 Camera calibration system (accurate measurements)
- 🎯 Manual club head selection
- 🧍 Body pose detection (hip/shoulder rotation)
- 📊 Swing path visualization
- 💾 Historical swing comparison
- ⚙️ Settings and preferences

## Technical Notes

**Current Limitations:**
- Accuracy: ±10-15 mph without calibration
- Frame rate: Limited to video recording rate (~30-60fps)
- Lighting dependent: Best results in good light
- Single-color tracking: Complex backgrounds may confuse tracker

**Why This Is Still Useful:**
- Great for **relative** comparisons (comparing your swings)
- Identifies tempo issues
- Tracks improvement over time
- Costs $0 vs $20,000 for TrackMan

## Need Help?

Check the logs if analysis fails:
- In Android Studio: Logcat → filter by "SwingAnalyzer" or "ColorTracker"
- Look for error messages about tracking failures

Common log messages:
- "Extracted X frames" - Should be 20-100+ frames for typical swing
- "Tracked X points" - Should be close to number of frames
- "Max speed: X m/s = Y mph" - Your club head speed calculation

Report issues with:
- Description of problem
- Screenshot of analysis results
- Video lighting conditions
- Camera distance/setup
