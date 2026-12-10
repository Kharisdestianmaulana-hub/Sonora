# Changelog

All notable changes to **Sonora** are documented in this file.

## [1.3.0] - 2026-12-10

### Added
- **Instant Playback & Smart Network Modes:** Parallel `IOS` + `ANDROID_VR` + `NewPipe` stream racing, persistent stream URL disk cache, `OkHttpDataSource` + `500ms` `DefaultLoadControl` startup buffer, and cross-screen `AudioPrewarmer` (256 KB `SimpleCache` pre-buffering) with **Auto (Wi-Fi)**, **Always Instant**, and **Data Saver** auto-detection.
- **Release Radar (*Baru dari Artis Favoritmu*):** Home section showing new singles and albums from top played local artists.
- **Music Charts on Home (*Tangga Lagu Musik*):** Music-only **Indonesia | Global** Top Songs chart section on Home with rank badges.
- **On-Device Local Music:** `MediaStore` audio scanner for playing local `MP3` / `M4A` / `FLAC` tracks in Library (`Lokal` tab) with LRCLIB lyrics support and direct local file deletion.
- **Batch Playlist & Album Download:** One-tap `Download All` queueing for playlists, albums, and liked songs via `OfflineDownloadManager`.
- **Share to Sonora:** Handle YouTube, YouTube Music, and Spotify links directly from the Android Share sheet (`ACTION_SEND`).
- **Now Playing Share Card:** Exportable aesthetic track share cards with dynamic artwork colors and `ExpressiveFlower` framing.
- **In-App Update Checker & Auto-Installer:** GitHub Releases checker distinguishing **Stable**, **Beta**, and **Minor** updates, optional background `WorkManager` notifications (disabled by default), and direct in-app APK download & installation.
- **Adaptive Animated Onboarding:** 4-page Fresh Install onboarding and 2-page Update (*What's New*) onboarding with animated `ExpressiveFlower` halo and Smart Preferences.

## [1.2.0] - 2026-12-06

### Added
- **Sonora Vibes:** Full-screen vertical video music discovery feed (`VerticalPager`) with taste-based & anti-junk curation, chorus-hook start (~35%), muted MV visuals paired cleanly with recommended track audio, and `SimpleCache` neighbor pre-caching.
- **Sonora Wrapped & Recap Hub (Dec 1 – Jan 15):** Animated 8-slide Material You Expressive Story with auto-advance & Play/Pause control, per-slide Gallery export, Sonora-branded share cards, Top 100 local playlist saving with year-distinctive covers, and a visual-first **Recap Hub** with multi-year playlist archives.
- **Genre Analytics:** Hybrid local + iTunes `primaryGenreName` genre classification across Analytics and Wrapped.
- **Material You Home Screen Widgets:** `4×1` Compact, `4×2` Expanded (with real-time progress bar & idle Quick Actions), and `2×2` Quick Mix widgets adapting dynamically to system wallpaper colors.
- **Driving Mode & Smart Sleep Timer:** High-contrast oversized-control **Driving Mode** (`KEEP_SCREEN_ON`) plus 10-second gentle fade-out and *End of Track* Sleep Timer.

### Changed
- **Full Player & Home Refinements:** Inverted-U (`∩`) control dock (connected Shuffle/Repeat + proportional Skip 5s/10s), personalized Home sections (*Paling Sering Diputar*, *Artis Favoritmu*, *Lagu Disukai*), and 4-tab navigation (`Home | Vibes | Search | Library`) with Analytics in the Home top bar.
- **UI & Material 3 Expressive Overhaul:** Floating Pill Navigation Bar, Wavy Perimeter Pill Mini Player, M3 Expressive Playlist Cards, morphing Play/Pause squircle, Full-Bleed Top Album Art, **Desktop Mode** (2-panel landscape), segmented Settings & About hero card, animated 4-bar equalizer overlay, two-way `SharedTransitionLayout` hero animation, **ExpressiveFlowerShape** badges, and **M3 Expressive FAB Menu** sorting.
- **Playback, Lyrics & Offline Downloads:** Contained Desktop Mode video background, non-Latin lyrics fallback in `LrcLibClient`, `audioFormatsCache` + retry in `InnerTubeClient`, and `DownloadFormatSheet` with active format highlighting and explicit removal.

## [1.0.0-beta] - 2026-11-29

### Added
- Initial public beta release of Sonora for Android.
- YouTube Music streaming, search, Auto Radio, and Skip Silence via Media3 ExoPlayer.
- Full Player with Cover | Video mode toggle, Official Music Video scoring, Motion Canvas fallback, and shared-element transition into Synced Lyrics.
- Multi-stage LRCLIB synced lyrics lookup and shareable Lyric Cards.
- Offline downloads with format picker (`M4A AAC` / `WEBM Opus`) and parallel chunked `Range` downloading to `Downloads/Sonora`.
- Listening Analytics dashboard and `.sonora` local backup & restore in Settings and Onboarding.
