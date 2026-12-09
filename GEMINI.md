# Sonora (Android) — Project Guide

- **Tech Stack:** Kotlin 2.x, Jetpack Compose (Material 3 Expressive), Hilt DI, Room, DataStore, Media3 ExoPlayer, Ktor (OkHttp), InnerTube, NewPipeExtractor, LRCLIB.
- **Entrypoints:** `app/src/main/java/com/sonora/music/MainActivity.kt`, `player/SonoraPlaybackService.kt`
- **Build & Test:**
  - `./gradlew testDebugUnitTest`
  - `./gradlew assembleDebug`
  - `./gradlew assembleRelease`
- **Notes:** Do not commit or push `Video/` (local promo assets).
