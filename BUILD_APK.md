# Build APK LASAK CHAT (Tanpa Komputer — Langsung dari HP Android)

> **Catatan Arsitektur:** LASAK CHAT adalah aplikasi **Android Native (Kotlin + Jetpack Compose + Firebase)**, bukan aplikasi web HTML/JS. Oleh karena itu proyek ini **tidak membutuhkan Capacitor** — langsung dibangun menggunakan Gradle menjadi file **`LASAK-CHAT.apk`** yang jauh lebih cepat, ringan, dan semua fitur native (Firebase Auth, Firestore, kamera, mikrofon, notifikasi) tetap utuh.

## Cara Build & Download `LASAK-CHAT.apk` dari HP (Gratis)

1. Sinkronkan proyek ini ke GitHub lewat tombol **GitHub** di AI Studio.
2. Buka repositori GitHub di browser Chrome HP Android Anda.
3. Ketuk tab **Actions** → pilih **Release APK Workflow** → ketuk **Run workflow**.
4. Tunggu sekitar 2–4 menit sampai status berubah menjadi centang hijau.
5. Buka tab **Releases** di halaman utama repositori Anda.
6. Ketuk langsung file **`LASAK-CHAT.apk`** (mode Release, otomatis ditandatangani tanpa perlu isi secret apa pun) untuk mengunduh dan menginstal tanpa perlu ekstrak ZIP.

## Perbedaan 2 File APK

- **`LASAK-CHAT.apk`**: Build mode **Release** (sudah ditandatangani otomatis). Jika ingin Google Sign-In Firebase aktif di APK ini, salin SHA-1 yang tampil di ringkasan tab *Actions* lalu tambahkan ke Firebase Console.
- **`LASAK-CHAT-debug.apk`**: Build mode **Debug** (menggunakan `debug.keystore` proyek yang SHA-1-nya sudah terdaftar di `app/google-services.json`, sehingga Google Sign-In Firebase bisa langsung dipakai).

## Info Proyek

- **Application ID:** `com.aistudio.lasakchat.kqzmvp`
- **Versi:** `1.0` (`versionCode = 1`)
- **Minimal Android:** Android 7.0 (API 24)
- **Target / Compile SDK:** API 37
- **File Workflow:** `.github/workflows/release.yml`
