# CourtHub AI

Aplikasi Android untuk manajemen UKM Basket: akun pengurus & anggota, jadwal, presensi, pertandingan, iuran, dan analisis AI. Aplikasi ini adalah client dari REST API CourtHub (repo `0010_CourtHub_backend`).

> Saat ini baru lapisan jaringan & token yang tersedia, dengan layar sementara "Tes API" untuk mengujinya.

## Tech Stack

- Kotlin, Jetpack Compose, Material 3, Navigation Compose
- MVVM + Repository, dependency injection manual (`AppContainer`)
- Retrofit + OkHttp + Gson
- DataStore Preferences (token & pengaturan)
- Kotlin Coroutines & Flow
- minSdk 26, targetSdk 36

## Menjalankan

1. Jalankan backend di laptop (`npm run dev` di repo backend, port 3000).
2. Buka project ini di Android Studio, tunggu Gradle sync selesai.
3. Pilih emulator atau HP, lalu **Run**.

Lewat terminal (butuh JDK 17+, mis. set `JAVA_HOME` ke folder `jbr` milik Android Studio):

```bash
./gradlew assembleDebug        # build APK
./gradlew testDebugUnitTest    # unit test lapisan jaringan
```

## Mengatur Alamat Server

Isi kolom **Alamat server** di aplikasi, lalu tekan **Simpan**. Alamat baru langsung dipakai tanpa restart.

| Perangkat | Alamat |
| --- | --- |
| Emulator | `http://10.0.2.2:3000/api/` (default) |
| HP fisik | `http://<IP-laptop>:3000/api/`, contoh `http://192.168.1.5:3000/api/` |

Untuk HP fisik:

- HP dan laptop harus di Wi-Fi yang sama.
- Cek IP laptop dengan `ipconfig` (Windows), bagian **IPv4 Address**.
- Kalau tetap tidak terhubung, izinkan port 3000 di Windows Firewall.

## Progres Mingguan

| Minggu | Progres |
| --- | --- |
| Minggu 1 | Setup project, lapisan jaringan, penyimpanan & refresh token otomatis |
