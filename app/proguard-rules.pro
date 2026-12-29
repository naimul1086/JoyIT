# Media3 loads FFmpeg extension renderers via reflection
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keep class org.jellyfin.media3.ffmpeg.** { *; }

# Keep Jump3r MP3 converter intact
-keep class de.sciss.jump3r.** { *; }
-dontwarn de.sciss.jump3r.**
-dontwarn org.jellyfin.media3.ffmpeg.**