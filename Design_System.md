# Design System Specification
## For Sonora

> **Document Status:** Draft  
> **Version:** 1.0  
> **Last Updated:** 2026-11-29  
> **Prepared by:** Kharis Destian Maulana  
> **Organization:** Studio Kharis

## Table of Contents
* [1. Introduction](#1-introduction)
    * [1.1 Document Purpose](#11-document-purpose)
    * [1.2 Design Philosophy & Principles](#12-design-philosophy--principles)
    * [1.3 Scope & Platform Target](#13-scope--platform-target)
* [2. Color System](#2-color-system)
    * [2.1 Dynamic Color Engine](#21-dynamic-color-engine)
    * [2.2 Default Palette: Mist Blue](#22-default-palette-mist-blue)
    * [2.3 Built-in Pastel Presets](#23-built-in-pastel-presets)
    * [2.4 AMOLED Pure Black Mode](#24-amoled-pure-black-mode)
    * [2.5 Now Playing Artwork Dynamic Color](#25-now-playing-artwork-dynamic-color)
* [3. Typography](#3-typography)
    * [3.1 Font Family](#31-font-family)
    * [3.2 Type Scale & Hierarchy](#32-type-scale--hierarchy)
    * [3.3 Synced Lyrics Typography](#33-synced-lyrics-typography)
* [4. Spacing, Layout & Grid](#4-spacing-layout--grid)
    * [4.1 Spatial Grid System](#41-spatial-grid-system)
    * [4.2 Screen Layout & Safe Areas](#42-screen-layout--safe-areas)
* [5. Shape & Elevation](#5-shape--elevation)
    * [5.1 Shape Scale](#51-shape-scale)
    * [5.2 Tonal Elevation System](#52-tonal-elevation-system)
* [6. Iconography](#6-iconography)
* [7. Core Components Specification](#7-core-components-specification)
    * [7.1 Bottom Navigation Bar](#71-bottom-navigation-bar)
    * [7.2 Floating Mini Player](#72-floating-mini-player)
    * [7.3 Full-Screen Now Playing](#73-full-screen-now-playing)
    * [7.4 Squiggly Progress Bar](#74-squiggly-progress-bar)
    * [7.5 Synced Lyrics View](#75-synced-lyrics-view)
    * [7.6 Media Cards, Lists & Sheets](#76-media-cards-lists--sheets)
* [8. Motion, Animation & Haptics](#8-motion-animation--haptics)
* [9. Accessibility Standards](#9-accessibility-standards)
* [10. Implementation Mapping (Jetpack Compose)](#10-implementation-mapping-jetpack-compose)
* [11. Appendix](#11-appendix)

## Revision History

| Name | Date | Reason For Changes | Version |
|------|------|--------------------|---------|
| Kharis Destian Maulana | 2026-11-29 | Inisialisasi spesifikasi Design System untuk Sonora v1.0 | 1.0 |

---

## 1. Introduction

### 1.1 Document Purpose
Dokumen ini menetapkan standar visual, komponen antarmuka, token desain, serta pola interaksi untuk aplikasi **Sonora v1.0**. Dokumen ini menjadi acuan tunggal (*single source of truth*) agar implementasi antarmuka menggunakan **Jetpack Compose (Material 3)** konsisten di seluruh layar, mudah dirawat, dan mempertahankan identitas visual pastel khas Sonora.

### 1.2 Design Philosophy & Principles
* **Pastel & Calm (*Tenang di Mata*):** Seluruh palet warna—baik default, preset, maupun warna kustom pilihan pengguna—diredam secara matematis menggunakan algoritma `TonalSpot` agar nyaman dipakai dalam durasi lama, termasuk di ruangan gelap.
* **Native Material You:** Memanfaatkan sepenuhnya bahasa desain Material Design 3 (*tonal surfaces*, sudut membulat organik, tipografi ekspresif, dan *Dynamic Color* Android 12+) tanpa meniru pola UI platform lain secara kaku.
* **Artwork as the Hero:** Elemen antarmuka dibuat bersih dan minim distraksi sehingga *cover* album dan lirik lagu menjadi pusat perhatian utama.
* **Effortless Ergonomics:** Aksi utama (ganti tab, *swipe* Mini Player, *play/pause*, ketuk lirik) ditempatkan pada zona jangkauan ibu jari (*thumb zone*) untuk penggunaan satu tangan.

### 1.3 Scope & Platform Target
Spesifikasi ini berlaku untuk seluruh layar **Sonora v1.0** pada perangkat Android (API 26–35) dengan orientasi utama potret (*portrait*), serta mendukung mode *Light*, *Dark*, dan *AMOLED Pure Black*.

---

## 2. Color System

### 2.1 Dynamic Color Engine
Sonora menghasilkan seluruh peran warna Material 3 (*color roles*) secara otomatis dari satu **Seed Color** menggunakan pustaka **MaterialKolor** dengan gaya **`PaletteStyle.TonalSpot`**. Urutan prioritas sumber warna yang dapat dipilih pengguna di *Settings > Appearance* adalah:
1. **Default:** *Mist Blue* (`#5C7699`).
2. **System Dynamic Color:** Mengambil warna *wallpaper* sistem (khusus Android 12 / API 31 ke atas).
3. **Built-in Pastel Presets:** Pilihan 4 palet pastel bawaan.
4. **Custom Color Picker:** Warna pilihan bebas (HEX/Wheel) yang otomatis dikonversi ke spektrum pastel `TonalSpot`.

### 2.2 Default Palette: Mist Blue
Palet default **Mist Blue** (`#5C7699`) dirancang agar netral dan tidak bertabrakan dengan warna *cover* album yang beragam.

| Material 3 Token | Light Mode (HEX) | Dark Mode (HEX) | Penggunaan Utama |
|------------------|------------------|-----------------|------------------|
| `primary` | `#445E81` | `#AAC7FF` | Tombol *Play* utama, indikator aktif, sorotan lirik aktif |
| `onPrimary` | `#FFFFFF` | `#103052` | Ikon dan teks di atas warna `primary` |
| `primaryContainer` | `#D6E3FF` | `#2B4668` | *Pill* tab aktif, *Floating Mini Player* accent, FAB |
| `onPrimaryContainer` | `#001B3C` | `#D6E3FF` | Teks dan ikon di atas `primaryContainer` |
| `secondary` | `#555F71` | `#BDC7DC` | *Filter chips* terpilih, ikon sekunder |
| `secondaryContainer` | `#D9E3F8` | `#3E4759` | Latar *chip* aktif dan tombol sekunder |
| `background` / `surface` | `#F7F9FF` | `#111318` | Latar belakang utama layar |
| `surfaceContainerLow` | `#F1F3FA` | `#191C20` | Latar kartu playlist dan *Quick Picks* |
| `surfaceContainer` | `#EBEEF5` | `#1D2024` | *Bottom Navigation Bar* dan *Search Bar* |
| `surfaceContainerHigh` | `#E6E8EF` | `#282A2F` | *Floating Mini Player* dan *Bottom Sheet* |
| `onSurface` | `#181C20` | `#E2E2E9` | Judul lagu, judul halaman, teks utama |
| `onSurfaceVariant` | `#43474E` | `#C4C6CF` | Nama artis, durasi lagu, lirik tidak aktif, ikon non-aktif |
| `outlineVariant` | `#C4C6CF` | `#43474E` | Garis pemisah tipis (*divider*) dan *border* halus |
| `error` | `#BA1A1A` | `#FFB4AB` | Status gagal jaringan, peringatan hapus |

### 2.3 Built-in Pastel Presets
Pengguna dapat mengganti warna aksen aplikasi secara instan melalui preset berikut:

| Preset Name | Seed Color | Light Container | Dark Primary | Karakter Visual |
|-------------|------------|-----------------|--------------|-----------------|
| **Mist Blue** *(Default)* | `#5C7699` | `#D6E3FF` | `#AAC7FF` | Bersih, modern, netral |
| **Soft Sage** | `#52796F` | `#CFE9DF` | `#B3CCC2` | Segar, organik, tenang |
| **Soft Lavender** | `#76629B` | `#EADDFF` | `#D0BCFF` | Estetik, ikonik Material You |
| **Dusty Rose** | `#A46473` | `#FFD9E0` | `#FFB1C2` | Hangat, personal, *cozy* |

### 2.4 AMOLED Pure Black Mode
Saat *toggle* **AMOLED Pure Black** aktif pada mode gelap:
* `background` dan `surface` diubah menjadi hitam murni (`#000000`).
* `surfaceContainerLow` diubah menjadi `#0A0B0D` dan `surfaceContainer` menjadi `#121417` agar hierarki kartu dan *Mini Player* tetap terlihat jelas tanpa menyalakan piksel latar belakang.

### 2.5 Now Playing Artwork Dynamic Color
Jika opsi **Now Playing Dynamic Color** aktif:
* Sistem mengekstrak warna dominan dari *cover* album lagu yang sedang diputar secara asinkron menggunakan *Coil Bitmap* + *Palette/MaterialKolor*.
* Transisi warna latar, tombol *Play/Pause*, dan *Squiggly Progress Bar* dianimasikan menggunakan `animateColorAsState` (durasi 500 ms) agar perpindahan antar lagu terasa halus.
* Warna halaman lain (*Home*, *Search*, *Library*) tetap mempertahankan tema utama pilihan pengguna.

---

## 3. Typography

### 3.1 Font Family
* **Primary Display & Headings:** **Plus Jakarta Sans** (atau *Roboto Flex* sebagai fallback sistem) untuk kesan modern, geometris, dan ekspresif pada judul halaman dan layar *Now Playing*.
* **Body & Metadata:** **Inter** atau **Roboto** (bawaan Android) untuk keterbacaan optimal pada ukuran kecil seperti nama artis, durasi, dan label *chip*.
* **Numeric Tabular:** Gunakan fitur `tnum` (*tabular numerals*) pada penunjuk waktu lagu (`01:24 / 03:45`) agar angka tidak bergeser saat detik berubah.

### 3.2 Type Scale & Hierarchy

| Token Material 3 | Size (`sp`) | Line Height (`sp`) | Weight | Tracking (`sp`) | Penggunaan di Sonora |
|------------------|-------------|--------------------|--------|-----------------|----------------------|
| `headlineLarge` | 30 | 38 | Bold (700) | -0.25 | Judul *Large Top App Bar* (*Home*, *Library*) |
| `headlineSmall` | 22 | 28 | SemiBold (600) | 0 | Judul lagu pada layar *Now Playing*, judul *Playlist* |
| `titleMedium` | 16 | 22 | SemiBold (600) | 0.1 | Judul bagian (*Quick Picks*, *Recently Played*), nama lagu di list |
| `titleSmall` | 14 | 20 | Medium (500) | 0.1 | Judul lagu di *Mini Player*, nama artis di *Now Playing* |
| `bodyMedium` | 14 | 20 | Regular (400) | 0.15 | Deskripsi pengaturan, teks dialog, pesan error |
| `bodySmall` | 12 | 16 | Regular (400) | 0.2 | Nama artis/album pada *Song List Item* |
| `labelLarge` | 14 | 20 | Medium (500) | 0.1 | Label tombol aksi dan *Filter Chips* |
| `labelSmall` | 11 | 14 | Medium (500) | 0.4 | Label *Bottom Nav*, durasi/timestamp, badge kualitas audio (`OPUS`) |

### 3.3 Synced Lyrics Typography
* **Active Lyric Line:** `26sp`, Line Height `34sp`, Weight **Bold (700)**, warna `onSurface` (opasitas 100%).
* **Inactive Lyric Line:** `22sp`, Line Height `30sp`, Weight **SemiBold (600)**, warna `onSurfaceVariant` (opasitas 45%).
* **Passed Lyric Line:** Opasitas 35% agar mata pengguna otomatis tertuju pada baris aktif dan baris yang akan datang.

---

## 4. Spacing, Layout & Grid

### 4.1 Spatial Grid System
Sonora menggunakan kelipatan **4dp** sebagai unit dasar (*base grid*), dengan ritme utama **8dp**:

| Token | Nilai | Penggunaan |
|-------|-------|------------|
| `spaceXs` | `4dp` | Jarak antara judul lagu dan nama artis |
| `spaceSm` | `8dp` | Jarak antar *Filter Chips*, jarak ikon dan label |
| `spaceMd` | `12dp` | Jarak antar kartu pada karusel horizontal |
| `spaceLg` | `16dp` | Margin kiri/kanan layar (*screen horizontal padding*), padding kartu |
| `spaceXl` | `24dp` | Jarak antar seksi (*section gap*) di layar Home & Now Playing |
| `space2xl` | `32dp` | Jarak vertikal utama pada layar *Now Playing* |

### 4.2 Screen Layout & Safe Areas
* **Edge-to-Edge:** Aplikasi berjalan penuh di belakang *Status Bar* dan *Navigation Bar* sistem dengan penerapan `WindowInsets` (`statusBarsPadding()`, `navigationBarsPadding()`).
* **Bottom Content Padding:** Seluruh daftar gulir (*LazyColumn*) pada tab utama wajib menyertakan *bottom padding* tambahan sebesar `88dp` saat *Mini Player* aktif agar item terbawah tidak tertutup oleh *Floating Mini Player*.

---

## 5. Shape & Elevation

### 5.1 Shape Scale
Mengutamakan sudut membulat (*rounded*) yang ramah dan modern:

| Token | Radius | Komponen Sonora |
|-------|--------|-----------------|
| `extraSmall` | `4dp` | *Badge* kualitas audio (`OPUS`, `OFFLINE`), *tooltip* |
| `small` | `8dp` | *Thumbnail* *cover* album pada *Song List Item* dan *Mini Player* |
| `medium` | `16dp` | Kartu *Playlist* / *Album* di karusel Home, *Floating Mini Player* |
| `large` | `24dp` | *Hero Cover Art* di layar *Now Playing*, *Dialog* |
| `extraLarge` | `28dp` | Sudut atas *Modal Bottom Sheet* (*Queue*, *Sleep Timer*, *Now Playing*) |
| `full` | `50%` (Pill) | *Search Bar*, *Filter Chips*, tombol *Play/Pause* (atau *Squircle* saat aktif), *Avatar* artis |

### 5.2 Tonal Elevation System
Sonora menghindari penggunaan bayangan hitam (*drop shadow*) berat dan menggantinya dengan perbedaan warna permukaan (*Tonal Surface Containers*):
* **Level 0 (`0dp`):** Latar layar utama (`surface`).
* **Level 1 (`1dp`):** Kartu playlist dan item *Quick Picks* (`surfaceContainerLow`).
* **Level 2 (`3dp`):** *Bottom Navigation Bar* dan *Search Bar* (`surfaceContainer`).
* **Level 3 (`6dp`):** *Floating Mini Player* dan *Modal Bottom Sheets* (`surfaceContainerHigh`).

---

## 6. Iconography
* **Icon Set:** **Material Symbols Rounded** (stroke weight `400`, optical size `24dp`).
* **State Differentiation:** Gunakan varian **Outlined** (`FILL = 0`) untuk tab atau status tidak aktif (*Like*, *Shuffle*, *Tab Nav*), dan varian **Filled** (`FILL = 1`) saat aktif.
* **Ukuran Standar:**
  * Ikon navigasi & aksi daftar: `24dp`.
  * Ikon dalam *Filter Chips* / status kecil: `18dp`–`20dp`.
  * Tombol *Next / Previous* di *Now Playing*: `32dp`.
  * Tombol utama *Play / Pause* di *Now Playing*: Ikon `36dp` di dalam wadah berukuran `72dp x 72dp`.
* **Minimum Touch Target:** Setiap elemen interaktif wajib memiliki area sentuh minimal `48dp x 48dp`.

---

## 7. Core Components Specification

### 7.1 Bottom Navigation Bar
* Terdiri dari tepat **3 destinasi:** `Home`, `Search`, dan `Library`.
* Tinggi standar Material 3 (`80dp` termasuk *insets* bawah).
* Indikator aktif berbentuk kapsul (*pill*) berukuran `64dp x 32dp` berwarna `secondaryContainer`.

### 7.2 Floating Mini Player
* Melayang dengan margin horizontal `12dp` dan jarak `8dp` di atas *Bottom Navigation Bar*.
* Tinggi total `64dp`, sudut `16dp`, latar `surfaceContainerHigh` (atau terpengaruh warna *cover* jika *Artwork Dynamic Color* aktif).
* Isi dari kiri ke kanan: *Cover* (`48dp x 48dp`, radius `8dp`), kolom Judul + Artis (*marquee* halus jika judul panjang), tombol *Play/Pause* (`48dp` *touch target*).
* *Progress bar* tipis (`2dp`) menyatu di sisi paling bawah kartu.
* Mendukung gestur *horizontal swipe* untuk *Next/Previous* dan ketukan/geser ke atas untuk membuka *Now Playing*.

### 7.3 Full-Screen Now Playing
Urutan vertikal dari atas ke bawah:
1. **Top Bar:** Tombol *Collapse* (panah bawah), label sumber pemutaran (*"Playing from Playlist"*), dan tombol *More Options* (3 titik).
2. **Hero Artwork:** Rasio `1:1`, margin horizontal `24dp`, radius `24dp`. Skala mengecil halus ke `0.92f` saat lagu dijeda (*Pause*) dan kembali ke `1.0f` saat *Play*.
3. **Track Metadata:** Judul lagu (`headlineSmall`), nama artis (`titleSmall`), serta tombol *Like* (hati) di sisi kanan.
4. **Progress Area:** *Squiggly Progress Bar* dilengkapi penunjuk durasi berjalan di kiri dan total durasi di kanan (`labelSmall`, `tnum`).
5. **Transport Controls:** *Shuffle* (`24dp`), *Previous* (`32dp`), *Play/Pause* (`72dp` tombol *morphing*: lingkaran saat *Pause*, persegi membulat/`20dp` saat *Play*), *Next* (`32dp`), *Repeat* (`24dp`).
6. **Bottom Utility Row:** 3 tombol akses cepat dengan ikon + label ringkas: **Lyrics**, **Queue**, dan **Audio/Timer**.

### 7.4 Squiggly Progress Bar
* Garis *track* aktif membentuk gelombang sinus halus yang bergerak ke kanan secara kontinu saat `isPlaying == true`.
* Saat `isPlaying == false`, amplitudo gelombang beranimasi mengecil menjadi `0dp` (garis lurus datar) dalam durasi `250 ms`.
* *Thumb* (penanda posisi) berbentuk garis vertikal membulat (*pill*) berukuran `4dp x 16dp` agar presisi saat digeser (*scrubbing*).

### 7.5 Synced Lyrics View
* Menggantikan area *Hero Artwork* atau tampil penuh dengan *gradient fade* di tepi atas dan bawah agar transisi teks mulus.
* Baris lirik aktif otomatis berpusat di sepertiga atas layar (*golden reading zone*).
* Mengetuk baris lirik memunculkan efek *ripple* lembut dan langsung menggeser posisi audio.
* Jika pengguna menggulir lirik secara manual, *auto-scroll* dijeda sementara selama 3 detik sebelum kembali mengikuti lagu (atau menyediakan tombol melayang *"Sync"*).

### 7.6 Media Cards, Lists & Sheets
* **Song List Item:** Tinggi `64dp`, padding horizontal `16dp`, *thumbnail* `48dp x 48dp` (radius `8dp`), indikator gelombang animasi kecil jika lagu tersebut sedang diputar, dan tombol menu 3 titik di sisi kanan.
* **Playlist / Album Card:** Lebar `152dp`, *cover* `152dp x 152dp` (radius `16dp`), judul maksimal 2 baris, subjudul (jumlah lagu / sumber `Spotify` atau `YT Music`) 1 baris.
* **Filter Chips:** Tinggi `32dp`, radius `8dp` atau *pill*, disusun dalam `LazyRow` dengan jarak `8dp`.
* **Bottom Sheets:** Digunakan untuk *Queue* (dengan *drag handle* di sisi kanan tiap lagu untuk *drag-and-drop*), *Sleep Timer*, dan *Audio Tweaks*.

---

## 8. Motion, Animation & Haptics

| Interaksi | Kurva / Fisika Animasi | Durasi | Haptic Feedback |
|-----------|------------------------|--------|-----------------|
| Ekspansi *Mini Player* ke *Now Playing* | `EmphasizedDecelerate` / Spring | `350 ms` | None |
| Transisi Warna *Dynamic Color* | `tween(FastOutSlowInEasing)` | `500 ms` | None |
| *Morphing* Tombol *Play/Pause* & Skala Cover | `Spring(dampingRatio = 0.7f)` | Dinamis | `TextHandleMove` / Light Click |
| *Swipe* Ganti Lagu di *Mini Player* | `Spring(stiffness = Medium)` | Dinamis | `LongPress` / Subtle Tick |
| *Drag-and-Drop* Antrean (*Queue*) | Elevasi naik + skala `1.02f` | `150 ms` | `LongPress` saat angkat item |
| *Squiggly* ke Garis Lurus | `tween(250ms)` | `250 ms` | None |

---

## 9. Accessibility Standards
* **Color Contrast:** Seluruh kombinasi teks dan latar belakang pada tema default, preset, maupun *Custom Color Picker* wajib memenuhi standar **WCAG AA** (rasio kontras $\ge 4.5:1$ untuk teks normal dan $\ge 3:1$ untuk teks besar dan komponen UI).
* **Screen Reader (TalkBack):** Seluruh tombol tanpa teks (*Play*, *Pause*, *Next*, *Like*, *Shuffle*, *Repeat*, *Lyrics*) wajib memiliki `contentDescription` yang deskriptif dan diperbarui sesuai status (contoh: *"Jeda lagu"* vs *"Putar lagu"*).
* **Font Scaling:** Seluruh ukuran teks menggunakan satuan `sp` sehingga menghormati pengaturan skala huruf sistem Android tanpa memotong teks (*overflow* ditangani dengan `TextOverflow.Ellipsis` atau *marquee*).
* **Reduce Motion:** Jika pengguna mengaktifkan *Remove Animations* di pengaturan aksesibilitas Android, gelombang *Squiggly Progress Bar* ditampilkan sebagai garis statis dan transisi halaman disederhanakan menjadi *crossfade* singkat.

---

## 10. Implementation Mapping (Jetpack Compose)
Penamaan paket dan struktur token pada kode sumber Kotlin:
```text
com.sonora.music.ui.theme/
├── Color.kt         // Preset Seed Colors (MistBlue, SoftSage, SoftLavender, DustyRose)
├── Theme.kt         // SonoraTheme() dengan integrasi MaterialKolor & AMOLED override
├── Type.kt          // SonoraTypography & LyricTypography
├── Shape.kt         // SonoraShapes (extraSmall - extraLarge)
└── Spacing.kt       // LocalSonoraSpacing (CompositionLocalProvider)
```

Aturan penggunaan di dalam *Composable*:
* Selalu gunakan `MaterialTheme.colorScheme.*`, `MaterialTheme.typography.*`, dan `MaterialTheme.shapes.*`.
* Dilarang melakukan *hardcode* warna HEX langsung di dalam komponen layar (kecuali pada definisi palet di `Color.kt`).

---

## 11. Appendix

### References
* `SRS.md` — Software Requirements Specification for Sonora v0.1
* `PRD.md` — Product Requirements Document for Sonora v1.0
* Material Design 3 Specification: https://m3.material.io/
* MaterialKolor Library (Jetpack Compose): https://github.com/jordond/MaterialKolor

### Changelog
| Date | Version | Changes | Author |
|------|---------|---------|--------|
| 2026-11-29 | 1.0 | Initial Design System specification untuk Sonora v1.0 | Kharis Destian Maulana |