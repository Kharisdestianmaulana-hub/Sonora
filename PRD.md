# Product Requirements Document (PRD)

> **Document Status:** Draft  
> **Last Updated:** 2026-11-29  
> **Product Manager:** Kharis Destian Maulana  
> **Contributors:** Kharis Destian Maulana (Engineering, Design, QA - Studio Kharis)

---

## Executive Summary

**Product Name:** Sonora

**Problem Statement:**  
Pendengar musik Android sering kali harus memilih antara membayar langganan bulanan mahal untuk mendengarkan musik bebas iklan di *background*, atau bertahan dengan aplikasi gratis yang penuh iklan dan membatasi pemutaran saat layar mati. Selain itu, pengguna yang memiliki koleksi playlist di Spotify kesulitan memindahkan atau memutar pustakanya di klien musik *open-source* dengan tampilan Material You yang bersih, ringan, dan nyaman di mata.

**Proposed Solution:**  
**Sonora** adalah aplikasi *streaming* musik Android *native* (`com.sonora.music`) yang dibangun dengan Kotlin, Jetpack Compose, dan AndroidX Media3. Sonora memanfaatkan ekosistem YouTube Music (InnerTube) sebagai mesin audio utama yang bebas iklan, dilengkapi fitur impor/sinkronisasi playlist Spotify (tanpa akun Premium), lirik berjalan (*synced lyrics*), *smart caching*, serta desain **Material You** bernuansa pastel (*Mist Blue* `#5C7699` sebagai default) yang dapat dikustomisasi penuh oleh pengguna.

**Success Metrics:**  
- Latensi mulai putar audio (*time-to-first-audio*) < 2,5 detik pada jaringan standar dan < 300 ms dari *cache*.
- Tingkat akurasi pencocokan lagu impor playlist Spotify ke katalog YouTube Music $\ge 90\%$.
- Stabilitas pemutaran latar belakang (*background playback*) tanpa terhenti oleh sistem Android minimal 60 menit berturut-turut dengan *crash-free rate* $\ge 99\%$.

**Launch Target:** Q1 2027 (Rilis v1.0 via GitHub Releases)

---

## Background & Context

### Why Now?
Pengguna Android modern semakin terbiasa dengan bahasa desain **Material You (Material 3)** yang adaptif dan minimalis, namun aplikasi musik arus utama justru semakin berat, penuh elemen non-musik (*podcast*, video pendek), dan menaikkan harga langganan. Di sisi lain, kematangan **AndroidX Media3** dan **Jetpack Compose** memungkinkan pembuatan pemutar musik *native* yang super ringan, hemat baterai, dan mampu menghadirkan pengalaman *dynamic color* serta lirik berjalan yang mulus.

### User Research & Insights
- **Research Methods:** Observasi komunitas aplikasi musik *open-source* Android (GitHub/Reddit) dan analisis fitur klien populer seperti BitChord, InnerTune, dan Spotube.
- **Key Findings:**
  - Pengguna paling sering mengeluhkan iklan audio yang memotong alur dengar dan pemutaran yang mati saat layar dikunci.
  - Banyak pengguna enggan pindah dari Spotify karena tidak ingin kehilangan daftar playlist yang sudah dikumpulkan bertahun-tahun.
  - Lirik berjalan (*synced lyrics*) dan tema warna pastel/gelap yang tidak menyilaukan mata menjadi dua fitur pengalaman (*UX*) yang paling dicari.
- **User Quotes:** 
  > "Saya mau aplikasi musik yang tampilannya bersih khas Material You warna pastel, bisa langsung tarik playlist Spotify saya, dan ada lirik berjalannya tanpa harus langganan Premium."

### Market Analysis
- **Market Size:** Komunitas pengguna Android *enthusiast*, pengguna *open-source* (GitHub/F-Droid), dan pendengar musik harian yang mencari alternatif pemutar ringan tanpa *bloatware*.
- **Competitive Landscape:**
  - *Spotify / YouTube Music Resmi:* Katalog lengkap dan stabil, namun membatasi pemutaran *background* dan menampilkan iklan di paket gratis.
  - *Spotube:* Mendukung impor Spotify ke YouTube, namun menggunakan *cross-platform* (Flutter) sehingga integrasi *native* Android Media3 dan Material You tidak sehalus *native* Kotlin.
  - *BitChord / InnerTune:* Klien YouTube Music *native* yang cepat, namun sebagian besar mengadopsi gaya Apple Music atau belum memfokuskan identitas visual pada palet pastel Material You yang fleksibel.
