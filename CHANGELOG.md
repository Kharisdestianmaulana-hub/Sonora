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

## [1.1.0] - 2026-11-29

### UI & Material 3 Expressive Overhaul
- Added **Floating Pill Navigation Bar** with spring-animated pill tab indicators across the app.
- Added **Wavy Perimeter Pill Mini Player** (`CircleShape`) with animated sine-wave progress wrapping around the pill and spinning `ExpressiveFlowerShape` artwork.
- Added **M3 Expressive Playlist Cards** with alternating `primary`/`tertiary`/`secondary` tonal containers, asymmetric cover shapes, floating play badges, and segmented playlist rows in Library.
- Added **Expressive Pill Control Dock** in Full Player with shape-and-width morphing Play/Pause button (`70.dp` squircle when paused to `88.dp` pill when playing).
- Added **Full-Bleed Top Album Art** (`32.dp` rounded bottom corners) with directional Material Shared Axis X + scale transitions on track changes, plus **M3 Expressive Standard Slider** in Full Player.
- Added **Desktop Mode** (immersive landscape 2-panel view with left full-bleed album art/gradient/metadata and right synced lyrics + controls), accessible from the bottom-right corner of the Full Player album art.
- Redesigned **Settings** with M3 Expressive segmented cards, colored icon badges, connected pill selectors, `ExpressiveFlowerShape` color swatches, and an expressive About hero card.
- Added animated 4-bar equalizer waveform overlay on active track covers in song lists, plus Control Center / lockscreen media notification tap support to open the Full Player directly.
- Upgraded **Playlist Detail** and **Artist Detail** screens with `32.dp` rounded hero banners, `tertiaryContainer` metadata badges, segmented expressive song cards, alternating tonal album cards, and flower loading indicators.
- Improved playback position persistence in `PlayerConnection` so the exact track position is saved periodically and on seek across app restarts.
- Added **M3 Expressive FAB Menu** for sorting in Liked Songs & Downloaded, morphing filter pills & flower loading indicator in Search, and checkmark thumbs on Settings switches.
- Added **Segmented Expressive List Cards** (`20.dp` outer corners, `4.dp` inner corners, `3.dp` spacing, high-contrast tonal surfaces) across Library, Analytics, and Home.
- Added **ExpressiveFlowerShape** (10-petal scalloped M3 badge shape) for hero icons and decorative hero accents in Home, Library, and Analytics.
- Added **Morphing Tab Pills** in Library and **Connected Button Group** (`Putar`, `Acak`, `Folder`) with spring press physics in Home, Library, and Detail headers.
- Added two-way **`SharedTransitionLayout`** hero animation between Mini Player and Full Player (album art, title, artist, Skip Previous, Play/Pause, Skip Next) while preserving Cover ↔ Synced Lyrics artwork transitions.
- Upgraded Home `MediaCard` (rounded containers, asymmetric covers, floating play badges) and `ArtistCircleCard` (`ExpressiveFlowerShape`), and aligned `Album & Single` card heights in Artist Detail.
- Redesigned the **Play Queue** (`Antrean Putar`) and **Full Player Options / Audio Tweaks / Sleep Timer** bottom sheets with M3 Expressive grouped cards, pill selectors, and unified active-track highlighting.

### Playback, Lyrics & Offline Downloads
- Contained **Desktop Mode** Video Background inside the left album panel, preserved theme accent colors in portrait Video Mode, and surfaced the Desktop Mode button in Video Mode.
- Added non-Latin lyrics fallback in `LrcLibClient` (strict artist + duration matching in LRCLIB followed by iTunes Search API international title resolution).
- Added `audioFormatsCache` and in-flight request deduplication in `InnerTubeClient` to prevent download format picker timeouts, plus a **Coba Lagi** retry button on errors.
- Updated the downloaded checkmark action in Full Player to open `DownloadFormatSheet` with the active format highlighted and an explicit **Hapus Unduhan Luring** button.

## [1.0.0-beta] - 2026-11-29

### Added
- Initial public beta release of Sonora for Android.
- YouTube Music streaming, search, Auto Radio, and Skip Silence via Media3 ExoPlayer.
- Full Player with Cover | Video mode toggle, Official Music Video scoring, Motion Canvas fallback, and shared-element transition into Synced Lyrics.
- Multi-stage LRCLIB synced lyrics lookup and shareable Lyric Cards.
- Offline downloads with format picker (`M4A AAC` / `WEBM Opus`) and parallel chunked `Range` downloading to `Downloads/Sonora`.
- Listening Analytics dashboard and `.sonora` local backup & restore in Settings and Onboarding.
