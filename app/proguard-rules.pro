# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Optimization passes for high-refresh 90Hz/120Hz frame delivery
-optimizationpasses 5
-allowaccessmodification

# Keep Room entities & DAO implementations intact
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keepclassmembers class * {
    @androidx.room.* <fields>;
    @androidx.room.* <methods>;
}

# Keep data backup & JSON serialization models
-keep class com.example.data.model.** { *; }
-keep class com.example.service.FocusServiceState { *; }

# Strip verbose debug logging in optimized builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
