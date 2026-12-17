<p align="center">
  <img src="app/src/main/ic_launcher-playstore.png" alt="JoyIT App Icon" width="120" height="120" />
</p>

<h1 align="center">JoyIT</h1>

<p align="center">
  <strong>PLAY &nbsp;•&nbsp; WATCH &nbsp;•&nbsp; ENJOY</strong><br />
  An offline-first Android audio &amp; video player with a triple UI design system, real-time audio DSP, offline lyrics studio, and built-in media conversion tools.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Version-2.1.0-7C4DFF?style=flat-square" alt="Version 2.1.0" />
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026--36)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Media3-1.11.1-FF6D00?style=flat-square" alt="Media3" />
  <img src="https://img.shields.io/badge/Offline--First-No%20Internet%20Permission-111111?style=flat-square" alt="Offline-First" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square" alt="License: GPL-3.0" /></a>
</p>

---

## Table of Contents

- [Overview](#overview)
- [What's New in v2.1.0](#whats-new-in-v210)
- [Features](#features)
    - [Triple UI Design System & Theming](#triple-ui-design-system--theming)
    - [Navigation & Interactive Shell](#navigation--interactive-shell)
    - [Home Screen (Video Hub)](#home-screen-video-hub)
    - [Albums (Video Folders & Playlists)](#albums-video-folders--playlists)
    - [Audio Library](#audio-library)
    - [Now Playing Stage](#now-playing-stage)
    - [Real-Time Audio DSP & Sound Engine](#real-time-audio-dsp--sound-engine)
    - [Offline Lyrics Studio](#offline-lyrics-studio)
    - [Video Player](#video-player)
    - [Subtitles](#subtitles)
    - [Video-to-Audio Converter & Mode Export](#video-to-audio-converter--mode-export)
    - [File Management, Playlists & Recycle Bin](#file-management-playlists--recycle-bin)
    - [Sleep Timer](#sleep-timer)
    - [Playback Service & Artwork Pipeline](#playback-service--artwork-pipeline)
    - [Settings Hub](#settings-hub)
- [Tech Stack & Dependencies](#tech-stack--dependencies)
- [Architecture & Persistence](#architecture--persistence)
- [Project Structure](#project-structure)
- [Permissions & Privacy](#permissions--privacy)
- [Getting Started](#getting-started)
- [Credits & Author](#credits--author)
- [License](#license)

---

## Overview

**JoyIT** (`com.example.joyit`) is a modern, 100% offline Android media player built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Hilt**, **Room**, and **AndroidX Media3 (ExoPlayer)** with bundled **Jellyfin FFmpeg** decoding.

It unites a full-featured local video player and an audiophile-friendly music player under **three switchable visual languages** (**Liquid Glass**, **Solid Neumorph**, and **Nothing UI**), complete with independent Light/Dark palettes, 15 font presets, real-time Audio Mode & Voice Boost DSP processors, a multi-band equalizer with live FFT spectrum, an offline `.lrc` lyrics studio, and an on-device MP3/M4A exporter — all with **zero `INTERNET` permission** declared in the app manifest.

---

## What's New in v2.1.0

- **Nothing UI & Dot-Matrix Typography:** Added the minimalist monochrome **Nothing UI** visual style along with real dot-matrix Google Fonts (**Doto**, **DotGothic16**, and **Codystar**). In Nothing UI, `Doto` automatically applies across all text styles (including video and audio titles) with boosted body weights for readability, while keeping your selected dot preset when chosen.
- **Redesigned Home Screen:** Added a 3-tile overview strip (**Videos**, **Folders**, **Audio** with one-tap tab navigation), smart filter chips (**All**, **Recent**, **HD+**, and top 5 quick folders), a streamlined compact **Continue** carousel with remaining-time badges (removing the oversized hero card), `NEW` badges for videos added within 24 hours, and an audio-only device empty state with a direct shortcut to Audio.
- **Redesigned Audio Screen & Search Bars:** Introduced a sleek sliding 4-tab strip (**Songs**, **Albums**, **Favorites**, **Playlists**), tab-aware search bars rebuilt cleanly across all three UI styles with focus-accented borders and single-line ellipsized placeholders, symmetrical **Play all** / **Shuffle** controls on Songs, inline custom album creation + sorting on Albums, playlist search filtering, and improved **Liquid Glass Dark Mode** contrast for song and video rows.
- **Album & Folder Cover Fallbacks:** Upgraded `AudioArtworkLoader` and `MediaThumbnail` with multi-candidate fallback scanning for audio albums (including up to 40 fallback tracks in Album Detail) and video folders, audio-artwork fallback for audio-only video containers, bitmap validation, frame-0 fallback for sub-1-second clips, and a bounded 60-second miss cache.
- **Universal Notifications & Playback:** Replaced OEM-specific wording with a universal **Notifications & Playback** settings page and updated notification channel metadata for all Android devices.
- **Three Now Playing Layouts:** Switch between **Classic Stage**, **3D CoverFlow**, and **Poster & Queue** directly from Settings.

---

## Features

### Triple UI Design System & Theming

- **Three Visual Styles (`JoyUiStyle`):**
    - **Liquid Glass:** Frosted translucent surfaces, specular rims, directional sheen brushes, and AGSL `RuntimeShader` / `RenderEffect` refraction styling on Android 13+ (API 33+).
    - **Solid Neumorph** *(default)*: Tactile elevated matte surfaces with directional light/dark shadows.
    - **Nothing UI:** Minimalist monochrome dot-matrix grid, crisp `1.dp` hairline borders, and `// UPPERCASE` section headers.
- **Theme Modes (`ThemeMode`):** **Light**, **Dark**, and **System** *(default)*, plus an interactive pull-cord theme switcher (`ThemePullBulb`).
- **25 Color Presets (`JoyColorPreset`):** Configure **Light** and **Dark** background surfaces **independently** from button/accent colors, with one-tap style-aware reset (`Nothing Red` for Nothing UI, `Coral Studio` for Solid Neumorph, `Purple` for Liquid Glass).
    - *Full list:* `Nothing Red`, `Coral Studio`, `Electric Blue`, `Lavender`, `Purple`, `Periwinkle`, `Ocean Blue`, `Sky Cyan`, `Mint`, `Tangerine`, `Peach`, `Rose`, `Ruby Red`, `Gold`, `Pure B&W`, `Warm Cream`, `Cloud`, `Soft Sage`, `Obsidian`, `Midnight`, `Deep Pine`, `Magenta`, `Copper`, `Teal`, `Nordic`.
- **15 Font Presets (`JoyFontPreset`):** Powered by **System Default** plus 14 downloadable Google Fonts fetched lazily via Google Play Services (`com.google.android.gms.fonts`), complete with a **Live Preview** in Settings:
    - *Dot-matrix:* `Doto (Nothing Dot)`, `DotGothic16`, `Codystar`
    - *Sans / Display / Mono:* `System Default`, `Inter`, `Roboto`, `Poppins`, `Montserrat`, `Nunito`, `Lato`, `Outfit`, `Manrope`, `Space Grotesk`, `DM Sans`, `Space Mono`
    - When **Nothing UI** is active with a non-dot preset selected, typography automatically switches to `Doto` across every `JoyTypography` slot with heavier `Medium`/`SemiBold` weights on body text for crisp small-label legibility.

### Navigation & Interactive Shell

- **Launch & Onboarding:** Smooth handoff from `androidx.core:core-splashscreen` into an animated Compose splash screen, followed by a first-run 2-step onboarding overlay highlighting gestures, DSP/lyrics, and customization (skippable anytime).
- **Edge-to-Edge Shell:** Full edge-to-edge rendering with a 4-tab bottom navigation bar (**Home**, **Albums**, **Audio**, **Settings**) featuring a gesture-draggable lens indicator and per-tab state preservation (`saveState` / `restoreState` / `launchSingleTop`).
- **Persistent Mini Player:** Expandable floating mini player styled for Glass, Neumorph, and Nothing UI that tracks active audio and audio-mode video playback.
- **External "Open With" Support:** Launches directly from any Android file manager via `ACTION_VIEW` for `content://` and `file://` URIs matching `video/*`, `audio/*`, `application/ogg`, and `application/x-ogg`.

### Home Screen (Video Hub)

- **Overview Strip:** Three quick-stats tiles (**Videos**, **Folders**, **Audio**) that jump straight to the Albums or Audio tabs.
- **Continue Watching Carousel:** Compact horizontal carousel with remaining-time labels and progress bars. A video appears as resumable once watched past **5 seconds** (or **10%** for videos under 50 seconds) and clears automatically at **95%** completion.
- **Smart Filter Chips:** Filter instantaneously by **All**, **Recent** (last 7 days), **HD+** (Full HD 1080p and above), or your top **5** folders — automatically reverting to **All** if an active filter becomes empty.
- **Library Browsing:** Videos grouped chronologically by month with resolution badges, `NEW` badges for clips added in the last 24 hours, real-time search, **Grid / List** toggle, and sorting by **Name**, **Date added**, **Duration**, or **Size** (ascending/descending).
- **Audio-Only State:** Devices with audio files and zero videos show a dedicated card with an **Open Audio** shortcut instead of a blank screen.

### Albums (Video Folders & Playlists)

- **Three Sub-Tabs:** **Folders**, **Playlists**, and **Favorites**.
- **Folder Management:** Browse every device video folder, open the dedicated `FolderDetailScreen`, and create, rename, or delete custom folders.
- **Fallback Thumbnails:** Folder cards iterate through fallback video URIs and allow audio-artwork fallback for audio-only video containers.
- **Video Playlists:** Create, rename, delete, and play dedicated video playlists stored separately from audio playlists.

### Audio Library

- **Four Sub-Tabs:** Smooth sliding `AudioTabStrip` switching between **Songs**, **Albums**, **Favorites**, and **Playlists**.
- **Tab-Aware Search:** Rebuilt pill/hairline search bar with contextual placeholders and live filtering across songs, albums, favorites, and playlists.
- **Quick Controls:**
    - **Songs:** Symmetrical **Play all** and **Shuffle** buttons, section counter, and sort menu (`Name`, `Date added`, `Duration`, `Size`).
    - **Albums:** Inline **New** button to create custom audio albums alongside the sort menu, plus a rich `AlbumDetailScreen` displaying album artwork (with up to 40 fallback cover candidates) and track list.
    - **Favorites:** Inline **Shuffle** action and quick favorite management.
    - **Playlists:** Create, rename, delete, search, and open dedicated audio playlists.

### Now Playing Stage

- **Three Switchable Layouts (`NowPlayingArtworkStyle`):**
    1. **Classic Stage** *(default)* — Vinyl-style artwork disc with circular progress ring and centered transport controls.
    2. **3D CoverFlow** — Fanned 3D album cards powered by `HorizontalPager` with a floating action dock.
    3. **Poster & Queue** — Top player card paired with an inline queue and hero poster.
- **Dynamic Atmosphere:** Smoothly animates background tinting extracted from the active track's artwork (`ArtworkTint`) alongside 28-band animated equalizer/FFT spectrum bars.
- **Controls & Gestures:** Swipe down to dismiss, shuffle/repeat/favorite controls, quick-tool pills (**Voice & Boost**, **Lyrics / Show Cover**), and a bottom dock for **Queue**, **Mode** (Audio Mode), **EQ**, **Sleep Timer**, and a one-tap **Video** return button whenever playing a video in audio mode.

### Real-Time Audio DSP & Sound Engine

#### Audio Mode (`AudioVibeManager` — `LofiReverbAudioProcessor`)

Applies real-time speed (`0.60x` – `1.40x` in Custom mode), vinyl pitch lock, hall reverb, and warmth filtering, persisted across sessions and exportable directly to MP3/M4A:

| Preset | Speed | Pitch Lock | Reverb | Warmth |
| :--- | :---: | :---: | :---: | :---: |
| **Normal** | `1.00x` | On | `0%` | `0%` |
| **Slowed + Reverb** | `0.85x` | On | `62%` | `24%` |
| **Lo-fi Chill** | `0.88x` | On | `42%` | `72%` |
| **Deep Slowed** | `0.77x` | On | `78%` | `40%` |
| **Hall Reverb** | `1.00x` | On | `66%` | `16%` |
| **Sped Up** | `1.16x` | On | `14%` | `0%` |
| **Custom** *(default)* | `0.85x` | On | `50%` | `30%` |

#### Voice & Boost (`VoiceBoostManager`)

Custom `BaseAudioProcessor` supporting dialogue enhancement, dynamic night-mode compression, sound clarity, stereo widening, bass boost, and up to **+200%** volume boost:

| Preset | Voice Clarity | Night Mode | Sound Clarity | Stereo Width | Bass Boost | Sound Boost |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **Off** | Off | Off | `0%` | `0%` | `0%` | `+0%` |
| **Clear Voice** | On | Off | `35%` | `15%` | `0%` | `+50%` |
| **HD Stereo** | Off | Off | `70%` | `72%` | `25%` | `+30%` |
| **Cinema Wide** | On | Off | `45%` | `85%` | `55%` | `+60%` |
| **Night** | On | On | `25%` | `20%` | `0%` | `+40%` |
| **Max Loud** | On | Off | `50%` | `45%` | `20%` | `+200%` |
| **Custom** | Manual | Manual | `0–100%` | `0–100%` | `0–100%` | `+0–200%` |

#### Equalizer & Live Spectrum (`EqualizerManager`)

- Connects to Android's native `Equalizer` (millibel precision), `BassBoost` (`0–1000`), and `Virtualizer` (`0–1000`) tied to the active audio session.
- Supports all device-provided presets plus custom manual band curves persisted automatically.
- Gracefully checks hardware/OS effect support and surfaces plain-language notices if an effect is unavailable on a device.
- Optional **28-band live FFT spectrum** via Android's `Visualizer` API (enabled when audio permission is granted).

### Offline Lyrics Studio

- **Automatic Resolution Priority (`OfflineLyricsRepository`):**
    1. Custom saved lyrics stored internally per track.
    2. Sibling `.lrc` file beside the audio file.
    3. Embedded tags: **ID3v2** (`USLT` & `SYLT`) for `MP3` / `WAV`, **MP4** atoms for `M4A` / `MP4` / `AAC` / `ALAC`, **FLAC** blocks, and **Vorbis comments** for `OGG` / `OPUS`.
    4. Device-wide `MediaStore` `.lrc` title match.
    5. `MediaMetadataRetriever` fallback.
- **Import & Editing:** Built-in device lyrics scanner (with best-match ranking) and system file picker supporting `.lrc`, `.srt`, `.vtt`, `.ass`, `.ssa`, and `.txt`, plus an inline **Paste / Edit** dialog.
- **Tap-to-Sync & Timing:** Stamp timestamps live line-by-line on plain-text lyrics (saved as UTF-8 `.lrc`), nudge sync offset in **`±0.5s`** steps (persisted per track, tap badge to reset), re-sync anytime, or reset custom lyrics with one tap.

### Video Player

- **Touch Gestures:**

  | Gesture | Action |
    | :--- | :--- |
  | **Single tap** | Show / hide player controls (or toggle unlock button when locked) |
  | **Double tap (left / center / right)** | Seek `-10s` / Play–Pause / Seek `+10s` |
  | **Long press & hold** | Temporary `2.0x` playback speed boost (releases back to previous speed) |
  | **Vertical drag (left / right half)** | Adjust screen brightness / Adjust media volume |
  | **Horizontal drag** | Scrub seek position (committed cleanly on finger lift) |

- **Playback & Display Controls:**
    - **Playback Speed:** `0.5x`, `0.75x`, `1x`, `1.25x`, `1.5x`, `1.75x`, `2x` — remembered **per video**.
    - **Screen Fit:** `Fit`, `Crop to fill`, and `Stretch`.
    - **Rotation Lock Cycle:** `Auto rotate` (sensor-based even when system auto-rotate is off), `Landscape locked`, and `Portrait locked`.
    - **Screen Lock:** Locks all gestures behind a tap-to-reveal unlock control.
    - **Picture-in-Picture (PiP):** Native Android PiP support declared on `MainActivity`.
    - **Video Queue Panel:** View up-next videos, jump to any item, remove entries, and toggle shuffle/repeat.
    - **Tracks, DSP & Actions:** Multi-audio track selector, **Voice & Boost**, **Equalizer**, **Sleep Timer**, **Play as audio** (seamless handoff to background playback), **Convert to audio**, **Copy / Move**, **Video info**, and **Delete**.
    - **Decoding & Focus:** Uses `DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON` with Jellyfin FFmpeg software decoding fallback, `SeekParameters.CLOSEST_SYNC`, audio focus handling, and automatic pause when headphones disconnect (`handleAudioBecomingNoisy`).

### Subtitles

- **Sources (`DeviceSubtitleScanner`):** Switch embedded subtitle tracks, scan the device automatically with title-token **best-match** ranking, or pick any file via the system file picker.
- **Supported Formats:** `.srt`, `.vtt`, `.ass`, `.ssa`, `.ttml`, `.xml`, `.dfxp`, `.sbv`, `.lrc`.
- **Live-Previewed Styling (`SubtitlePrefs`):**
    - **Size:** `S`, `M` *(default)*, `L`, `XL`
    - **Color:** `Theme` *(default)*, `White`, `Yellow`, `Cyan`, `Purple`, `Rose`, `Mint`, `Gray`
    - **Background:** `None`, `Outline` *(default)*, `Box`
    - **Position:** `Low`, `Normal` *(default)*, `High`

### Video-to-Audio Converter & Mode Export

- **Capabilities (`AudioConverter` & `ConvertService`):** Extract audio from videos or export any song/video with its active **Audio Mode** DSP mix (speed, pitch, reverb, warmth) baked in. Runs in a dedicated foreground service (`dataSync`) with a live, cancellable status overlay.
- **Output Location & Limit:** Saved via `MediaStore` to `Music/JoyIT/Audios` (supports source files up to **1 GB**).
- **Export Formats (`AudioExportFormat`):**
    - **MP3** *(default)* — `128 kbps`, `192 kbps` *(default)*, or `320 kbps` via a `jump3r` PCM encoding pipeline (`Mp3ExportPipeline`), with `Id3TagWriter` embedding **ID3v2.3** UTF-16 `TIT2` (title), `TPE1` (artist), `TALB` (album), and JPEG `APIC` cover art.
    - **M4A** — Fast AAC export powered by **Media3 Transformer**.

### File Management, Playlists & Recycle Bin

- **Media Actions (`MediaActionsHost` & `MediaFileManager`):** Supports both single-item action sheets and multi-select batch operations (with Select All):
    - **Play**, **Convert to audio** (videos), **Save as mode (Lo-fi / Slowed)**, **Add / Remove favorite**, **Add / Remove from playlist**, **Copy / Move** (including creating new destination folders), **Share**, **Rename**, **Delete**, and **File details**.
- **Custom Folders & Albums:** Create, rename, and delete custom video folders and audio albums; rename device video folders and audio albums.
- **Recycle Bin (`RecycleBinScreen`):** On **Android 11+ (API 30+)**, deleted videos and songs move to Android's trash for **30 days** with per-item days-remaining badges, multi-select **Restore** / **Delete forever**, and **Empty bin**. On Android 8–10, deletions are performed permanently with confirmation.

### Sleep Timer

- **Modes (`SleepTimerManager`):** Quick presets (**Off**, **15 min**, **30 min**, **45 min**, **60 min**), custom stepper duration (**1–240 min**), and **End of song / video**.
- **Unified Binding:** Works seamlessly across both the background audio `MediaSession` and the foreground video player.
- **5-Second Warning (`SleepTimerReminderHost`):** Displays an animated countdown banner during the final 5 seconds before pausing with a one-tap **Off** button to keep playing.

### Playback Service & Artwork Pipeline

- **`PlaybackService`:** Exported `MediaSessionService` & `MediaBrowserService` (`foregroundServiceType="mediaPlayback"`) paired with `MediaButtonReceiver` for universal Android media notifications (`joyit_playback`), lock-screen controls, and headset/Bluetooth buttons. Chains `AudioVibeManager.processor` and `VoiceBoostManager.processor` inside `DefaultAudioSink`, handles audio focus, local wake lock, noisy-audio pause, decoder fallback, and Jellyfin FFmpeg extension renderers.
- **`AudioArtworkLoader` & `MediaThumbnail`:** Resolves artwork in order — saved converted cover → Android 10+ `ContentResolver.loadThumbnail` → embedded metadata picture → `MediaStore` album art URI (deduplicated across fallback scans) → video frame — validates decoded bitmaps, caches misses for **60 seconds** (capped at **600 entries**), and falls back to frame `0` when extracting thumbnails from sub-1-second videos.

### Settings Hub

- **Appearance:** UI Style, Theme Mode, Colors & Accents (independent Light/Dark surfaces & accents + reset), Fonts (15 presets with live preview), and Now Playing Layout (3 styles).
- **Library:** Default sort field, sort order (ascending/descending), and Grid/List layout for videos and folders.
- **Notifications & Playback:** Live playback/session status, lock screen & background playback status, and device setup shortcuts.
- **Recycle bin:** Restore or permanently erase trashed media.
- **About:** Player info (version, stack, capabilities), Team info (**Team Code & Gears** & inspirers), and Creator profile.

---

## Tech Stack & Dependencies

| Category | Technology / Library | Version |
| :--- | :--- | :--- |
| **Language** | Kotlin (JVM target `11`, Gradle daemon JDK `21`) | `2.4.21` |
| **Build Tools** | Android Gradle Plugin (AGP) / Gradle / KSP | `9.1.1` / `9.3.1` / `2.3.12` |
| **SDK Targets** | `minSdk` / `targetSdk` / `compileSdk` | `26` / `36` / `37` |
| **UI** | Jetpack Compose BOM, Material 3, Material Icons Extended, Google Fonts (`ui-text-google-fonts`) | `2026.09.00` |
| **Navigation & Lifecycle** | Navigation Compose / Lifecycle Runtime & ViewModel Compose / Activity Compose | `2.10.2` / `2.11.0` / `1.13.0` |
| **Splash & Core** | AndroidX Core KTX / Core SplashScreen | `1.19.1` / `1.2.0` |
| **Dependency Injection** | Hilt (`hilt-android`, KSP compiler) / Hilt Navigation Compose | `2.60.1` / `1.4.0` |
| **Media & Playback** | AndroidX Media3 (`exoplayer`, `session`, `ui`, `common`, `transformer`) | `1.11.1` |
| **Audio Decoding & Encoding** | Jellyfin Media3 FFmpeg Decoder / `jump3r` (MP3 encoder) | `1.9.0+1` / `1.0.5` |
| **Image Loading** | Coil (`coil-compose`, `coil-video`) | `2.7.0` |
| **Persistence** | Room (`runtime`, `ktx`, KSP) / Jetpack DataStore Preferences | `2.8.5` / `1.3.0` |
| **Async & Serialization** | Kotlinx Coroutines Android / Kotlinx Serialization JSON / Guava Android | `1.11.0` / `1.13.0` / `33.8.0-android` |
| **Testing** | JUnit 4 / AndroidX JUnit / Espresso Core / Compose UI Test | `4.13.2` / `1.3.0` / `3.7.0` |

---

## Architecture & Persistence

JoyIT follows a single-module **MVVM** architecture with **unidirectional `StateFlow`**, clean layer separation (`core`, `data`, `di`, `domain`, `feature`, `service`), and constructor injection via **Hilt**:

- **Room Database (`JoyDatabase`, version `2`, `exportSchema = true`):**
    - **Entities:** `MediaHistoryEntity`, `PlaybackPositionEntity`, `FavoriteEntity`, `PlaylistEntity`, `PlaylistItemEntity`.
    - **DAOs:** `HistoryDao`, `PlaybackPositionDao`, `FavoriteDao`, `PlaylistDao`.
    - **Migrations:** Exported under `app/schemas/` with `MIGRATION_1_2` adding `type TEXT NOT NULL DEFAULT 'AUDIO'` to `playlists` to separate audio and video playlists. Destructive migration is intentionally disabled so user data is never wiped silently.
- **Jetpack DataStore Preferences (`PreferencesRepositoryImpl`):** Stores UI style, theme mode, font preset, Now Playing layout, independent Light/Dark theme & accent presets, library/album/audio sort & grid preferences, subtitle styling, and permission-prompt state.
- **Scoped `SharedPreferences`:** Stores lightweight DSP & playback helpers (Equalizer curves, Audio Mode vibe state, Voice Boost state, per-track lyrics sync offsets, per-video playback speeds, and onboarding completion).
- **Android `MediaStore`:** Primary source of truth for scanning on-device audio, videos, folders, subtitles, `.lrc` files, trash (API 30+), and exported audio.

---

## Project Structure

```text
JoyIT/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   ├── schemas/com.example.joyit.data.local.database.JoyDatabase/
│   │   ├── 1.json
│   │   └── 2.json
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── ic_launcher-playstore.png
│       ├── java/com/example/joyit/
│       │   ├── JoyItApplication.kt
│       │   ├── MainActivity.kt
│       │   ├── MainViewModel.kt
│       │   ├── core/
│       │   │   ├── designsystem/
│       │   │   │   ├── components/   # Adaptive wrappers, artwork, thumbnails, vinyl disc, pull bulb
│       │   │   │   ├── glass/        # Liquid Glass components & AGSL RuntimeShader surfaces
│       │   │   │   ├── neumorph/     # Solid Neumorph components & shadow modifiers
│       │   │   │   ├── nothing/      # Nothing UI components & dot-matrix modifiers
│       │   │   │   └── theme/        # JoyTheme, JoyColors, JoyPurple (25 presets), JoyType (15 fonts), JoyShapes
│       │   │   ├── image/            # AudioArtworkLoader, fallback scanning & miss cache
│       │   │   ├── navigation/       # JoyApp, JoyNavHost, JoyRoutes, JoyTab
│       │   │   ├── permission/       # MediaPermissions, MediaAccessTracker, MainAccessCard
│       │   │   └── util/             # MediaSearch, TimeFormat, SizeFormat, ContextExt
│       │   ├── data/
│       │   │   ├── files/            # MediaFileManager (copy/move/rename/trash/custom folders)
│       │   │   ├── local/
│       │   │   │   ├── database/     # JoyDatabase, Migrations, DAOs & Entities
│       │   │   │   └── datastore/    # PreferencesRepositoryImpl
│       │   │   ├── lyrics/           # OfflineLyricsRepository (LRC/SRT/VTT + embedded tag parsers)
│       │   │   ├── mediastore/       # MediaStoreDataSource
│       │   │   ├── repository/       # MediaRepositoryImpl, UserDataRepositoryImpl
│       │   │   └── subtitle/         # DeviceSubtitleScanner
│       │   ├── di/                   # DatabaseModule, DataStoreModule, RepositoryModule
│       │   ├── domain/
│       │   │   ├── model/            # MediaModels, AudioAlbums, Preferences, PlaybackRules, VideoSections
│       │   │   └── repository/       # MediaRepository, PreferencesRepository, UserDataRepository
│       │   ├── feature/
│       │   │   ├── albums/           # AlbumsScreen, FolderDetailScreen & AlbumComponents
│       │   │   ├── audio/            # AudioScreen, AlbumDetailScreen, AudioComponents & NotificationGate
│       │   │   ├── equalizer/        # EqualizerPanel & EqualizerViewModel
│       │   │   ├── files/            # MediaActionsHost, MediaActionsController & dialogs
│       │   │   ├── home/             # HomeScreen, HomeFeatured, HomeComponents & LibraryControls
│       │   │   ├── nowplaying/       # NowPlayingScreen, 3 layouts, AudioModePanel, Lyrics Studio & ArtworkTint
│       │   │   ├── onboarding/       # 2-step first-run OnboardingOverlay
│       │   │   ├── player/           # VideoPlayerScreen, gestures, controls, menus, panels, queue, VoiceBoost & SleepTimer reminder
│       │   │   ├── playlists/        # Audio & Video playlist UIs, pickers & ViewModels
│       │   │   ├── recyclebin/       # RecycleBinScreen & ViewModel (API 30+ trash)
│       │   │   ├── settings/         # SettingsScreen, components & about/ (Player, Team, Creator)
│       │   │   └── splash/           # Animated Compose SplashScreen
│       │   └── service/
│       │       ├── convert/          # ConvertService, AudioConverter, Mp3ExportPipeline, Id3TagWriter & format picker
│       │       └── playback/         # PlaybackService, AudioVibeManager, VoiceBoostManager, EqualizerManager, SleepTimerManager & queue helpers
│       └── res/                      # Drawables, mipmaps, font_certs.xml, themes, colors & backup rules
├── gradle/
│   ├── gradle-daemon-jvm.properties
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

---

## Permissions & Privacy

JoyIT does **not** declare `android.permission.INTERNET` — it makes no network calls, contains no ads or analytics, and stores all history, favorites, playlists, lyrics, and settings strictly on your device. *(Downloadable Google Fonts are handled by Google Play Services' system font provider when available.)*

| Permission | Scope / API | Purpose |
| :--- | :--- | :--- |
| `READ_MEDIA_VIDEO` | Android 13+ (API 33+) | Discover and play local videos and folders. |
| `READ_MEDIA_AUDIO` | Android 13+ (API 33+) | Discover and play local songs, albums, and embedded art. |
| `READ_MEDIA_VISUAL_USER_SELECTED` | Android 14+ (API 34+) | Support partial visual media access selection. |
| `READ_EXTERNAL_STORAGE` | `maxSdkVersion="32"` | Read local audio and video libraries on Android 8–12. |
| `WRITE_EXTERNAL_STORAGE` | `maxSdkVersion="28"` | Save converted audio and manage files on Android 8–9. |
| `RECORD_AUDIO` | Runtime (optional) | Required by Android's `Visualizer` API to drive the 28-band live FFT spectrum. Audio is never recorded or saved. |
| `POST_NOTIFICATIONS` | Android 13+ (API 33+) | Display media playback controls and conversion progress notifications. |
| `FOREGROUND_SERVICE` | All supported | Run background playback and conversion services reliably. |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Android 14+ | Keep `PlaybackService` active during background audio playback. |
| `FOREGROUND_SERVICE_DATA_SYNC` | Android 14+ | Keep `ConvertService` active during audio conversion/export. |
| `WAKE_LOCK` | All supported | Prevent CPU sleep interruptions during background playback. |

---

## Getting Started

### Prerequisites

- **Android Studio** with support for **AGP `9.1.1`** and **Android SDK `37`** (`compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`).
- **JDK 21** for the Gradle daemon (configured automatically via `gradle/gradle-daemon-jvm.properties` and the Foojay toolchain resolver; bytecode targets **Java 11**).
- **Gradle `9.3.1`** (included via the Gradle Wrapper — no global installation required).
- An Android device or emulator running **Android 8.0 (API 26)** or higher. *(Google Play Services is recommended to load downloadable Google Fonts; AGSL Liquid Glass effects require Android 13+ / API 33+; Recycle Bin requires Android 11+ / API 30+.)*

### Build & Run

1. **Clone the repository:**

   ```bash
   git clone https://github.com/naimul1086/JoyIT.git
   cd JoyIT
   ```

2. **Open in Android Studio** and let Gradle sync, then run the `app` configuration — or build from the terminal:

   **Windows (PowerShell):**

   ```powershell
   .\gradlew.bat assembleDebug
   ```

   **macOS / Linux:**

   ```bash
   ./gradlew assembleDebug
   ```

3. The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Credits & Author

- **Creator & Android Developer:** **MD Naimul Islam**
    - GitHub: [@naimul1086](https://github.com/naimul1086)
    - LinkedIn: [naimul1086](https://linkedin.com/in/naimul1086/)
    - LeetCode: [Naimul_1086](https://leetcode.com/u/Naimul_1086/)
- **Team:** **Team Code & Gears**
- **Special Thanks / Inspiration:** Anika Tahsin *(Northern University Bangladesh)*, Farhana Urme *(Northern University Bangladesh)*, Kamrun Nahar Pushpita *(Northern University Bangladesh)*, GM Sourav *(City University)*, and Y A Muzahid *(Dhaka International University)*.

---

## License

Copyright © 2026 MD Naimul Islam.

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see the [LICENSE](LICENSE) file for the full text.

### Notable Third-Party Licenses
- `org.jellyfin.media3:media3-ffmpeg-decoder` — GPL-3.0
- `de.sciss:jump3r` — LGPL-2.1+
- AndroidX, Jetpack Compose, Media3, Kotlin, Hilt, Room, Coil & Guava — Apache-2.0