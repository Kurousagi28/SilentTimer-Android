# SilentTimer — Mode Senyap HP Berbatas Waktu

Aplikasi Android **100% offline** berbasis **Kotlin + Jetpack Compose (Material 3)** untuk men-silent atau menggetarkan HP selama durasi tertentu (misalnya saat kuliah, ibadah, rapat, atau bioskop), lalu **mengembalikan profil suara secara otomatis** saat waktu habis agar panggilan penting tidak terlewat.

## Fitur Utama
- **Mulai Cepat 1 Tap:** Pilihan durasi `15 Menit`, `30 Menit`, `1 Jam`, dan `2 Jam`.
- **Pilih Jam Selesai Sendiri:** Dialog Material 3 `TimePicker` 24 jam (otomatis menghitung ke hari berikutnya jika jam yang dipilih sudah lewat hari ini).
- **Dua Mode Senyap:**
  - **Mode Getar** (`RINGER_MODE_VIBRATE`) — langsung bekerja tanpa perlu izin pengaturan khusus.
  - **Senyap Total / DND** (`INTERRUPTION_FILTER_ALARMS`) — hening penuh sementara alarm tetap aman berbunyi, lengkap dengan kartu panduan izin 1-tap.
- **Tahan Penutupan Aplikasi & Restart HP:** Menggunakan `AlarmManager` + `BroadcastReceiver` (`BOOT_COMPLETED`) dan penyimpanan lokal `SharedPreferences`.
- **Notifikasi Hitung Mundur Aktif:** Dilengkapi tombol cepat **+15 Menit** dan **Nyalakan Suara** langsung dari bilah notifikasi.
- **Quick Settings Tile:** Ikon cepat di panel tarik atas Android untuk menyalakan mode senyap 1 jam atau membatalkannya tanpa membuka aplikasi.

## Teknologi
- Kotlin 2.3.20 & Android Gradle Plugin 9.0.1
- Jetpack Compose & Material 3 (`compileSdk 37`, `minSdk 26`, `targetSdk 37`)
- Android System APIs: `AudioManager`, `NotificationManager`, `AlarmManager`, `BroadcastReceiver`, `TileService`, `SharedPreferences`
- Unit Test: JUnit 4 (`DurationCalculatorTest`)

## Cara Build & Uji
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```
File APK debug akan dihasilkan di `app/build/outputs/apk/debug/app-debug.apk`.
