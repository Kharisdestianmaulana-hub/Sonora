<div align="center">
  <img src="LogoSonora.png" alt="Sonora Logo" width="120" />
  <h1>Sonora</h1>
  <p><strong>Lightweight Material You music player, built for pure listening.</strong></p>
  <p>A fast, bloat-free Android music streaming and offline player powered by YouTube Music &amp; LRCLIB.</p>

  <p>
    <img src="https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android API 26+" />
    <img src="https://img.shields.io/badge/Target%20SDK-35-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Target SDK 35" />
    <img src="https://img.shields.io/badge/Kotlin-2.x-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/Media3-ExoPlayer-FF6F00?style=for-the-badge" alt="Media3 ExoPlayer" />
    <img src="https://img.shields.io/badge/License-GPLv3-blue.svg?style=for-the-badge" alt="License: GPLv3" />
  </p>
</div>

---

## Overview

**Sonora** is a lightweight, bloat-free Material You music player for Android. Built natively with Kotlin, Jetpack Compose, and Media3 ExoPlayer, it delivers seamless YouTube Music streaming, background Music Video / Motion Canvas playback, synced lyrics, offline downloads with format selection, listening analytics, and local `.sonora` backup & restore without sacrificing speed or battery.

> **Disclaimer:** Sonora is an independent open-source project and is not affiliated with Google LLC, YouTube Music, or Spotify AB.

---

## Screenshots

| Home | Full Player | Synced Lyrics | Sonora Vibes |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/home.webp" alt="Home Screen" width="200" /> | <img src="screenshots/player.webp" alt="Full Player" width="200" /> | <img src="screenshots/lyrics.webp" alt="Synced Lyrics" width="200" /> | <img src="screenshots/vibes.webp" alt="Sonora Vibes" width="200" /> |

| Offline Downloads | Analytics | Sonora Wrapped | Driving Mode |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/downloads.webp" alt="Offline Downloads" width="200" /> | <img src="screenshots/analytics.webp" alt="Analytics" width="200" /> | <img src="screenshots/wrapped.webp" alt="Sonora Wrapped" width="200" /> | <img src="screenshots/driving.webp" alt="Driving Mode" width="200" /> |

---

## What's New in v1.3.0

See [CHANGELOG.md](CHANGELOG.md) for the full release history.

