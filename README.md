# JoyIT — Liquid Glass & Neumorphic Media Player

**JoyIT** is an offline-first Android audio & video player built with **Kotlin**, **Jetpack Compose**, and **Media3 (ExoPlayer)**, featuring a dual visual design system (**Liquid Glass** & **Solid Neumorph**) across Light and Dark modes, multi-accent themes, real-time audio DSP, and built-in media tools.

---

## Features

### Dual UI System & Themes
- **Design Styles:** Switch seamlessly between **Liquid Glass** (AGSL refraction blur, specular rims, frosted overlays) and **Solid Neumorph** (tactile raised & concave inset surfaces) in both Light and Dark modes.
- **Multi-Accent Presets:** Live customizable color presets with dynamic artwork tinting on Now Playing.
- **Interactive Shell:** Smooth animated gesture-draggable bottom navigation lens, expandable mini player, and interactive pull-cord theme switcher.

### Audio & Now Playing
- **Now Playing Stage:** Circular artwork & vinyl disc visualizer mode with live FFT spectrum bars and circular progress ring.
- **Audio Mode (Real-Time DSP):** Built-in **Slowed + Reverb**, **Lo-fi Chill**, **Deep Slowed**, **Hall Reverb**, **Sped Up**, and **Custom** presets with vinyl pitch lock, hall reverb, warmth filter, and direct audio export.
- **Equalizer & Live Spectrum:** Multi-band parametric equalizer with presets, live audio frequency sync, bass boost, and virtualizer/surround controls.
- **Voice & Boost:** Voice clarity enhancer, night mode compressor, stereo widening, deep bass, and up to `+200%` sound boost.
- **Offline Lyrics Studio:** Auto-discovers `.lrc` / `.txt` lyrics, supports **Tap-to-Sync** timestamp stamping, offset nudging (`±0.5s`), and inline lyrics editing.

### Video Player
- **Gesture & System Controls:** Swipe brightness/volume controls, seek gestures, screen lock overlay, orientation/rotation lock, playback speed (`0.5x` – `2.0x`), aspect ratio/fit modes, and **Picture-in-Picture (PiP)**.
- **Subtitles:** Embedded track selector, device-wide `.srt` / `.vtt` / `.ass` / `.ttml` / `.lrc` scanner, system file picker, and live subtitle style customization (color, size, background, position).
- **Audio Handoff:** Switch any video directly to **Play as audio** with background playback.

### Library, Conversion & File Management
- **Media Library:** Home dashboard with playback history, Audio & Video tabs, folder/album browsing, playlists, favorites, and search.
- **Video-to-Audio Converter:** Convert videos or export Audio Modes directly to device storage (`Music/JoyIT/Audios`) using Media3 Transformer & MP3 encoding (`jump3r`).
- **File Tools & Safety:** Copy / Move, Rename, File Info inspector, Sleep Timer (presets, custom duration, end-of-track), and Recycle Bin support.
- **External Opening:** Open local audio and video files directly from any Android file manager.

---

## Tech Stack

- **Language:** Kotlin (JVM 11)
- **UI:** Jetpack Compose, Material 3, AGSL RuntimeShader (`API 33+`), Coil (`coil-compose`, `coil-video`)
- **Media & Audio:** AndroidX Media3 (`exoplayer`, `session`, `ui`, `common`, `transformer`), Jellyfin FFmpeg Decoder, Android `Equalizer` / `Visualizer` DSP, `jump3r` (MP3 encoder)
- **Architecture & DI:** MVVM + Unidirectional StateFlow, Hilt (`hilt-android`, `hilt-navigation-compose`)
- **Storage:** Room Database (with schema export & migrations), Jetpack DataStore Preferences, Android MediaStore
- **Build Config:** `minSdk = 26` · `targetSdk = 36` · `compileSdk = 37`

---

## Project Structure

```text
app/src/main/java/com/example/joyit/
├── core/
│   ├── designsystem/       # Themes, colors, shapes, Glass & Neumorph components
│   ├── image/              # Audio artwork & thumbnail loaders
│   └── util/               # Time, size & context helpers
├── data/
│   ├── local/              # Room database, DAOs, entities & DataStore prefs
│   ├── lyrics/             # Offline lyrics parser & LRC repository
│   ├── repository/         # MediaStore scanner, favorites, playlists & file ops
│   └── subtitle/           # Device subtitle file scanner
├── domain/                 # Media models, repository interfaces & preferences
├── feature/
│   ├── albums/             # Album & folder detail screens
│   ├── audio/              # Audio library & playlists
│   ├── convert/            # Video-to-audio export & status overlay
│   ├── equalizer/          # Spectrum equalizer & DSP UI
│   ├── files/              # Media actions host, sheets, rename/move/delete
│   ├── home/               # Home screen, onboarding & recent playback
│   ├── nowplaying/         # Now Playing stage, Audio Mode panel & Lyrics studio
│   ├── player/             # Video player, gestures, menus, panels & Voice Boost
│   ├── recyclebin/         # Soft-delete & restore screen
│   ├── settings/           # Appearance, theme & app preferences
│   └── video/              # Video library & playlists
├── navigation/             # JoyRoutes & JoyNavHost
└── service/
    ├── convert/            # Foreground conversion service & MP3 pipeline
    └── playback/           # MediaSession PlaybackService, Vibe, EQ & Sleep Timer