- **Differentiation:** Sonora memadukan performa *native* Kotlin + Media3, sinkronisasi lintas platform (YouTube Music + impor Spotify), lirik tersinkronisasi sejak v1.0, serta identitas visual pastel Material You (*Mist Blue* dengan `PaletteStyle.TonalSpot`) yang tetap lembut bahkan saat pengguna memilih warna kustom.

---

## Goals & Success Criteria

### Business Goals
1. Merilis **Sonora v1.0** sebagai aplikasi *open-source* yang stabil, ringan, dan bebas biaya operasional server (Rp0 infrastruktur).
2. Membangun reputasi portofolio rekayasa perangkat lunak Android *native* di bawah bendera **Studio Kharis**.
3. Mencapai adopsi awal komunitas melalui GitHub Releases dengan umpan balik positif pada stabilitas audio dan desain UI.

### User Goals
1. Memutar musik secara lancar di latar belakang tanpa gangguan iklan dan tanpa wajib langganan Premium.
2. Membawa seluruh koleksi playlist dan *Liked Songs* dari YouTube Music maupun Spotify ke dalam satu pustaka terpadu.
3. Menikmati pengalaman visual yang tenang dan personal dengan tema pastel Material You serta lirik berjalan *real-time*.

### Success Metrics (Detailed)

| Metric | Baseline | Target | Timeframe | Measurement Method |
|--------|----------|--------|-----------|-------------------|
| Time-to-First-Audio (Streaming) | N/A | < 2,5 detik | v1.0 Launch | Benchmark log ExoPlayer (`STATE_READY`) |
| Akurasi Matching Playlist Spotify | N/A | $\ge 90\%$ cocok | v1.0 Launch | Uji coba 100 lagu lintas genre (Pop, Indie, J-Pop, K-Pop) |
| Frame Rate UI (Scroll & Lyrics) | N/A | Stabil 60 FPS | v1.0 Launch | Android GPU Profiling / Frame Metrics |
| Crash-Free Session Rate | N/A | $\ge 99\%$ | 30 hari pasca-rilis | Analisis crash log lokal & GitHub Issues |

### Non-Goals (Out of Scope)
- Tidak meng-*host* atau mendistribusikan file musik berhak cipta di server sendiri.
- Tidak mendukung distribusi melalui Google Play Store atau Apple App Store (hanya *sideload* APK).
- Tidak menyertakan dukungan iOS, Desktop, Android TV, *SponsorBlock*, *Share Lyric Card*, *Local Listening Stats*, atau pemutar file lokal (MP3/FLAC) pada rilis v1.0.

---

## User Personas & Use Cases

### Primary Persona: Pendengar Harian & Migrator Spotify
- **Role:** Pelajar / Mahasiswa / Pekerja Muda pengguna Android
- **Goals:** Mendengarkan playlist Spotify dan lagu favorit YouTube Music saat belajar, bekerja, atau di perjalanan tanpa iklan dan hemat kuota.
- **Pain Points:** Aplikasi resmi boros kuota/RAM, iklan mengganggu fokus, dan fitur pemutaran layar mati dikunci di balik *paywall*.
- **Technical Proficiency:** Intermediate (terbiasa mengunduh dan memasang APK dari GitHub).
- **Context:** Dipakai harian melalui *earphone*/TWS saat *commuting*, belajar, atau sebelum tidur.

### Secondary Persona: Android & Material You Enthusiast
- **Role:** Penggemar kustomisasi UI Android dan perangkat lunak *open-source*
- **Goals:** Mendapatkan pemutar musik yang menyatu dengan estetika Android 12–15 (*Dynamic Color*, *Squiggly Progress Bar*, mode AMOLED) dengan kontrol audio lengkap.
- **Pain Points:** Banyak aplikasi pihak ketiga memiliki UI yang kaku, warna terlalu mencolok, atau notifikasi media yang tidak sesuai standar Android modern.
- **Technical Proficiency:** Advanced.
- **Context:** Suka mengeksplorasi pengaturan tema, *audio tweaks*, dan kualitas *stream*.

