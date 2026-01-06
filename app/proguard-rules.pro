# ProGuard rules for Posture Guard

# Keep Compose runtime
-keep class androidx.compose.** { *; }
-keep interface androidx.compose.** { *; }
-dontwarn androidx.compose.**

# Keep DataStore
-keep class androidx.datastore.** { *; }
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Keep Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Keep service classes
-keep class * extends android.app.Service
-keep class com.prashantsachan.postureguard.PostureService { *; }
-keep class androidx.core.app.NotificationCompat { *; }

# Keep Parcelable
-keep class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# Keep sensor listener
-keep class * implements android.hardware.SensorEventListener {
    public <methods>;
}

# Keep Navigation
-keep class androidx.navigation.** { *; }
-dontwarn androidx.navigation.**

# Keep Material3
-keep class androidx.compose.material3.** { *; }

# Keep WorkManager (if used)
-keep class androidx.work.** { *; }
-keepclassmembers class androidx.work.impl.** { *; }
-dontwarn androidx.work.**

# Keep attributes for debugging
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*

# Remove logging in release
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}
