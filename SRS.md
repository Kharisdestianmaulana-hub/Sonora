# Software Requirements Specification
## For Sonora

Version 0.1  
Prepared by Kharis Destian Maulana  
Studio Kharis  
2026-11-29

## Table of Contents
* [1. Introduction](#1-introduction)
    * [1.1 Document Purpose](#11-document-purpose)
    * [1.2 Product Scope](#12-product-scope)
    * [1.3 Definitions, Acronyms, and Abbreviations](#13-definitions-acronyms-and-abbreviations)
    * [1.4 References](#14-references)
    * [1.5 Document Overview](#15-document-overview)
* [2. Product Overview](#2-product-overview)
    * [2.1 Product Perspective](#21-product-perspective)
    * [2.2 Product Functions](#22-product-functions)
    * [2.3 Product Constraints](#23-product-constraints)
    * [2.4 User Characteristics](#24-user-characteristics)
    * [2.5 Assumptions and Dependencies](#25-assumptions-and-dependencies)
    * [2.6 Apportioning of Requirements](#26-apportioning-of-requirements)
* [3. Requirements](#3-requirements)
    * [3.1 External Interfaces](#31-external-interfaces)
    * [3.2 Functional](#32-functional)
    * [3.3 Quality of Service](#33-quality-of-service)
    * [3.4 Compliance](#34-compliance)
    * [3.5 Design and Implementation](#35-design-and-implementation)
    * [3.6 AI/ML](#36-aiml)
* [4. Verification](#4-verification)
* [5. Appendixes](#5-appendixes)

## Revision History

| Name | Date | Reason For Changes | Version |
|------|------|--------------------|---------|
| Kharis Destian Maulana | 2026-11-29 | Inisialisasi dokumen SRS untuk Sonora v0.1 | 0.1 |

## 1. Introduction

Dokumen ini mendefinisikan spesifikasi kebutuhan perangkat lunak untuk **Sonora**, sebuah aplikasi pemutar dan *streaming* musik Android *native* bergaya Material You. Dokumen ini mencakup ruang lingkup produk, batasan sistem, kebutuhan fungsional dan non-fungsional, serta matriks verifikasi yang menjadi acuan selama siklus pengembangan.

### 1.1 Document Purpose
Dokumen SRS ini bertujuan untuk menetapkan spesifikasi kebutuhan fungsional dan non-fungsional aplikasi **Sonora v1.0** secara terukur dan tidak ambigu. Dokumen ini ditujukan bagi tim pengembang (*engineering*) sebagai acuan perancangan arsitektur dan implementasi, serta bagi penguji (*QA*) sebagai dasar pembuatan kasus uji. SRS ini menjelaskan *apa* yang harus dilakukan oleh sistem, bukan detail implementasi baris kode.

### 1.2 Product Scope
**Sonora (v1.0)** adalah aplikasi *streaming* musik Android *native* (`com.sonora.music`) yang memanfaatkan ekosistem YouTube Music sebagai mesin audio utama serta menyediakan sinkronisasi pustaka dari Spotify tanpa memerlukan langganan Premium. Aplikasi ini dirancang menggunakan desain **Material You (Material 3)** bernuansa pastel dengan warna default *Mist Blue* (`#5C7699`) yang dapat dikustomisasi penuh oleh pengguna, serta dilengkapi lirik berjalan (*synced lyrics*) dan *smart caching*.

* **Inklusi (v1.0):** Pemutaran audio *background* bebas iklan, beranda & pencarian YouTube Music, login akun Google/YouTube Music, impor/sinkronisasi playlist Spotify (metadata), lirik tersinkronisasi, kustomisasi tema pastel Material You, manajemen antrean, *smart caching*, *offline download*, dan *audio tweaks*.
* **Eksklusi (v1.0):** Integrasi *SponsorBlock*, *Share Lyric Card*, *Local Listening Stats*, pemutar file lokal (MP3/FLAC), serta dukungan platform iOS, Desktop, dan Android TV.

### 1.3 Definitions, Acronyms, and Abbreviations

| Term | Definition |
|------|------------|
| ADB | Android Debug Bridge - Alat baris perintah untuk berkomunikasi dan memasang aplikasi pada perangkat Android |
| API | Application Programming Interface - Kumpulan definisi dan protokol untuk integrasi antar komponen perangkat lunak |
| APK | Android Package Kit - Format paket distribusi aplikasi untuk sistem operasi Android |
| DRM | Digital Rights Management - Teknologi proteksi hak cipta untuk membatasi akses media digital |
| InnerTube | Protokol API internal milik YouTube/YouTube Music untuk mengambil metadata dan *stream* media |
| LRCLIB | Layanan penyedia lirik tersinkronisasi (*time-synced lyrics*) bersifat terbuka |
| Material You | Sistem desain Material Design 3 dari Google yang mendukung ekstraksi warna dinamis (*Dynamic Color*) |
| Media3 | Pustaka multimedia modern AndroidX yang mencakup ExoPlayer dan `MediaSessionService` |
| SRS | Software Requirements Specification - Dokumen spesifikasi kebutuhan perangkat lunak |
| UI | User Interface - Antarmuka visual tempat pengguna berinteraksi dengan aplikasi |

### 1.4 References

| Title | Author/Owner | Version / Date | Location / URL | Type |
|-------|--------------|----------------|----------------|------|
| Product Requirements Document - Sonora | Kharis Destian Maulana | 1.0 / 2026-11-29 | `PRD.md` | Normative |
| Design System Specification - Sonora | Kharis Destian Maulana | 1.0 / 2026-11-29 | `Design_System.md` | Normative |
| Material Design 3 Guidelines | Google | Latest (2026) | https://m3.material.io/ | Normative |
| AndroidX Media3 Documentation | Google Android | 1.x | https://developer.android.com/media/media3 | Normative |
| LRCLIB API Documentation | LRCLIB | v1 | https://lrclib.net/docs | Informative |
| BitChord Architecture Reference | kushagrasinghx | v1.10 (2026) | https://github.com/kushagrasinghx/BitChord | Informative |

### 1.5 Document Overview
Dokumen ini disusun dalam lima bagian utama: **Bagian 1 (Introduction)** menjelaskan tujuan dan ruang lingkup; **Bagian 2 (Product Overview)** memaparkan konteks produk, fungsi tingkat tinggi, batasan, dan pembagian rilis; **Bagian 3 (Requirements)** merinci seluruh kebutuhan antarmuka, fungsional, kualitas layanan, kepatuhan, dan desain; **Bagian 4 (Verification)** memetakan metode pengujian tiap kebutuhan; serta **Bagian 5 (Appendixes)** menyajikan referensi palet warna dan ringkasan teknologi. Setiap perubahan spesifikasi dicatat pada tabel *Revision History*.

## 2. Product Overview

### 2.1 Product Perspective
Sonora adalah produk baru yang dikembangkan secara independen sebagai klien musik Android *native* dengan arsitektur *hybrid*. Sonora tidak meng-*host* file audio sendiri, melainkan bertindak sebagai antarmuka pemutar yang menghubungkan *endpoint* internal YouTube Music (InnerTube) untuk pemutaran audio, autentikasi sesi web Spotify untuk pembacaan metadata playlist, serta layanan lirik eksternal (LRCLIB) untuk lirik berjalan. Seluruh data preferensi, riwayat, dan *cache* disimpan secara lokal di perangkat pengguna.

### 2.2 Product Functions
* **Discovery & Search:** Menampilkan beranda dinamis (*Quick Picks*, *Recently Played*, *Moods & Genres*) dan pencarian terfilter (*Songs*, *Albums*, *Artists*, *Playlists*).
* **Account & Playlist Sync:** Login akun Google untuk sinkronisasi pustaka YouTube Music, serta login/impor playlist Spotify yang otomatis dicocokkan ke katalog audio YouTube Music.
* **Ad-Free Background Playback:** Pemutaran audio *stream* langsung (Opus/M4A) di latar belakang tanpa iklan dengan dukungan kontrol notifikasi dan perangkat Bluetooth.
* **Queue & Auto-Radio:** Pengelolaan antrean (*drag-and-drop*, *shuffle*, *repeat*) dan pemutaran otomatis lagu serupa saat antrean berakhir.
* **Synced Lyrics:** Menampilkan lirik berjalan *real-time* yang dapat diketuk untuk melompat ke detik lagu tertentu.
* **Material You Customization:** Tema pastel default *Mist Blue* (`#5C7699`), *System Dynamic Color*, *Artwork Dynamic Color*, *Custom Color Picker*, serta mode *Light*, *Dark*, dan *AMOLED Pure Black*.
* **Caching & Offline Mode:** Penyimpanan *cache* otomatis untuk pemutaran ulang hemat kuota dan fitur unduh manual untuk pemutaran luring.
* **Audio Tweaks:** *Audio Normalization*, *Skip Silence*, *Gapless Playback*, *Crossfade*, dan *Sleep Timer*.

### 2.3 Product Constraints
* **CON-01 (Platform & Tech Stack):** Aplikasi harus dibangun secara *native* untuk Android menggunakan bahasa **Kotlin**, **Jetpack Compose (Material 3)**, dan **AndroidX Media3**.
* **CON-02 (Kompatibilitas OS):** Aplikasi harus mendukung minimal **Android 8.0 (API 26)** dengan target kompilasi **Android 15 (API 35)**.
* **CON-03 (Tanpa SDK Berbayar Spotify):** Aplikasi tidak boleh bergantung pada Spotify App Remote SDK atau mewajibkan akun Spotify/YouTube Music Premium untuk pemutaran audio.
* **CON-04 (Distribusi Non-Store):** Karena menggunakan *endpoint* tidak resmi pihak ketiga, distribusi aplikasi dibatasi pada *sideload* APK (misalnya GitHub Releases) dan tidak ditargetkan untuk Google Play Store.
* **CON-05 (Lingkungan Pengembangan Ringan):** Proyek harus dapat dikompilasi dan dipasang sepenuhnya melalui *Command-Line Interface* (Gradle + Android Command-Line Tools) tanpa ketergantungan wajib pada Android Studio.

### 2.4 User Characteristics
* **Pendengar Harian (Casual Listener):** Pengguna Android yang menginginkan pemutar musik ringan, bebas iklan, dengan tampilan Material You yang estetik dan lirik berjalan untuk menemani aktivitas sehari-hari.
* **Pengguna Lintas Platform (Spotify Migrator):** Pengguna yang sudah memiliki banyak playlist di akun Spotify gratis dan ingin memutar seluruh koleksinya di satu aplikasi tanpa harus membuat ulang playlist secara manual.
* **Pengguna Kustomisasi (Android Enthusiast):** Pengguna yang memperhatikan estetika UI (*dynamic color*, mode AMOLED, warna pastel kustom) serta fitur kontrol audio seperti *gapless playback* dan *sleep timer*.

### 2.5 Assumptions and Dependencies
* **Ketersediaan Endpoint Eksternal:** Aplikasi bergantung pada ketersediaan *endpoint* internal YouTube Music (InnerTube), sesi web Spotify, dan API LRCLIB. Jika penyedia mengubah struktur protokol atau memperketat pembatasan IP, fitur ekstraksi memerlukan pembaruan kode.
* **Koneksi Internet:** Pengguna memiliki koneksi internet aktif untuk melakukan pencarian, sinkronisasi akun, *streaming* awal, dan pengunduhan lirik.
* **Perangkat Android:** Fitur *System Dynamic Color* hanya tersedia pada perangkat dengan Android 12 (API 31) ke atas; perangkat di bawahnya akan menggunakan warna default *Mist Blue* atau warna kustom.

### 2.6 Apportioning of Requirements

| Requirement Area | v1.0 (MVP) | v1.5 / v2.0 (Deferred) |
|------------------|------------|------------------------|
| Core Playback, Media3 Service & Caching | Included | - |
| YouTube Music Home, Search & Account Sync | Included | - |
| Spotify Playlist Login/Import & Matching | Included | - |
| Synced Lyrics (LRCLIB / YT Music) | Included | - |
| Material You Pastel Theme & Custom Color | Included | - |
| Offline Downloads & Audio Tweaks | Included | - |
| SponsorBlock (Skip Non-Music Sections) | Deferred | Included |
| Share Lyric Card (Image Export) | Deferred | Included |
| Local Listening Stats (Mini Wrapped) | Deferred | Included |
| Local Audio File Player (MP3/FLAC) | Deferred | Included |

## 3. Requirements

### 3.1 External Interfaces

#### 3.1.1 User Interfaces
* **ID:** REQ-INT-001
* **Title:** Navigasi Utama 3 Tab dan Layar Overlay
* **Statement:** Sistem *shall* menyediakan navigasi utama berbasis *Material 3 Bottom Navigation Bar* dengan tepat 3 tab (**Home**, **Search**, dan **Library**), dilengkapi *Floating Mini Player* di atas bilah navigasi serta layar *Now Playing* penuh (*modal/sheet*).
* **Rationale:** Menjaga struktur navigasi tetap ringkas, ergonomis untuk penggunaan satu tangan, dan konsisten dengan standar Material Design 3.
* **Acceptance Criteria:** Pengguna dapat berpindah antar 3 tab tanpa menghentikan audio, menggeser *Mini Player* kiri/kanan untuk mengganti lagu, dan mengetuk/menarik *Mini Player* untuk membuka layar *Now Playing*.
* **Verification Method:** Demonstration
* **More Information:** Mengacu pada CON-01 dan `Design_System.md`.

* **ID:** REQ-INT-002
* **Title:** Sistem Tema Pastel Material You dan Kustomisasi Warna
* **Statement:** Sistem *shall* menggunakan *Mist Blue* (`#5C7699`) dengan algoritma `PaletteStyle.TonalSpot` sebagai tema default, serta menyediakan pengaturan sumber warna (*Default*, *System Dynamic Color*, *Preset Pastel*, *Custom Color Picker*), *toggle* *Artwork Dynamic Color* khusus *Now Playing*, dan mode tema (*Follow System*, *Light*, *Dark*, *AMOLED Pure Black*).
* **Rationale:** Memberikan identitas visual pastel khas Material You yang nyaman dibaca dalam jangka panjang sekaligus kebebasan personalisasi bagi pengguna.
* **Acceptance Criteria:** Perubahan warna kustom atau *cover* album menghasilkan palet pastel dengan kontras teks yang terbaca jelas pada mode terang maupun gelap, serta tersimpan secara persisten setelah aplikasi ditutup.
* **Verification Method:** Demonstration
* **More Information:** Menggunakan library `MaterialKolor` pada Jetpack Compose.

#### 3.1.2 Hardware Interfaces
* **ID:** REQ-INT-003
* **Title:** Integrasi Perangkat Audio dan Kontrol Media Fisik
* **Statement:** Sistem *shall* merespons tombol kontrol media dari *headset* kabel/Bluetooth (*Play/Pause*, *Next*, *Previous*), menangani *Audio Focus* secara otomatis, dan menghentikan pemutaran (*auto-pause*) saat perangkat audio eksternal terputus (*Audio Becoming Noisy*).
* **Rationale:** Mencegah suara bocor ke *speaker* perangkat secara tiba-tiba dan memastikan kompatibilitas dengan aksesori audio harian.
* **Acceptance Criteria:** Mencabut *earphone* atau memutus koneksi Bluetooth langsung menjeda lagu dalam waktu kurang dari $500\text{ ms}$; notifikasi suara dari aplikasi lain menurunkan volume sementara (*ducking*).
* **Verification Method:** Test
* **More Information:** Diimplementasikan melalui konfigurasi `AudioAttributes` dan `setHandleAudioBecomingNoisy(true)` pada ExoPlayer.

#### 3.1.3 Software Interfaces
* **ID:** REQ-INT-004
* **Title:** Integrasi Protokol InnerTube YouTube Music
* **Statement:** Sistem *shall* berkomunikasi dengan *endpoint* internal YouTube Music melalui klien HTTP (Ktor) untuk mengambil katalog beranda, hasil pencarian, metadata lagu, dan URL *stream* audio adaptif (Opus/M4A).
* **Rationale:** Menyediakan sumber audio utama yang luas dan bebas iklan tanpa ketergantungan pada aplikasi YouTube Music resmi.
* **Acceptance Criteria:** Permintaan pencarian dan pemutaran mengembalikan data JSON yang valid dan URL *stream* audio yang dapat didekode oleh ExoPlayer.
* **Verification Method:** Test
* **More Information:** Mengacu pada CON-03.

* **ID:** REQ-INT-005
* **Title:** Integrasi Sesi Web Spotify (Metadata) dan LRCLIB (Lirik)
* **Statement:** Sistem *shall* menyediakan autentikasi sesi web Spotify melalui *in-app WebView* (atau impor tautan playlist publik) untuk membaca daftar *Liked Songs* dan *Playlist*, serta terhubung ke API LRCLIB untuk mengambil lirik berformat LRC.
* **Rationale:** Memungkinkan pengguna memindahkan koleksi Spotify tanpa akun Premium dan menampilkan lirik tersinkronisasi sejak versi pertama.
* **Acceptance Criteria:** Seluruh judul lagu dan artis dari playlist Spotify berhasil masuk ke database lokal Room, dan permintaan lirik mengembalikan baris lirik beserta *timestamp* yang sesuai.
* **Verification Method:** Test
* **More Information:** Audio lagu dari playlist Spotify tidak diambil dari server Spotify, melainkan dicocokkan ke YouTube Music.

### 3.2 Functional

* **ID:** REQ-FUNC-001
* **Title:** Resolusi Stream Audio Dinamis dan Pemutaran Latar Belakang
* **Statement:** Sistem *shall* menyimpan hanya `videoId` di antrean, menyelesaikan URL *stream* audio secara dinamis (*on-the-fly*) melalui `ResolvingDataSource` tepat sebelum pemutaran, dan menjalankan pemutaran di dalam `MediaSessionService` (*Foreground Service*).
* **Rationale:** Mencegah kegagalan pemutaran akibat URL YouTube yang kedaluwarsa ($\pm 6$ jam) dan mencegah sistem Android mematikan pemutar saat layar terkunci.
* **Acceptance Criteria:** Lagu dapat dilanjutkan (*resume*) setelah jeda lebih dari $6$ jam tanpa error `403 Forbidden`, dan audio tetap berjalan stabil minimal $60$ menit saat layar mati.
* **Verification Method:** Test
* **More Information:** Mengacu pada CON-01.

* **ID:** REQ-FUNC-002
* **Title:** Pencarian Terfilter dan Beranda Dinamis
* **Statement:** Sistem *shall* menampilkan rekomendasi *Quick Picks*, *Recently Played*, dan *Moods & Genres* pada tab Home, serta menyediakan pencarian dengan *search suggestion*, riwayat pencarian lokal, dan filter kategori (*All*, *Songs*, *Albums*, *Artists*, *Playlists*).
* **Rationale:** Mempermudah pengguna menemukan lagu baru maupun mengakses lagu favorit dengan cepat.
* **Acceptance Criteria:** Pencarian dengan kata kunci valid menampilkan hasil sesuai kategori filter yang dipilih; riwayat pencarian tersimpan lokal dan dapat dihapus pengguna.
* **Verification Method:** Demonstration
* **More Information:** -

* **ID:** REQ-FUNC-003
* **Title:** Sinkronisasi Akun Google dan Impor Playlist Spotify
* **Statement:** Sistem *shall* memungkinkan pengguna login ke akun Google untuk menyinkronkan pustaka YouTube Music serta menghubungkan akun/tautan Spotify untuk mengimpor playlist dan mencocokkan setiap lagu secara otomatis ke `videoId` YouTube Music berdasarkan judul, artis, dan durasi.
* **Rationale:** Memenuhi kebutuhan utama pengguna untuk mengakses koleksi Spotify dan YouTube Music dalam satu aplikasi tanpa langganan Premium.
* **Acceptance Criteria:** Minimal $90\%$ lagu dari playlist Spotify uji coba berhasil dicocokkan ke trek audio resmi (*official audio/topic*) di YouTube Music dan dapat diputar langsung.
* **Verification Method:** Test
* **More Information:** Mengacu pada CON-03.

* **ID:** REQ-FUNC-004
* **Title:** Lirik Tersinkronisasi (*Synced Lyrics*)
* **Statement:** Sistem *shall* menampilkan lirik berjalan yang menyorot baris lirik aktif sesuai posisi durasi lagu, otomatis menggulir mengikuti pemutaran, dan memindahkan posisi lagu saat pengguna mengetuk baris lirik tertentu.
* **Rationale:** Menyediakan pengalaman bernyanyi dan membaca lirik interaktif yang menyatu dengan estetika Material You.
* **Acceptance Criteria:** Sorotan lirik selaras dengan vokal dalam toleransi $\pm 300\text{ ms}$; mengetuk baris lirik langsung menggeser *progress bar* ke *timestamp* baris tersebut; jika lirik tersinkronisasi tidak tersedia, sistem menampilkan lirik statis atau pesan status yang jelas.
* **Verification Method:** Demonstration
* **More Information:** -

* **ID:** REQ-FUNC-005
* **Title:** Manajemen Antrean (*Queue*) dan *Auto-Radio*
* **Statement:** Sistem *shall* menyediakan daftar antrean lagu yang mendukung penyusunan ulang via *drag-and-drop*, penghapusan item, mode *Shuffle*, mode *Repeat* (*Off*, *All*, *One*), serta fitur *Auto-Radio* yang otomatis menambahkan lagu serupa saat antrean habis.
* **Rationale:** Memberikan kendali penuh atas urutan pemutaran dan menjaga musik tetap mengalir tanpa interaksi manual terus-menerus.
* **Acceptance Criteria:** Perubahan urutan via *drag-and-drop* langsung tercermin pada lagu berikutnya yang diputar; saat lagu terakhir selesai dan *Auto-Radio* aktif, sistem memuat minimal $5$ lagu rekomendasi berikutnya.
* **Verification Method:** Test
* **More Information:** -

* **ID:** REQ-FUNC-006
* **Title:** *Smart Caching* dan Unduhan Luring (*Offline Downloads*)
* **Statement:** Sistem *shall* menyimpan potongan *stream* lagu yang telah diputar ke dalam *disk cache* lokal (`SimpleCache`) dengan batas ukuran yang dapat diatur pengguna, serta menyediakan tombol unduh manual agar lagu dan metadatanya dapat diputar tanpa koneksi internet.
* **Rationale:** Menghemat kuota internet saat memutar ulang lagu yang sama dan memungkinkan pemutaran di area tanpa sinyal.
* **Acceptance Criteria:** Lagu yang sudah ter-cache atau diunduh dapat diputar penuh saat perangkat berada dalam *Airplane Mode*.
* **Verification Method:** Test
* **More Information:** -

* **ID:** REQ-FUNC-007
* **Title:** Pengaturan Audio (*Audio Tweaks*) dan *Sleep Timer*
* **Statement:** Sistem *shall* menyediakan opsi *Audio Normalization*, *Skip Silence*, *Gapless Playback*, *Crossfade* ($0$–$12$ detik), *Squiggly Progress Bar*, dan *Sleep Timer* (durasi $15/30/60$ menit atau berhenti setelah lagu saat ini selesai).
* **Rationale:** Meningkatkan kenyamanan mendengarkan musik di berbagai kondisi tanpa gangguan lonjakan volume atau jeda kosong.
* **Acceptance Criteria:** *Sleep Timer* menjeda pemutaran secara otomatis tepat saat waktu habis atau lagu berakhir; *Gapless Playback* memutar dua lagu berurutan tanpa jeda hening yang terdengar.
* **Verification Method:** Test
* **More Information:** -

### 3.3 Quality of Service

#### 3.3.1 Performance
* **ID:** REQ-PERF-001
* **Title:** Latensi Mulai Putar dan Kelancaran UI
* **Statement:** Sistem *shall* memulai pemutaran audio (*time-to-first-audio*) dalam waktu maksimal $2{,}5$ detik pada jaringan stabil (minimal $5\text{ Mbps}$) atau kurang dari $300\text{ ms}$ untuk lagu yang sudah ada di *cache*, serta mempertahankan *frame rate* antarmuka minimal $60\text{ FPS}$ saat menggulir daftar dan lirik.
* **Rationale:** Memastikan responsivitas aplikasi setara dengan pemutar musik komersial.
* **Acceptance Criteria:** Diukur menggunakan *profiler* Android dan log *timestamp* dari ketukan tombol *Play* hingga *state* `STATE_READY` pada ExoPlayer.
* **Verification Method:** Test
* **More Information:** -

#### 3.3.2 Security
* **ID:** REQ-SEC-001
* **Title:** Perlindungan Kredensial Sesi dan Transportasi Data
* **Statement:** Sistem *shall* menggunakan protokol HTTPS/TLS untuk seluruh komunikasi jaringan serta menyimpan *cookie* sesi Google dan Spotify secara lokal pada penyimpanan terenkripsi Android (*EncryptedSharedPreferences* / Android Keystore) tanpa pernah mengirimkannya ke server pihak ketiga selain penyedia aslinya.
* **Rationale:** Melindungi privasi dan keamanan akun pribadi pengguna dari pencurian sesi.
* **Acceptance Criteria:** Inspeksi penyimpanan data aplikasi tidak menemukan token/cookie dalam format *plaintext*, dan seluruh *request* jaringan menggunakan skema `https://`.
* **Verification Method:** Inspection
* **More Information:** -

#### 3.3.3 Reliability
* **ID:** REQ-REL-001
* **Title:** Pemulihan Otomatis saat Gangguan Jaringan
* **Statement:** Sistem *shall* menerapkan mekanisme *retry* dengan *exponential backoff* (maksimal $3$ kali) saat terjadi kegagalan jaringan sementara dan menampilkan pesan kesalahan yang informatif tanpa menyebabkan aplikasi *crash*.
* **Rationale:** Menjaga kestabilan pemutaran saat pengguna berpindah jaringan (misalnya dari Wi-Fi ke data seluler).
* **Acceptance Criteria:** Memutus dan menyambungkan kembali internet saat *streaming* tidak menyebabkan *force close*; audio otomatis melanjutkan pemutaran begitu koneksi pulih.
* **Verification Method:** Test
* **More Information:** -

#### 3.3.4 Availability
* **ID:** REQ-AVAIL-001
* **Title:** Ketersediaan Mode Luring (*Offline Fallback*)
* **Statement:** Sistem *shall* tetap dapat dibuka dan memutar seluruh lagu yang telah diunduh maupun tersimpan di *cache* penuh dengan ketersediaan $100\%$ meskipun perangkat tidak terhubung ke internet.
* **Rationale:** Menjamin fungsi dasar pemutar musik tetap berjalan di kondisi tanpa sinyal.
* **Acceptance Criteria:** Membuka aplikasi dalam *Airplane Mode* langsung menampilkan tab Library (bagian *Downloaded*) dan memutar lagu luring tanpa macet di layar *loading*.
* **Verification Method:** Test
* **More Information:** -

#### 3.3.5 Observability
* **ID:** REQ-OBS-001
* **Title:** Pencatatan Log Diagnostik Lokal Tanpa PII
* **Statement:** Sistem *shall* menyediakan pencatatan log kesalahan teknis lokal (*debug/crash log*) yang dapat diekspor pengguna untuk pelaporan *bug*, dengan menyaring seluruh data sensitif (token, *cookie*, email) sebelum dicatat.
* **Rationale:** Memudahkan proses *debugging* pada aplikasi *sideload* tanpa melanggar privasi pengguna.
* **Acceptance Criteria:** File log yang dihasilkan tidak mengandung string `sp_dc`, `SAPISID`, atau *header* `Authorization`.
* **Verification Method:** Inspection
* **More Information:** -

### 3.4 Compliance
* **ID:** REQ-COMP-001
* **Title:** Lisensi Sumber Terbuka dan Penafian (*Disclaimer*)
* **Statement:** Sistem *shall* menyertakan informasi lisensi *open-source* untuk seluruh pustaka pihak ketiga yang digunakan serta menampilkan penafian bahwa Sonora tidak berafiliasi dengan Google LLC, YouTube Music, maupun Spotify AB.
* **Rationale:** Memenuhi kepatuhan lisensi pustaka sumber terbuka (Apache 2.0 / MIT / GPL) dan transparansi penggunaan bagi pengguna akhir.
* **Acceptance Criteria:** Halaman *Settings > About* menampilkan daftar lisensi dan teks penafian dengan jelas.
* **Verification Method:** Inspection
* **More Information:** Mengacu pada CON-04.

### 3.5 Design and Implementation

#### 3.5.1 Installation
* **ID:** REQ-INST-001
* **Title:** Pemasangan APK Mandiri (*Sideload*)
* **Statement:** Sistem *shall* dapat dipasang sebagai file APK tunggal (*signed release* atau *debug*) pada perangkat Android 8.0+ melalui *sideload* maupun perintah `adb install` tanpa membutuhkan layanan Google Play Services secara wajib.
* **Rationale:** Memastikan aplikasi dapat digunakan di berbagai perangkat Android termasuk *custom ROM*.
* **Acceptance Criteria:** Instalasi melalui `./gradlew installDebug` dan pemasangan manual APK berhasil tanpa error dependensi.
* **Verification Method:** Demonstration
* **More Information:** Mengacu pada CON-02 dan CON-04.

#### 3.5.2 Build and Delivery
* **ID:** REQ-BUILD-001
* **Title:** Kompilasi CLI Ringan dan Reproducible
* **Statement:** Sistem *shall* menggunakan Gradle Kotlin DSL (`build.gradle.kts`) dengan *Version Catalog* (`libs.versions.toml`) sehingga seluruh proyek dapat dikompilasi melalui terminal (`./gradlew assembleDebug` / `assembleRelease`) menggunakan Android Command-Line Tools tanpa Android Studio.
* **Rationale:** Mendukung alur pengembangan ringan pada perangkat dengan ruang penyimpanan terbatas.
* **Acceptance Criteria:** Proyek berhasil di-*build* dari nol melalui terminal macOS/Windows/Linux yang hanya memiliki JDK dan Android Command-Line Tools.
* **Verification Method:** Test
* **More Information:** Mengacu pada CON-05.

#### 3.5.3 Distribution
Distribusi rilis v1.0 dilakukan dalam bentuk *Universal APK* atau *Split APK* (`arm64-v8a`, `armeabi-v7a`) melalui halaman GitHub Releases disertai catatan rilis dan *checksum* SHA-256.

#### 3.5.4 Maintainability
* **ID:** REQ-MAINT-001
* **Title:** Arsitektur Modular MVVM dan Kode Bersih
* **Statement:** Sistem *shall* menerapkan pola arsitektur **MVVM + Clean Architecture** dengan pemisahan lapisan `data`, `domain`, dan `ui`, *dependency injection* menggunakan **Hilt**, serta isolasi modul ekstraktor jaringan agar mudah diperbarui jika API eksternal berubah.
* **Rationale:** Meminimalkan dampak perubahan *endpoint* InnerTube/Spotify terhadap komponen UI dan pemutar audio.
* **Acceptance Criteria:** Perubahan pada parser respons InnerTube hanya memengaruhi modul/paket `data` tanpa perlu mengubah kode pada lapisan `ui`.
* **Verification Method:** Inspection
* **More Information:** -

#### 3.5.5 Reusability
Komponen UI Material You (seperti *Squiggly Progress Bar*, *Dynamic Theme Wrapper*, dan *Mini Player*) dirancang sebagai *Composable* mandiri yang tidak terikat langsung pada *ViewModel* sehingga dapat digunakan ulang di layar lain.

#### 3.5.6 Portability
Aplikasi ditargetkan secara eksklusif untuk sistem operasi Android (API 26–35) pada arsitektur ARM64 dan ARMv7. Logika bisnis inti dipisahkan dalam Kotlin murni agar siap jika suatu saat diadaptasi ke Kotlin Multiplatform (KMP).

#### 3.5.7 Cost
Pengembangan dan operasional Sonora v1.0 ditargetkan memiliki **biaya infrastruktur server sebesar Rp0 (nol)**, karena seluruh pemrosesan jaringan, ekstraksi, basis data, dan penyimpanan *cache* berjalan sepenuhnya di sisi klien (*on-device*).

#### 3.5.8 Deadline
Pengembangan dibagi ke dalam 4 fase inkremental:
1. **Fase 1 (Fondasi & Audio Core):** Setup Gradle CLI, Media3 ExoPlayer, `MediaSessionService`, dan pemutaran dasar.
2. **Fase 2 (Integrasi Data):** Modul InnerTube YouTube Music, pencarian, beranda, dan *smart caching*.
3. **Fase 3 (UI Material You & Lirik):** Implementasi 3 tab, tema pastel *Mist Blue* + kustomisasi warna, *Now Playing*, dan *Synced Lyrics*.
4. **Fase 4 (Sinkronisasi & Rilis v1.0):** Login Google, impor playlist Spotify, *offline download*, *audio tweaks*, dan pengujian menyeluruh.

#### 3.5.9 Proof of Concept
* **ID:** REQ-POC-001
* **Title:** Validasi Ekstraksi Stream dan Pemutaran Latar Belakang
* **Statement:** Sebelum membangun seluruh antarmuka, sistem *shall* divalidasi melalui prototipe minimal yang mampu mengambil satu URL audio dari `videoId` YouTube Music dan memutarnya di latar belakang melalui `MediaSessionService` pada perangkat fisik Android.
* **Rationale:** Mengurangi risiko teknis utama pada integrasi InnerTube dan kompatibilitas JDK/Gradle CLI sejak awal proyek.
* **Acceptance Criteria:** Prototipe berhasil dipasang via `adb` dan memutar audio penuh saat layar HP dimatikan.
* **Verification Method:** Demonstration
* **More Information:** -

#### 3.5.10 Change Management
Perubahan versi mengikuti skema **Semantic Versioning (`MAJOR.MINOR.PATCH`)**. Setiap perubahan besar, perbaikan *endpoint*, atau pembaruan skema database Room wajib disertai migrasi aman dan dokumentasi pada `CHANGELOG.md`.

### 3.6 AI/ML
Sonora v1.0 tidak menyertakan model *Artificial Intelligence* atau *Machine Learning* kustom yang dilatih atau dijalankan secara lokal. Seluruh rekomendasi musik berasal langsung dari *endpoint* YouTube Music.

#### 3.6.1 Model Specification
*Not Applicable (N/A)* untuk rilis v1.0.

#### 3.6.2 Data Management
*Not Applicable (N/A)* untuk rilis v1.0.

#### 3.6.3 Guardrails
*Not Applicable (N/A)* untuk rilis v1.0.

#### 3.6.4 Ethics
*Not Applicable (N/A)* untuk rilis v1.0.

#### 3.6.5 Human-in-the-Loop
*Not Applicable (N/A)* untuk rilis v1.0.

#### 3.6.6 Model Lifecycle and Operations
*Not Applicable (N/A)* untuk rilis v1.0.

## 4. Verification

| Requirement ID | Verification Method | Test/Artifact Link | Status | Evidence |
|----------------|---------------------|--------------------|--------|----------|
| REQ-INT-001 | Demonstration | tests/ui/NavigationFlow.md | Planned | - |
| REQ-INT-002 | Demonstration | tests/ui/ThemeCustomization.md | Planned | - |
| REQ-INT-003 | Test | tests/hardware/AudioFocusTest.md | Planned | - |
| REQ-INT-004 | Test | tests/network/InnerTubeClientTest.kt | Planned | - |
| REQ-INT-005 | Test | tests/network/SpotifyAndLyricsTest.kt | Planned | - |
| REQ-FUNC-001 | Test | tests/player/BackgroundPlaybackTest.md | Planned | - |
| REQ-FUNC-002 | Demonstration | tests/ui/HomeAndSearchTest.md | Planned | - |
| REQ-FUNC-003 | Test | tests/sync/SpotifyMatchingTest.kt | Planned | - |
| REQ-FUNC-004 | Demonstration | tests/ui/SyncedLyricsTest.md | Planned | - |
| REQ-FUNC-005 | Test | tests/player/QueueAndAutoRadioTest.kt | Planned | - |
| REQ-FUNC-006 | Test | tests/storage/CacheAndOfflineTest.md | Planned | - |
| REQ-FUNC-007 | Test | tests/player/AudioTweaksTest.md | Planned | - |
| REQ-PERF-001 | Test | tests/perf/PlaybackLatencyBenchmark.md | Planned | - |
| REQ-SEC-001 | Inspection | security/StorageAudit.md | Planned | - |
| REQ-REL-001 | Test | tests/network/NetworkRecoveryTest.md | Planned | - |
| REQ-AVAIL-001 | Test | tests/storage/AirplaneModeTest.md | Planned | - |
| REQ-OBS-001 | Inspection | security/LogRedactionAudit.md | Planned | - |
| REQ-COMP-001 | Inspection | docs/LicensesAndDisclaimer.md | Planned | - |
| REQ-INST-001 | Demonstration | tests/build/SideloadInstallTest.md | Planned | - |
| REQ-BUILD-001 | Test | tests/build/CliGradleBuildTest.md | Planned | - |
| REQ-MAINT-001 | Inspection | docs/ArchitectureReview.md | Planned | - |
| REQ-POC-001 | Demonstration | tests/poc/StreamPlaybackPoc.md | Planned | - |

## 5. Appendixes

### Appendix A: Referensi Palet Warna Default & Preset Pastel

| Preset Name | Seed Color (HEX) | Light Surface | Light Container | Dark Surface | Dark Primary Accent |
|-------------|------------------|---------------|-----------------|--------------|---------------------|
| Mist Blue (Default) | `#5C7699` | `#F7F9FF` | `#D6E3FF` | `#111318` | `#AAC7FF` |
| Soft Sage | `#52796F` | `#F5FBF7` | `#CFE9DF` | `#0F1512` | `#B3CCC2` |
| Soft Lavender | `#76629B` | `#FDF7FF` | `#EADDFF` | `#141218` | `#D0BCFF` |
| Dusty Rose | `#A46473` | `#FFF8F8` | `#FFD9E0` | `#191113` | `#FFB1C2` |

### Appendix B: Ringkasan Tech Stack Utama

| Layer | Teknologi / Library |
|-------|---------------------|
| Language & UI | Kotlin, Jetpack Compose, Material 3, MaterialKolor |
| Audio & Media | AndroidX Media3 (ExoPlayer, `MediaSessionService`, `ResolvingDataSource`, `SimpleCache`) |
| Networking | Ktor Client, Kotlinx Serialization |
| Local Storage | Room Database, Jetpack DataStore, EncryptedSharedPreferences |
| Image & Async | Coil 3, Kotlin Coroutines & Flow, Dagger Hilt |