### Key Use Cases

#### Use Case 1: Impor Playlist Spotify dan Pemutaran Instan
**Actor:** Pendengar Harian & Migrator Spotify  
**Preconditions:** Pengguna memiliki koneksi internet dan akun/tautan playlist Spotify.  
**Flow:**
1. Pengguna membuka tab **Library** dan menekan tombol **Sync / Import Spotify**.
2. Pengguna login melalui *in-app WebView* Spotify atau menempelkan tautan playlist publik.
3. Sistem membaca daftar judul lagu, artis, dan durasi, lalu menyimpannya ke database lokal (Room).
4. Pengguna mengetuk salah satu lagu di playlist tersebut.
5. Sistem mencocokkan lagu ke `videoId` YouTube Music, menyelesaikan URL *stream* audio melalui `ResolvingDataSource`, dan memutar audio langsung di *background*.

**Expected Outcome:** Seluruh lagu dari playlist Spotify masuk ke Sonora dan dapat diputar mulus tanpa akun Spotify Premium.  
**Edge Cases:** Jika lagu tidak ditemukan kecocokan persis (misalnya rilisan eksklusif), sistem menandai lagu tersebut dan menyediakan opsi pencarian manual cepat.

#### Use Case 2: Kustomisasi Tema Pastel & Membaca Lirik Berjalan
**Actor:** Android & Material You Enthusiast  
**Preconditions:** Sebuah lagu sedang diputar di layar *Now Playing*.  
**Flow:**
1. Pengguna membuka *Settings > Appearance* dan memilih warna kustom melalui *Color Picker* (atau mengaktifkan *Artwork Dynamic Color* khusus *Now Playing*).
2. Sistem menerapkan algoritma `PaletteStyle.TonalSpot` sehingga warna UI berubah menjadi nuansa pastel yang lembut.
3. Pengguna kembali ke layar *Now Playing* dan mengetuk tombol **Lyrics**.
4. Sistem mengambil lirik dari LRCLIB/YouTube Music dan menyorot baris lirik secara *real-time*.
5. Pengguna mengetuk salah satu baris lirik di tengah lagu; sistem langsung memindahkan posisi audio ke detik tersebut.

**Expected Outcome:** Tampilan berubah halus tanpa merusak kontras teks, dan lirik sinkron dengan vokal.  
**Edge Cases:** Jika lirik tersinkronisasi tidak tersedia, sistem otomatis menampilkan lirik statis (*plain lyrics*) atau pesan "Lirik tidak tersedia".

---

## Product Requirements

### Functional Requirements

#### Must Have (P0) - MVP (v1.0)
1. **Core Audio Player & Background Service**
   - **Description:** Pemutar audio berbasis AndroidX Media3 (ExoPlayer) di dalam `MediaSessionService` dengan resolusi URL dinamis (`ResolvingDataSource`) berdasarkan `videoId`.
   - **User Story:** As a pendengar harian, I want musik tetap berjalan mulus saat layar mati dan tidak error saat dilanjutkan keesokan harinya so that pengalaman dengar tidak terputus.
   - **Acceptance Criteria:**
     - [ ] Audio tetap menyala saat layar terkunci atau berpindah aplikasi.
     - [ ] Kontrol notifikasi *lock screen* dan tombol headset Bluetooth (*Play/Pause/Next/Prev*) berfungsi.
     - [ ] Melanjutkan lagu setelah jeda > 6 jam tidak menghasilkan error `403 Forbidden`.

2. **Beranda Dinamis & Pencarian Terfilter (YouTube Music)**
   - **Description:** Tab Home berisi *Quick Picks*, *Recently Played*, dan *Moods & Genres*, serta tab Search dengan *search suggestion*, riwayat lokal, dan filter (*All*, *Songs*, *Albums*, *Artists*, *Playlists*).
   - **User Story:** As a pengguna, I want mencari lagu, album, atau artis dengan cepat so that saya langsung menemukan musik yang diinginkan.
   - **Acceptance Criteria:**
     - [ ] Hasil pencarian terpisah akurat sesuai chip filter yang aktif.
     - [ ] Riwayat pencarian tersimpan lokal dan dapat dihapus satu per satu atau sekaligus.

