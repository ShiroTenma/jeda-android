# JEDA Android

**JEDA (Digital Wellness & Behavioral Interception System)** adalah aplikasi Android prototipe untuk mendukung kesadaran penggunaan perangkat melalui pemantauan perilaku, sampling visual, dan intervensi digital.

Aplikasi dibuat menggunakan **Kotlin** dan **Jetpack Compose**, serta berkomunikasi dengan [JEDA Backend](https://github.com/ShiroTenma/jeda-backend) untuk analisis perilaku dan risiko.

> **Status:** Prototipe akademik dalam pengembangan. Bukan produk siap rilis atau alat diagnosis kesehatan.

## Daftar Isi

- [Gambaran Sistem](#gambaran-sistem)
- [Fitur](#fitur)
- [Teknologi dan Persyaratan](#teknologi-dan-persyaratan)
- [Instalasi dan Build](#instalasi-dan-build)
- [Konfigurasi Backend](#konfigurasi-backend)
- [Izin Android](#izin-android)
- [Struktur Proyek](#struktur-proyek)
- [Pengujian](#pengujian)
- [Batasan dan Privasi](#batasan-dan-privasi)

## Gambaran Sistem

```text
Android Device
   ├── AccessibilityService → aktivitas aplikasi/perilaku
   ├── Behavioral Aggregator → snapshot perilaku
   ├── MediaProjection → sampling frame dengan izin pengguna
   └── UI/Intervention → soft & hard intervention
           |
           v
    Backend (FastAPI)
       ├── FDS
       ├── Visual + RRS
       └── Cognitive message
```

Backend dikembangkan dalam repository terpisah: [ShiroTenma/jeda-backend](https://github.com/ShiroTenma/jeda-backend). Keduanya merupakan bagian dari satu prototipe sistem.

## Fitur

Komponen yang sudah terdapat dalam kode:

- **Dashboard dan navigasi:** Home, Apps, dan Profile, dengan pengaturan izin, privasi, dan target aplikasi.
- **Monitoring lifecycle:** Controller, manager, foreground notification, dan opsi menghentikan monitoring.
- **Behavioral sensing:** Pengumpulan dan agregasi metrik perilaku menggunakan observation window.
- **Backend connectivity:** Klien Retrofit untuk health check, behavioral analysis, visual analysis, dan cognitive message.
- **Visual sampling:** Komponen MediaProjection dan pengelola sampling visual.
- **Intervention flow:** State, coordinator, UI, dan overlay untuk intervensi soft dan hard.
- **Pengaturan koneksi:** Konfigurasi host, port, dan token backend.
- **Unit tests:** Pengujian untuk konfigurasi, monitoring, behavioral aggregator, intervensi, dan visual sampling manager.

Keberadaan fitur pada source code tidak menjamin seluruh alur sudah teruji pada semua perangkat Android.

## Teknologi dan Persyaratan

| Komponen | Teknologi |
| --- | --- |
| Bahasa | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Navigasi | Compose state and transitions |
| Asynchronous work | Kotlin Coroutines |
| HTTP client | Retrofit, OkHttp, Gson |
| Build system | Gradle (Kotlin DSL) |
| Backend | Python / FastAPI (repository terpisah) |
| Jaringan pengujian | Tailscale (disarankan) |

Konfigurasi Android pada `app/build.gradle.kts`:

- `minSdk = 26` (Android 8.0)
- `compileSdk = 35`
- `targetSdk = 35` (Android 15)
- Java/JVM target 17

Gunakan Android Studio versi yang kompatibel dengan Android Gradle Plugin dan SDK yang ditentukan oleh project. Sinkronkan Gradle sebelum membangun aplikasi.

## Instalasi dan Build

1. Clone repository:

   ```bash
   git clone https://github.com/ShiroTenma/jeda-android.git
   ```

2. Buka folder `jeda-android` di Android Studio.
3. Install Android SDK yang dibutuhkan dan jalankan **Gradle Sync**.
4. Pilih emulator atau perangkat fisik Android yang kompatibel.
5. Jalankan konfigurasi aplikasi melalui Android Studio.

Build APK debug dari terminal:

```bash
./gradlew assembleDebug
```

Pada Windows:

```powershell
.\gradlew.bat assembleDebug
```

Output standar: `app/build/outputs/apk/debug/app-debug.apk`.

## Konfigurasi Backend

Sebelum pengujian integrasi, jalankan server sesuai petunjuk pada [README JEDA Backend](https://github.com/ShiroTenma/jeda-backend#readme).

Aplikasi memiliki konfigurasi default:

| Pengaturan | Nilai default |
| --- | --- |
| Host | `jeda-backend` |
| Port | `8000` |
| Timeout | 3 detik |

The app opens on Home as a guest. Provision the intended HTTPS account endpoint before distribution. Release builds require HTTPS, do not expose runtime server configuration, and do not register a screen-capture service.

In debug builds, open **Profile > Settings > About JEDA > Developer settings > Backend connection**. The QA connection and **App account endpoint** are separate. Use **Check connection** to check server health; a successful health check does not verify sign-in or scoring. Real account operations require HTTPS. Saving a different account endpoint stops monitoring and signs out the session bound to the old endpoint.

Visual Guard live testing requires verified QA access, HTTPS, a QA server token, and separate Android screen-sharing consent. Customer preview does not grant those permissions. Protective Cover and production billing are not implemented.

## Izin Android

Manifest mendeklarasikan izin dan komponen terkait:

| Izin / komponen | Kegunaan |
| --- | --- |
| Internet dan network state | Komunikasi dengan backend |
| AccessibilityService | Mengamati aktivitas antarmuka sesuai konfigurasi layanan |
| Notification permission | Notifikasi monitoring pada versi Android yang memerlukannya |
| Foreground service | Menjalankan komponen monitoring / sampling terkait |
| MediaProjection foreground service | Debug QA only; requires separate Android screen-sharing consent |
| Overlay permission | Menampilkan UI intervensi di atas aplikasi lain |

Aktivasi izin sistem tetap memerlukan tindakan dan persetujuan pengguna. Beberapa komponen dapat memiliki batasan tambahan berdasarkan versi Android dan kebijakan sistem.

## Struktur Proyek

```text
jeda-android/
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml
│   │   └── java/com/jeda/android/
│   │       ├── data/remote/        # Backend API dan konfigurasi
│   │       ├── monitoring/
│   │       │   ├── behavior/      # Aggregator dan snapshot
│   │       │   ├── intervention/  # Intervensi dan state
│   │       │   └── visual/        # MediaProjection dan sampling
│   │       ├── ui/
│   │       │   ├── customer/
│   │       │   ├── intervention/
│   │       │   ├── auth/
│   │       │   └── settings/
│   │       ├── JedaApplication.kt
│   │       └── MainActivity.kt
│   ├── src/debug/ and src/release/  # Build-specific QA bindings
│   ├── src/test/ and src/testDebug/
│   └── build.gradle.kts
├── gradle/
├── gradlew
└── settings.gradle.kts
```

## Pengujian

Jalankan unit test lokal:

```bash
./gradlew testDebugUnitTest
```

Pengujian manual yang disarankan mencakup:

1. Koneksi backend dari perangkat melalui Tailscale.
2. Aktivasi dan penghentian monitoring, termasuk notifikasi.
3. Pemberian serta pencabutan izin aksesibilitas, overlay, dan screen capture.
4. Pengiriman snapshot perilaku dan penanganan kegagalan koneksi.
5. Sampling visual dan pemulihan setelah sesi dihentikan.
6. Perilaku intervensi soft/hard pada kondisi yang relevan.

Pengujian tersebut merupakan rekomendasi verifikasi, bukan klaim bahwa semua skenario telah berhasil dijalankan.

See the [v2.3.2 validation report](docs/JEDA_UIUX_Handoff_v2_3_2/IMPLEMENTATION_REPORT.md) for the executed checks and remaining device QA.

## Batasan dan Privasi

- Proyek masih berupa **prototipe akademik** dan membutuhkan pengujian lebih lanjut.
- Monitoring perilaku dan capture layar melibatkan data sensitif. Gunakan hanya dengan pemahaman dan izin pengguna perangkat.
- Berikan perhatian khusus pada data yang tampil pada frame, proses transmisi, autentikasi, dan penghapusan data.
- Batasi pengujian pada lingkungan dan perangkat yang Anda kendalikan atau telah mendapat izin.
- Skor perilaku, deteksi risiko, dan intervensi bukan diagnosis atau rekomendasi medis.

## Repository Terkait

[JEDA Backend](https://github.com/ShiroTenma/jeda-backend) — FastAPI, FDS, RRS, analisis visual, dan layanan intervensi kognitif.
