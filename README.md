# CourtHub AI

Aplikasi Android untuk manajemen UKM Basket: akun pengurus & anggota, jadwal, presensi, pertandingan, iuran, dan analisis AI. Aplikasi ini adalah client dari REST API CourtHub (repo `0010_CourtHub_backend`).

## Fitur

- Onboarding saat pertama kali membuka aplikasi
- Login, pendaftaran anggota, dan ganti password (wajib kalau password diatur ulang Pengurus)
- Sesi tersimpan: aplikasi langsung membuka Beranda, token diperbarui otomatis, dan kembali ke Login saat sesi berakhir
- Beranda sesuai peran (Pengurus dan Anggota); menu selain Anggota masih "Segera hadir"
- Kelola anggota (khusus Pengurus):
  - daftar dengan pencarian nama/NIM serta filter posisi, status, dan angkatan
  - persetujuan atau penolakan pendaftar baru
  - tambah dan ubah data, nonaktifkan/aktifkan, ganti peran, dan reset password dengan password sementara
- Pengaturan alamat server dengan tes koneksi
- Mode terang dan gelap

## Tech Stack

- Kotlin, Jetpack Compose, Material 3, Navigation Compose
- MVVM + Repository, dependency injection manual (`AppContainer`)
- Retrofit + OkHttp + Gson
- Coil (foto anggota)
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
./gradlew testDebugUnitTest    # unit test
```

## Mengatur Alamat Server

Buka **Pengaturan server** (ikon gerigi di halaman Login, atau menu titik tiga di Beranda), isi alamatnya, tekan **Tes koneksi**, lalu **Simpan**. Alamat baru langsung dipakai tanpa restart.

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
| Minggu 1 | Setup project, lapisan jaringan, penyimpanan & refresh token otomatis; onboarding, login, daftar, ganti password, dan beranda per peran |
| Minggu 2 | Kelola anggota: daftar, pencarian & filter, persetujuan pendaftar, detail, form tambah/ubah, dan aksi akun |