3. **Sinkronisasi Akun Google & Impor Playlist Spotify**
   - **Description:** Login akun Google untuk sinkronisasi pustaka YouTube Music, serta login web/impor tautan Spotify untuk menarik daftar playlist dan mencocokkannya ke katalog audio YouTube Music.
   - **User Story:** As a migrator Spotify, I want memindahkan playlist Spotify saya ke Sonora tanpa akun Premium so that saya tidak perlu membuat ulang playlist dari nol.
   - **Acceptance Criteria:**
     - [ ] Login Google memuat *Liked Songs* dan playlist YouTube Music pengguna.
     - [ ] Impor Spotify berhasil mencocokkan $\ge 90\%$ lagu ke trek audio YouTube Music.

4. **Lirik Tersinkronisasi (*Synced Lyrics*)**
   - **Description:** Tampilan lirik *full-screen* yang tersinkronisasi dengan durasi lagu dari LRCLIB / YouTube Music.
   - **User Story:** As a pendengar harian, I want melihat lirik yang berjalan otomatis mengikuti lagu so that saya bisa ikut bernyanyi dengan nyaman.
   - **Acceptance Criteria:**
     - [ ] Baris lirik aktif tersorot dan menggulir otomatis sesuai posisi lagu.
     - [ ] Mengetuk baris lirik langsung menggeser pemutaran ke *timestamp* baris tersebut.

5. **Tema Pastel Material You & Kustomisasi Warna**
   - **Description:** Warna default *Mist Blue* (`#5C7699`) berbasis `PaletteStyle.TonalSpot`, *System Dynamic Color*, *Preset Pastel*, *Custom Color Picker*, *toggle* *Artwork Dynamic Color* pada *Now Playing*, serta mode *Light*, *Dark*, dan *AMOLED Pure Black*.
   - **User Story:** As a penggemar kustomisasi, I want mengatur warna pastel aplikasi sesuai selera saya so that tampilan aplikasi terasa personal dan nyaman di mata.
   - **Acceptance Criteria:**
     - [ ] Warna kustom apa pun otomatis diredam menjadi palet pastel dengan kontras teks terbaca.
     - [ ] Pengaturan tema tersimpan persisten di Jetpack DataStore.

6. **Manajemen Antrean, *Smart Caching*, *Offline Downloads*, & *Audio Tweaks***
   - **Description:** Antrean *drag-and-drop*, *Auto-Radio*, *SimpleCache* otomatis, unduh luring manual, *Audio Normalization*, *Skip Silence*, *Gapless Playback*, *Crossfade*, *Squiggly Progress Bar*, dan *Sleep Timer*.
   - **User Story:** As a pengguna, I want menghemat kuota saat memutar ulang lagu dan menyetel pengatur waktu tidur so that aplikasi praktis dipakai di segala situasi.
   - **Acceptance Criteria:**
     - [ ] Lagu yang sudah diunduh atau ter-cache penuh dapat diputar dalam *Airplane Mode*.
     - [ ] *Sleep Timer* menghentikan pemutaran tepat waktu atau setelah lagu selesai.

#### Should Have (P1) - Post-Launch (v1.5)
1. **SponsorBlock untuk Musik**
   - **Description:** Otomatis melompati bagian *non-music* (intro panjang, dialog MV, outro hening) pada trek yang bersumber dari video musik YouTube.
   - **User Story:** As a pendengar, I want aplikasi melewati bagian non-musik pada MV so that alur mendengarkan tidak terganggu.
   - **Acceptance Criteria:**
     - [ ] Segmen *non-music* terdeteksi via API SponsorBlock dan otomatis dilewati saat opsi aktif.

2. **Local Listening Stats (Mini Wrapped)**
   - **Description:** Halaman statistik pribadi dari database Room lokal (artis teratas, lagu teratas, total durasi dengar).
   - **User Story:** As a pengguna, I want melihat statistik dengar saya kapan saja so that saya tidak perlu menunggu akhir tahun.
   - **Acceptance Criteria:**
     - [ ] Menampilkan ringkasan mingguan, bulanan, dan sepanjang waktu secara akurat.

