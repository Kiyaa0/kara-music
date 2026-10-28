# ==============================================================================
# Kana Music - R8 / ProGuard Rules
# Optimized for minimum APK size without breaking Media3, Compose
# ==============================================================================

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# --- Kotlin Coroutines ---
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}

# --- AndroidX Media3 (ExoPlayer & MediaSessionService) ---
-keep class androidx.media3.session.** { *; }
-keep interface androidx.media3.session.** { *; }
-keep class androidx.media3.exoplayer.** { *; }
-keep interface androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.common.** { *; }
-keep interface androidx.media3.common.** { *; }

# --- Keep PlaybackService & Audiophile Engines ---
-keep class com.kana.playback.PlaybackService { *; }
-keep class com.kana.audio.** { *; }

# --- Keep Data Models & Lyrics Parser ---
-keep class com.kana.library.Song { *; }
-keep class com.kana.library.Album { *; }
-keep class com.kana.library.CustomPlaylist { *; }
-keep class com.kana.lyrics.** { *; }
-keep class com.kana.settings.** { *; }

# --- Jetpack Compose ---
-keep class androidx.compose.runtime.** { *; }

# --- Suppress innocuous warnings ---
-dontwarn androidx.media3.**
-dontwarn com.google.common.**
