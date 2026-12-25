# Keep Firestore and Parcelable domain models & enum constants for R8 release builds
-keepattributes Signature,*Annotation*
-keep class com.dealblink.shared.core.data.model.** { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}

# Strip accidental verbose/debug/info log calls in minified release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