#### Nice to Have (P2) - Future Consideration (v2.0)
1. **Share Lyric Card & Pemutar File Lokal (MP3/FLAC)**
   - **Description:** Ekspor kutipan lirik menjadi gambar estetik Material You untuk dibagikan ke media sosial, serta pemindaian file audio lokal di memori internal HP.
   - **User Story:** As a pengguna, I want membagikan potongan lirik favorit dan memutar file MP3 lokal saya di aplikasi yang sama so that semua kebutuhan musik terpusat di Sonora.
   - **Acceptance Criteria:**
     - [ ] Kartu lirik dapat diekspor dalam format PNG beresolusi tinggi.
     - [ ] File MP3/FLAC lokal terbaca beserta metadata ID3-nya.

### Non-Functional Requirements

#### Performance
- *Cold start* aplikasi hingga tampilan Home siap < 1,5 detik pada perangkat kelas menengah.
- *Time-to-first-audio* < 2,5 detik (jaringan 5 Mbps) dan < 300 ms (*cache hit*).
- *Frame rate* stabil 60 FPS saat menggulir daftar panjang dan animasi lirik.

#### Security & Privacy
- Seluruh lalu lintas jaringan wajib menggunakan HTTPS/TLS.
- *Cookie* sesi Google dan Spotify disimpan secara lokal menggunakan `EncryptedSharedPreferences` (Android Keystore) dan tidak pernah dikirim ke server pihak ketiga selain penyedia aslinya.
- Log diagnostik lokal wajib menyaring (*redact*) seluruh token dan informasi identitas pribadi (PII).

#### Scalability
- Seluruh pemrosesan berjalan *on-device* (arsitektur terdesentralisasi di sisi klien), sehingga penambahan jumlah pengguna tidak membebani infrastruktur server pengembang.

#### Accessibility
- Kontras warna teks dan latar pada seluruh preset pastel serta warna kustom memenuhi standar **WCAG AA** (minimal rasio 4.5:1 untuk teks normal).
- Seluruh tombol ikon kontrol pemutar dilengkapi `contentDescription` untuk dukungan *TalkBack* (*screen reader*).

#### Browser/Platform Support
- Mendukung **Android 8.0 (API 26)** hingga **Android 15 (API 35)** pada arsitektur `arm64-v8a` dan `armeabi-v7a`.
- Fitur *System Dynamic Color* aktif otomatis pada Android 12 (API 31) ke atas.

---

## User Experience & Design

### User Flow Diagram
Struktur navigasi utama menggunakan 3 tab (*Bottom Navigation Bar*) dengan layar *overlay*:

    [App Launch] -> [Bottom Nav: Home | Search | Library]
                         |
                         +-- Floating Mini Player (Swipe Left/Right: Prev/Next)
                         |        +-- Tap/Drag Up -> [Full-Screen Now Playing]
                         |                              +-- Synced Lyrics (Tap line to seek)
                         |                              +-- Queue (Drag & Drop / Auto-Radio)
                         |                              +-- Audio Tweaks & Sleep Timer
                         +-- Top App Bar -> [Settings > Appearance / Storage / Accounts]

### Wireframes/Mockups
- **Default Theme:** *Mist Blue* (`#5C7699`) dengan sudut kartu membulat (*rounded corners*), *tonal elevation* (tanpa bayangan gelap berat), dan tipografi ekspresif Material 3.
- **Now Playing:** *Cover* album besar, *Squiggly Progress Bar* (bergelombang saat *play*, lurus saat *pause*), dan 3 tombol akses cepat (*Lyrics*, *Queue*, *More*) di bagian bawah.

### Key Interactions
1. **Swipe Mini Player**
   - **Trigger:** Pengguna menggeser *Floating Mini Player* ke kiri atau kanan.
   - **Behavior:** Sistem langsung berpindah ke lagu berikutnya atau sebelumnya di antrean.
   - **Feedback:** Animasi geser halus pada judul/cover disertai *haptic feedback* ringan.
2. **Tap-to-Seek Lyrics**
   - **Trigger:** Pengguna mengetuk salah satu baris lirik pada layar *Synced Lyrics*.
   - **Behavior:** ExoPlayer melompat ke *timestamp* baris lirik tersebut.
   - **Feedback:** Baris yang diketuk langsung tersorot terang dan bergulir ke posisi fokus.
