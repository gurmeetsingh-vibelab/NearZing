-keepattributes Signature,*Annotation*
-keep class com.dealblink.shared.core.data.model.** { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}

