# SmartSense ProGuard / R8 Rules

# Keep MediaPipe Tasks Vision & Protobuf classes
-keep class com.google.mediapipe.** { *; }
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.mediapipe.**
-dontwarn com.google.protobuf.**
-dontwarn org.checkerframework.**
-dontwarn com.google.errorprone.**
-dontwarn javax.annotation.**

# Keep CameraX
-keep class androidx.camera.** { *; }

# Keep MediaSession / MediaButtonReceiver
-keep class androidx.media.session.** { *; }
-keep class android.support.v4.media.** { *; }

# Keep SmartSense AccessibilityService & ForegroundService
-keep class com.smartsense.handsfree.service.** { *; }

# Keep DataStore protobuf / preferences
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Keep Kotlin enums used in settings serialization
-keepclassmembers enum com.smartsense.handsfree.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
