# Skor Voli - aplikasi Android

Aplikasi ini memakai Text-to-Speech Android secara langsung di dalam WebView, jadi pengumuman skor tidak bergantung pada dukungan Web Speech API di browser. Suara dan pengaturan bahasa tetap menggunakan mesin TTS yang terpasang di perangkat.

## Membuat APK lewat GitHub

1. Unggah semua isi folder ini ke repository GitHub, termasuk folder tersembunyi `.github`.
2. Workflow **Build APK** berjalan otomatis saat perubahan di-push, atau bisa dijalankan dari tab **Actions**.
3. Setelah proses selesai, buka hasil run dan unduh artifact **SkorVoli-APK**.
4. Ekstrak artifact untuk mendapatkan `app-debug.apk`, lalu instal di ponsel.

## Membuat APK lewat Android Studio

Buka folder ini sebagai project Android, tunggu Gradle sync selesai, lalu pilih **Build > Build APK(s)**.

## Agar suara terdengar

- Pastikan mesin TTS terpasang dan aktif, misalnya **Speech Services by Google**.
- Di pengaturan Android, pilih mesin Text-to-speech dan unduh data suara Bahasa Indonesia.
- Pastikan volume media ponsel tidak mute.