- **Instant Playback & Smart Network Modes:** Parallel `IOS` + `ANDROID_VR` + `NewPipe` stream racing, disk-persisted stream URL cache, `OkHttpDataSource` + `500ms` `DefaultLoadControl` startup buffer, and cross-screen `AudioPrewarmer` (256 KB `SimpleCache` pre-buffering) with **Auto (Wi-Fi)**, **Always Instant**, and **Data Saver** auto-detection.
- **Release Radar & Music Charts on Home:** *Baru dari Artis Favoritmu* surfacing the latest releases from your top played artists, plus a dedicated **Indonesia | Global** Top Songs chart section with rank badges.
- **On-Device Local Music & Batch Download (*Unduh Semua*):** Scan and play local `MP3` / `M4A` / `FLAC` files from device storage via `MediaStore` (with LRCLIB lyrics & direct file deletion) in the **Lokal** tab, plus one-tap **Unduh Semua** for playlists, albums, and liked songs.
- **Share to Sonora & Now Playing Share Card:** Open YouTube, YouTube Music, or Spotify links directly from Android's Share sheet (`ACTION_SEND`), and export aesthetic dynamic-color track share cards (`ExpressiveFlower` frame) from the Full Player.
- **In-App Update Checker & Auto-Installer *(New in v1.3.0)*:** Built-in GitHub Releases checker distinguishing **Stable**, **Beta**, and **Minor** updates, optional background `WorkManager` notifications (disabled by default), and direct in-app APK download & installation for future updates.
- **Adaptive Animated Onboarding & Player Polish:** 4-page Fresh Install onboarding and 2-page Update (*What's New*) onboarding with animated `ExpressiveFlower` halo, dedicated Sleep Timer bottom sheet, and Driving Mode moved neatly into the Full Player options menu.

---

## Positioning & Target Audience

- **Core Positioning:** A fast, native, and clean Android music client designed to feel effortless to open and use every day, without ads, cluttered social feeds, or heavy background overhead.
- **Primary Audience:** Everyday Android users who want a responsive, low-footprint music player as an alternative to heavy mainstream streaming apps.
- **Secondary Audience:**
  - Material You and Android customization enthusiasts looking for a cohesive UI that adapts dynamically to system wallpaper or album artwork.
  - Active listeners who rely on synced lyrics, Official Music Video / Motion Canvas backgrounds, and organized offline downloads.

---

## Key Features

- **Streaming & Discovery**
  - **Sonora Vibes** vertical video discovery feed with taste-based curation and neighbor pre-caching.
  - Home feed with *Paling Sering Diputar*, *Artis Favoritmu*, *Lagu Disukai*, Quick Picks, and Trending.
  - Real-time search across songs, albums, artists, and playlists via InnerTube & NewPipeExtractor.
  - Auto Radio queue continuation and Skip Silence via Media3 ExoPlayer.

- **Full Player & Driving Experience**
  - Inverted-U (`∩`) control dock with wavy Play/Pause squircle, Skip 5s/10s, and automatic Crossfade.
  - **Cover | Video** mode toggle with strict Official Music Video matching and animated Ken Burns **Motion Canvas** fallback.
  - **Driving Mode** with high-contrast oversized controls (`KEEP_SCREEN_ON`) and **Desktop Mode** 2-panel landscape layout.
  - Pre-resolution of active and upcoming track videos for fast mode switching.
  - Smooth shared-element album art transition into Synced Lyrics view.
  - Squiggly progress bar, Smart Sleep Timer (10s fade-out & *End of Track*), Queue drag-and-drop reordering, and Floating Mini Player.

- **Synced Lyrics & Lyric Cards**
  - Multi-stage LRCLIB lookup (exact match, stripped-title + primary artist, bilingual Latin fallback) with `Classic` and `Apple Music` lyrics styles.
  - Select lyric lines and export shareable Lyric Cards.

- **Offline Downloads**
  - Format picker bottom sheet (`M4A AAC` / `WEBM Opus` with bitrate and estimated size).
  - Parallel chunked HTTP `Range` downloading saved directly to `Downloads/Sonora` via `MediaStore`.
  - Real-time circular progress indicators and downloaded badges across Home, Search, Playlist Detail, and Library.

- **Library, Analytics, Wrapped & Widgets**
  - **Sonora Wrapped** annual 8-slide Story + visual-first **Recap Hub** (Dec 1 – Jan 15) with multi-year playlist archives and Gallery/Share export.
  - **Material You Home Screen Widgets** (`4×1` Compact, `4×2` Expanded with live progress, `2×2` Quick Mix).
  - Listening Analytics dashboard with weekly bar charts, time-of-day distribution, Genre Kesukaan, top artists, and top tracks.
  - Redesigned `Liked Songs` and `Downloaded` views with hero summary cards, docked bottom search bar, and sort popover (`Default`, `Judul A–Z`, `Artis A–Z`).
  - Local `.sonora` backup & restore (playlists, liked songs, listening history, and theme preferences without storing login credentials), accessible in Settings and Onboarding.
  - Material You theming with Light / Dark / AMOLED Black modes, System Dynamic Color, Artwork Dynamic Color, and custom seed color presets.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| UI | Jetpack Compose, Material 3 (`material3`), Coil 3 |
| Architecture | MVVM + Clean Architecture, Hilt DI, Kotlin Coroutines & Flow |
| Media Playback | AndroidX Media3 (`ExoPlayer`, `MediaSessionService`, `CacheDataSource`) |
| Networking & Extraction | Ktor Client (OkHttp), NewPipeExtractor, InnerTube API, LRCLIB API |
| Persistence | Room Database, DataStore Preferences, EncryptedSharedPreferences |
| Serialization | `kotlinx.serialization` |

---

## Build & Run

### Prerequisites
- Android Studio (Ladybug or newer) / JDK 17–25
- Android SDK Platform 35 (`compileSdk = 35`, `minSdk = 26`)

### Commands

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build & install release APK to a connected device
./gradlew installRelease
```

---

## License

Sonora is licensed under the **GNU General Public License v3.0 (GPLv3)**. See the [LICENSE](LICENSE) file for the full license text. Derivative works and redistributed versions must remain open source under GPLv3 and retain attribution to the original repository.