3. **Audio Becoming Noisy**
   - **Trigger:** Kabel *earphone* dicabut atau koneksi Bluetooth TWS terputus.
   - **Behavior:** Sistem langsung menjeda pemutaran audio.
   - **Feedback:** Status tombol berubah ke *Pause* dan *Squiggly Progress Bar* melurus.

### Design Principles for This Product
- **Pastel & Tenang:** Warna tidak boleh menyilaukan mata; algoritma `TonalSpot` menjaga harmoni visual bahkan untuk warna kustom.
- **Minimal Ketukan:** Lagu dapat diputar maksimal dalam 2 ketukan dari layar Home atau Search.
- **Tangguh saat Luring:** Status jaringan terputus ditangani dengan halus tanpa layar kosong atau *crash*.

---

## Technical Specifications

### System Architecture
Menggunakan arsitektur **MVVM + Clean Architecture** (`ui` -> `domain` -> `data`) dengan *dependency injection* **Dagger Hilt**:
- **UI Layer:** Jetpack Compose, Material 3, MaterialKolor, Coil 3.
- **Audio Layer:** AndroidX Media3 (ExoPlayer, `MediaSessionService`, `ResolvingDataSource`, `CacheDataSource` / `SimpleCache`).
- **Data Layer:** Ktor Client + Kotlinx Serialization (InnerTube, Spotify Web Session, LRCLIB), Room Database, Jetpack DataStore, `EncryptedSharedPreferences`.

### Data Model
Entitas utama pada database lokal **Room**:
- `SongEntity`: `videoId` (PK), `title`, `artist`, `album`, `durationMs`, `thumbnailUrl`, `isLiked`, `isDownloaded`, `localFilePath`.
- `PlaylistEntity`: `playlistId` (PK), `name`, `source` (`LOCAL`, `YTMUSIC`, `SPOTIFY`), `externalId`, `coverUrl`, `createdAt`.
- `PlaylistSongCrossRef`: Relasi *many-to-many* antara `PlaylistEntity` dan `SongEntity` beserta `position`.
- `SearchHistoryEntity`: `query` (PK), `timestamp`.

### API Requirements

#### Endpoints Needed (External / Client-Side)
| Endpoint | Method | Purpose | Request | Response |
|----------|--------|---------|---------|----------|
| InnerTube `/youtubei/v1/browse` | POST | Memuat beranda, playlist, dan detail album/artis | Context JSON (`WEB_REMIX` / `ANDROID_MUSIC`) | JSON katalog beranda/pustaka |
| InnerTube `/youtubei/v1/search` | POST | Pencarian lagu, album, artis, playlist | Query + Filter params | JSON daftar hasil pencarian |
| InnerTube `/youtubei/v1/player` | POST | Mengambil URL *adaptive audio stream* | `videoId` | JSON metadata & URL Opus/M4A |
| Spotify Internal Web / GraphQL | GET/POST | Membaca daftar playlist & *Liked Songs* | Session Cookie (`sp_dc`) | JSON daftar metadata lagu |
| LRCLIB `/api/get` | GET | Mengambil lirik tersinkronisasi | `track_name`, `artist_name`, `duration` | JSON berisi `syncedLyrics` (LRC) & `plainLyrics` |

### Third-Party Integrations
- **YouTube Music (InnerTube):** Mesin katalog & *streaming* audio utama; autentikasi opsional via *cookie* akun Google.
- **Spotify Web Session:** Pengambilan metadata playlist/lagu via *in-app WebView* (`sp_dc`) atau parsing tautan publik.
- **LRCLIB:** Penyedia lirik tersinkronisasi terbuka tanpa perlu API key.

### Technical Constraints
- Proyek wajib dapat dikompilasi penuh melalui CLI (`./gradlew assembleDebug` / `installDebug`) menggunakan Android Command-Line Tools tanpa Android Studio.
- URL *stream* YouTube kedaluwarsa dalam $\pm 6$ jam sehingga tidak boleh disimpan permanen di database.

### Analytics & Tracking

#### Events to Track (Lokal / Privasi Utama)
Sonora tidak mengirim telemetri analitik ke server eksternal. Pencatatan hanya dilakukan secara lokal untuk fitur pengguna dan *debugging*:

| Event Name | Trigger | Properties | Purpose |
|------------|---------|------------|---------|
| `track_played_local` | Lagu diputar > 30 detik | `videoId`, `durationPlayed`, `timestamp` | Mengisi *Recently Played* dan fondasi *Listening Stats* (v1.5) |
| `playback_error_local` | ExoPlayer gagal memutar | `errorCode`, `networkState` (tanpa PII) | Membantu pengguna mengekspor log saat melapor *bug* |

---

## Go-to-Market Strategy

### Launch Plan
- **Beta/Alpha Testing:** Uji coba internal pada perangkat Android fisik selama 2 minggu untuk validasi *background playback*, *matching* Spotify, dan *caching*.
- **Phased Rollout:** Rilis `v1.0.0-beta` di GitHub Releases untuk umpan balik awal, diikuti rilis stabil `v1.0.0`.
- **Launch Date:** Q1 2027.
- **Launch Channels:** GitHub Releases (dengan *checksum* SHA-256), halaman portofolio Studio Kharis, dan komunitas Android/open-source.

### Marketing & Positioning
- **Value Proposition:** Pemutar musik Android *native* bergaya Material You pastel yang menggabungkan katalog bebas iklan YouTube Music, playlist Spotify-mu, dan lirik berjalan dalam satu aplikasi ringan.
- **Key Messages:**
  - *Untuk Migrator Spotify:* "Bawa semua playlist Spotify-mu dan putar bebas iklan tanpa perlu akun Premium."
  - *Untuk Android Enthusiast:* "Dibangun 100% *native* dengan Kotlin, Media3, dan Material You pastel yang bisa kamu kustomisasi sesuka hati."
- **Marketing Channels:** GitHub README yang rapi dengan *screenshot* UI, devlog, dan posting komunitas teknologi.

### Sales Enablement (if B2B)
*Not Applicable (N/A)* — Sonora adalah proyek aplikasi konsumen gratis dan *open-source*.

### Support & Documentation
- **User Documentation:** Panduan instalasi APK (*sideload*), cara impor playlist Spotify, dan FAQ pada `README.md` repositori GitHub.
- **Support Channels:** Pelaporan *bug* dan permintaan fitur melalui *GitHub Issues*.

---

## Dependencies & Risks

### Dependencies
| Dependency | Owner | Status | Impact if Delayed | Mitigation |
|------------|-------|--------|-------------------|------------|
| Setup CLI Android SDK & Gradle | Kharis | On Track | Menghambat kompilasi awal | Gunakan JDK 17/21 jika JDK 25 bentrok dengan versi AGP |
| Modul Ekstraktor InnerTube | Kharis | Planned | Audio tidak bisa di-stream | Isolasi modul ekstraktor agar mudah diganti/diperbarui |
| API LRCLIB | Eksternal | Active | Lirik berjalan tidak muncul | Sediakan *fallback* ke lirik bawaan YouTube Music |

### Risks & Mitigation

#### High Risk
1. **Perubahan Protokol / Pembatasan Endpoint YouTube Music & Spotify**
   - **Probability:** High
   - **Impact:** High
   - **Mitigation:** Isolasi seluruh logika *parsing* jaringan di lapisan `data` (terpisah dari UI dan Player) sehingga perbaikan hanya butuh pembaruan cepat pada satu modul.
   - **Owner:** Kharis Destian Maulana

#### Medium Risk
1. **Ketidakcocokan Hasil Matching Lagu Spotify ke YouTube Music**
   - **Probability:** Medium
   - **Impact:** Medium
   - **Mitigation:** Gunakan skor pencocokan berbasis judul + artis + toleransi durasi ($\pm 5$ detik) dengan prioritas pada *Official Audio / Topic*, plus opsi ganti trek manual.
   - **Owner:** Kharis Destian Maulana

2. **Pemutaran Dimatikan oleh Optimasi Baterai OEM Android**
   - **Probability:** Medium
   - **Impact:** High
   - **Mitigation:** Gunakan `MediaSessionService` (*Foreground Service*) sesuai standar Media3 dan sediakan pintasan pengaturan *Ignore Battery Optimizations* di menu Settings.
   - **Owner:** Kharis Destian Maulana

