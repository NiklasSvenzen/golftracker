# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in your Android SDK installation.

# Keep MediaPipe classes
-keep class com.google.mediapipe.** { *; }

# Keep OpenCV classes
-keep class org.opencv.** { *; }

# Keep CameraX classes
-keep class androidx.camera.** { *; }
