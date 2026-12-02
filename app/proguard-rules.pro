# Study Bridz ProGuard / R8 Rules
# Preserve stack trace line numbers safely
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve @Keep annotations
-keep class androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Preserve Study Bridz data models & Firebase Firestore POJO reflection
-keep class com.example.model.** { *; }
-keepclassmembers class com.example.model.** {
    public <init>(...);
    *;
}
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Preserve BuildConfig fields (including Secrets Gradle Plugin properties)
-keep class com.example.BuildConfig { *; }

# Firebase & Google Play Services safety
-dontwarn com.google.firebase.**
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <methods>;
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.Exclude <methods>;
    @com.google.firebase.firestore.Exclude <fields>;
    @com.google.firebase.firestore.DocumentId <fields>;
}

# OkHttp & Kotlin Coroutines
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