### Open Questions
- [ ] Apakah Gradle/AGP terbaru berjalan mulus di JDK 25 yang terpasang di macOS, atau perlu *downgrade* ke JDK 21?
- [ ] Berapa batas default ukuran *Smart Cache* (`SimpleCache`) yang paling ideal (500 MB vs 1 GB)?

---

## Timeline & Milestones

### Development Phases

| Phase | Timeline | Key Deliverables | Owner |
|-------|----------|------------------|-------|
| **Phase 1: Foundation & POC** | Minggu 1–2 | Setup Gradle CLI, Media3 ExoPlayer, `MediaSessionService`, POC pemutaran 1 lagu *background* | Kharis |
| **Phase 2: Core Data & Streaming** | Minggu 3–5 | Modul InnerTube (Home, Search, Stream), `ResolvingDataSource`, Room DB, `SimpleCache` | Kharis |
| **Phase 3: Material You UI & Lyrics** | Minggu 6–8 | 3 Tab navigasi, Tema *Mist Blue* + Custom Color, *Now Playing*, *Squiggly Bar*, *Synced Lyrics* | Kharis |
| **Phase 4: Sync, Tweaks & QA** | Minggu 9–11 | Login Google, Impor Spotify, *Offline Download*, *Audio Tweaks*, pengujian menyeluruh di HP | Kharis |
| **Beta & Launch v1.0** | Minggu 12 | Rilis `v1.0.0-beta` & `v1.0.0` di GitHub Releases beserta dokumentasi | Kharis |

### Key Milestones
- **M1 (POC Validated):** Minggu 2 - Audio dari `videoId` YouTube Music berhasil diputar di *background* pada HP fisik via `adb`.
- **M2 (Alpha Internal):** Minggu 8 - UI Material You pastel lengkap dengan pencarian, pemutaran, dan lirik berjalan.
- **M3 (Public Release v1.0):** Minggu 12 - APK stabil siap unduh di GitHub Releases.

---

## Resources & Team

### Core Team
- **Product Manager:** Kharis Destian Maulana
- **Engineering Lead:** Kharis Destian Maulana
- **Design Lead:** Kharis Destian Maulana
- **QA Lead:** Kharis Destian Maulana

### Budget
- **Development:** Rp0 (Pengembangan mandiri menggunakan tools *open-source*)
- **Design:** Rp0 (Material 3 & Figma)
- **Third-party Services:** Rp0 (Client-side / tanpa biaya server)
- **Total:** Rp0

---

## Post-Launch Plan

### Success Criteria Check-in Schedule
- **Week 1:** Evaluasi *crash log*, stabilitas *endpoint* InnerTube, dan keberhasilan instalasi di berbagai versi Android.
- **Week 4:** Evaluasi akurasi *matching* playlist Spotify dan umpan balik UX tema pastel.
- **Week 12:** Penentuan prioritas rilis **v1.5** (*SponsorBlock* dan *Local Listening Stats*).

### Iteration Plan
- **Feedback Collection:** Melalui *GitHub Issues* dan *Discussions*.
- **Update Cadence:** *Hotfix* cepat jika terjadi perubahan *endpoint* YouTube/Spotify; rilis fitur minor setiap 1–2 bulan.

### Learning Goals
- Menguasai arsitektur produksi Android *native* dengan Kotlin, Jetpack Compose, dan AndroidX Media3.
- Memahami optimalisasi performa audio, *caching*, dan manajemen *lifecycle* *Foreground Service* di Android modern.

---

## Appendix

### References
- `SRS.md` — Software Requirements Specification for Sonora v0.1
- Material Design 3 Guidelines: https://m3.material.io/
- AndroidX Media3 Documentation: https://developer.android.com/media/media3
- LRCLIB API: https://lrclib.net/docs

### Changelog
| Date | Version | Changes | Author |
|------|---------|---------|--------|
| 2026-11-29 | 1.0 | Initial PRD draft untuk Sonora v1.0 | Kharis Destian Maulana |

### Stakeholder Approvals
- [ ] Engineering Lead - Kharis Destian Maulana - [Date]
- [ ] Design Lead - Kharis Destian Maulana - [Date]
- [ ] Marketing Lead - Kharis Destian Maulana - [Date]
- [ ] Executive Sponsor - Kharis Destian Maulana - [Date]