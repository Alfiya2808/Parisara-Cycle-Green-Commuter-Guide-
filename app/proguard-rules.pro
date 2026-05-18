# Project-specific ProGuard rules.
-keep class com.parisara.cycle.domain.model.** { *; }
-keep class com.parisara.cycle.data.local.entity.** { *; }
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.PropertyName <methods>;
}
-keepattributes Signature
-keepattributes *Annotation*
