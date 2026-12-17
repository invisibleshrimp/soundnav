# Soundnav release R8 / ProGuard rules

-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, Exception
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations
-keepattributes AnnotationDefault

# Application entry points
-keep class se.soundnav.app.SoundnavApplication { *; }
-keep class se.soundnav.app.ui.main.MainActivity { *; }
-keep class se.soundnav.app.playback.SoundnavMusicService { *; }
-keep class se.soundnav.app.playback.SoundnavCastOptionsProvider { *; }

# Kotlin Metadata / coroutines
-keep class kotlin.Metadata { *; }
-dontwarn kotlinx.coroutines.**

# Kotlinx Serialization (Retrofit JSON models)
-keepattributes *Annotation*
-keepclassmembers @kotlinx.serialization.Serializable class ** {
    *** Companion;
}
-keepclasseswithmembers class **$$serializer {
    *** INSTANCE;
}
-keep @kotlinx.serialization.Serializable class se.soundnav.app.** { *; }
-dontwarn kotlinx.serialization.**

# Retrofit
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
-keep,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# OkHttp / Okio (transitively used)
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }

# Media3 / ExoPlayer / Cast (libraries also ship consumer rules)
-dontwarn androidx.media3.**
-keep class androidx.media3.** { *; }
-dontwarn com.google.android.gms.cast.**
-keep class com.google.android.gms.cast.** { *; }
-dontwarn androidx.mediarouter.**
-keep class androidx.mediarouter.** { *; }

# Security crypto / Tink
-dontwarn com.google.crypto.tink.**
-keep class com.google.crypto.tink.** { *; }

# Coil
-dontwarn coil.**
