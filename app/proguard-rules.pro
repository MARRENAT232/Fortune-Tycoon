# R8 / ProGuard rules for FortuneTycoon release builds (isMinifyEnabled = true).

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
-keep class com.squareup.moshi.kotlin.reflect.** { *; }

# Room database entities & DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep class com.example.data.*_Impl { *; }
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

# Firebase / Firestore / Credential Manager / Google Sign-In
-keepattributes *Annotation*
-keep class com.example.data.CloudSave* { *; }
-keep class com.google.firebase.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.firebase.**
-dontwarn androidx.credentials.**


