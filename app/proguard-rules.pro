# Add project specific ProGuard rules here.
# Enable isMinifyEnabled = true in release buildType after testing a signed release APK/AAB.

# Strip verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

# Preserve line numbers for crash reports while hiding original source filenames
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep @Keep annotated classes and members
-keep @androidx.annotation.Keep class * { *; }

# Moshi & generated adapters
-keepclasseswithmembers class * {
    @com.squareup.moshi.* <methods>;
}
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class **JsonAdapter { *; }
-keep class com.example.utils.Backup* { *; }
-keep class com.example.utils.FullBackupPayload { *; }

# Room database entities & DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Retrofit / OkHttp / Coroutines
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**

# Firebase / Firestore / Credential Manager
-keepattributes *Annotation*
-keep class com.example.data.CloudSave* { *; }
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

