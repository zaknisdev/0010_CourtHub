# CourtHub AI

Aplikasi Android untuk mengelola UKM Basket: anggota, jadwal latihan, presensi QR, pertandingan, statistik pemain, iuran, analisis AI, notifikasi, dan laporan. Ada dua peran, yaitu **Pengurus** dan **Anggota**.

Aplikasi ini adalah client dari REST API CourtHub. Backend-nya ada di repo [0010_CourtHub_backend](https://github.com/zaknisdev/0010_CourtHub_backend) dan harus berjalan supaya aplikasi bisa dipakai.

## Fitur per Peran

| Modul | Pengurus | Anggota |
| --- | --- | --- |
| Akun | Login, ganti password | Daftar (menunggu persetujuan Pengurus), login, ganti password |
| Beranda | Pendaftar, rata-rata kehadiran, rekor, tunggakan iuran, latihan dan pertandingan berikutnya | Latihan dan pertandingan berikutnya, kehadiran, statistik, dan iuran sendiri |
| Profil | Ubah no HP, tinggi, dan foto sendiri | Sama |
| Anggota | Cari, setujui/tolak pendaftar, tambah, ubah, nonaktifkan, ganti peran, reset password, atur foto | – |
| Jadwal latihan | Lihat daftar dan kalender; tambah (tunggal atau berulang 2–12 minggu), ubah, batalkan, hapus | Lihat daftar dan kalender |
| Presensi | Buka sesi QR/kode, koreksi status, catat manual, tutup sesi, rekap, riwayat sesi; juga bisa presensi sendiri | Scan QR atau ketik kode, ajukan izin/sakit, riwayat sendiri |
| Pertandingan | Lihat; tambah, ubah, batalkan, hapus, atur roster (maks. 12), isi skor per babak termasuk OT | Lihat daftar, rekor, skor, dan roster |
| Statistik | Input box score, statistik semua pemain, pencarian, leaderboard | Statistik dan tren sendiri, leaderboard |
| Iuran | Buat tagihan, verifikasi/tolak bukti, catat tunai, rekap kas, kirim pengingat; juga iuran sendiri | Lihat tagihan sendiri, unggah atau ganti foto bukti |
| Analisis AI | Evaluasi pemain, rekomendasi latihan (pemain/tim), saran starting five, riwayat, kuota | Evaluasi dan rekomendasi latihan untuk diri sendiri |
| Notifikasi | Riwayat, notifikasi sistem per tipe, pengingat 2 jam sebelum latihan | Sama |
| Laporan | Ekspor CSV presensi, kas, dan statistik; buka tanpa internet, bagikan, hapus | – |

Berlaku untuk keduanya: onboarding, mode terang dan gelap, pengaturan alamat server dengan tes koneksi, dan sesi login yang diperbarui otomatis.

Catatan aturan:

- Jadwal yang sudah punya sesi presensi tidak bisa dihapus atau diganti tanggal dan jamnya.
- Nominal tagihan terkunci, dan tagihan tidak bisa dihapus, kalau sudah ada yang lunas.
- Setiap hasil AI diberi label "Rekomendasi AI — keputusan akhir tetap pada pelatih/pengurus". Kuotanya maksimal 10 analisis per hari; hasil tersimpan dipakai lagi tanpa mengurangi kuota selama datanya belum berubah.

## Screenshot

Semua gambar memakai data demo. Isi evaluasi AI berasal dari mode tiruan backend (`AI_MOCK=true`).

| Login | Beranda Pengurus | Beranda Anggota | Kelola Anggota |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/login.png" width="200" alt="Login"> | <img src="docs/screenshots/beranda-pengurus.png" width="200" alt="Beranda Pengurus"> | <img src="docs/screenshots/beranda-anggota.png" width="200" alt="Beranda Anggota"> | <img src="docs/screenshots/anggota.png" width="200" alt="Kelola Anggota"> |

| Jadwal | Presensi QR | Pertandingan | Statistik |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/jadwal.png" width="200" alt="Jadwal"> | <img src="docs/screenshots/presensi-qr.png" width="200" alt="Presensi QR"> | <img src="docs/screenshots/pertandingan.png" width="200" alt="Pertandingan"> | <img src="docs/screenshots/statistik.png" width="200" alt="Statistik"> |

| Iuran | Evaluasi AI | Notifikasi | Laporan |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/iuran.png" width="200" alt="Iuran"> | <img src="docs/screenshots/ai-evaluasi.png" width="200" alt="Evaluasi AI"> | <img src="docs/screenshots/notifikasi.png" width="200" alt="Notifikasi"> | <img src="docs/screenshots/laporan.png" width="200" alt="Laporan"> |

## Tech Stack

| Kebutuhan | Library | Versi |
| --- | --- | --- |
| Bahasa | Kotlin | 2.4.10 |
| Build | Android Gradle Plugin / Gradle | 9.4.1 / 9.6.0 |
| UI | Jetpack Compose (BOM) dan Material 3 | 2026.09.00 |
| Navigasi | Navigation Compose | 2.10.2 |
| ViewModel | Lifecycle | 2.11.1 |
| Splash | Core SplashScreen | 1.2.0 |
| Jaringan | Retrofit + Gson / OkHttp | 3.0.0 / 5.5.1 |
| Asinkron | Kotlin Coroutines & Flow | 1.11.0 |
| Token & pengaturan | DataStore Preferences | 1.3.0 |
| Kerja latar | WorkManager | 2.11.2 |
| Gambar | Coil / ExifInterface | 3.6.3 / 1.4.2 |
| Scan QR | CameraX / ML Kit Barcode | 1.7.0 / 17.3.0 |
| Membuat QR | ZXing | 3.5.4 |
| Tes | JUnit / MockWebServer | 4.13.2 / 5.5.1 |

minSdk 26 (Android 8.0), targetSdk 36, compileSdk 37.

## Arsitektur

MVVM + Repository, dengan dependency injection manual lewat `AppContainer`.

```text
Screen (Compose)
   │  aksi pengguna              ▲  StateFlow<UiState>
   ▼                             │
ViewModel ── menyimpan state layar dan isian form (SavedStateHandle)
   │  suspend fun                ▲  Resource.Success / Resource.Error
   ▼                             │
Repository ── mengubah DTO menjadi model
   │                    │
   ▼                    ▼
ApiService           DataStore / file CSV
(Retrofit, OkHttp)   (data/local)
   │
   ▼
Backend CourtHub
```

- Semua panggilan jaringan lewat `safeApiCall`, sehingga server mati atau respons rusak menjadi pesan error, bukan crash.
- Token ditambahkan dan diperbarui otomatis oleh OkHttp. Kalau tidak bisa diperbarui, sesi dihapus dan aplikasi kembali ke Login.

## Struktur Package

```text
com.zaknis.courthub
├── data
│   ├── local        DataStore (sesi, pengaturan) dan file laporan
│   ├── model        model yang dipakai UI
│   ├── remote       ApiService, token, dan dto
│   └── repository   sumber data untuk ViewModel
├── di               AppContainer
├── navigation       Route dan AppNavHost
├── notifikasi       notifikasi sistem, sinkronisasi, pengingat latihan
├── ui
│   ├── component    komponen bersama (state layar, form, avatar, dialog)
│   ├── screen       satu folder per fitur, berisi Screen dan ViewModel
│   └── theme        warna, tipografi, bentuk
└── util             validasi, format, CSV, pemrosesan foto
```

Teks antarmuka ada di `res/values/strings.xml`. Pesan validasi dan error dari ViewModel serta label data (mis. status dan jenis pertandingan) tetap di Kotlin karena diuji tanpa Android dan bercampur dengan pesan dari server.

## Build dan Menjalankan

1. Jalankan backend di laptop (`npm run dev` di repo backend, port 3000).
2. Buka project ini di Android Studio, tunggu Gradle sync selesai.
3. Pilih emulator atau HP, lalu **Run**.

Lewat terminal (butuh JDK 17+, mis. set `JAVA_HOME` ke folder `jbr` milik Android Studio):

```bash
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # unit test
./gradlew lint                 # app/build/reports/lint-results-debug.html
```

### APK Rilis

APK rilis perlu keystore milik sendiri. Buat sekali saja di root project; `keytool` ada di folder `jbr/bin` milik Android Studio dan akan menanyakan password yang kamu tentukan sendiri:

```bash
keytool -genkeypair -v -keystore courthub-release.jks -alias courthub -keyalg RSA -keysize 2048 -validity 10000
```

Lalu salin `keystore.properties.example` menjadi `keystore.properties`, isi password-nya, dan jalankan:

```bash
./gradlew assembleRelease      # app/build/outputs/apk/release/app-release.apk
```

- `keystore.properties` dan `*.jks` tidak ikut ke Git. Simpan cadangannya: tanpa keystore yang sama, aplikasi yang sudah terpasang tidak bisa diperbarui.
- Tanpa `keystore.properties`, hasilnya `app-release-unsigned.apk` yang tidak bisa dipasang.
- Minify (R8) dimatikan karena Gson dan Retrofit memakai reflection.

## Mengatur Alamat Server

Buka **Pengaturan Server** (ikon gerigi di halaman Login, atau menu titik tiga di Beranda), isi alamatnya, tekan **Tes Koneksi**, lalu **Simpan**. Alamat baru langsung dipakai tanpa restart.

| Perangkat | Alamat |
| --- | --- |
| Emulator | `http://10.0.2.2:3000/api/` (default) |
| HP fisik | `http://<IP-laptop>:3000/api/`, contoh `http://192.168.1.5:3000/api/` |

Untuk HP fisik:

- HP dan laptop harus di Wi-Fi yang sama.
- Cek IP laptop dengan `ipconfig` (Windows), bagian **IPv4 Address**.
- Kalau tetap tidak terhubung, izinkan port 3000 di Windows Firewall.

Server lokal memakai HTTP biasa, jadi cleartext HTTP diizinkan juga di versi rilis (`network_security_config.xml`).

## Akun Demo

Isi data demo dengan `npm run db:seed:demo` di repo backend (hapus dengan `npm run db:seed:demo:undo`). Semua email berakhiran `@demo.courthub.id`:

| Peran | Email |
| --- | --- |
| Pengurus | `laras.kusumawardani@demo.courthub.id` |
| Anggota | `raka.pradipta@demo.courthub.id` (dan 14 anggota lain) |

Password semua akun demo adalah nilai `DEMO_PASSWORD` di file `.env` backend, yang diisi sebelum menjalankan seeder.

## Izin Aplikasi

| Izin | Alasan |
| --- | --- |
| `INTERNET` | Mengakses backend CourtHub |
| `CAMERA` | Memindai QR presensi. Diminta saat layar scan dibuka; kalau ditolak, kode bisa diketik |
| `POST_NOTIFICATIONS` | Menampilkan notifikasi di Android 13+. Diminta sekali saat pertama masuk Beranda |

Memilih foto memakai pemilih foto sistem dan file CSV disimpan di penyimpanan internal, jadi izin penyimpanan tidak dibutuhkan. Library (mis. WorkManager) menambahkan beberapa izin biasa yang tidak perlu persetujuan pengguna.

## File Laporan CSV

**Lokasi:** `/data/data/com.zaknis.courthub/files/laporan/` (penyimpanan internal, tanpa permission). Bisa dilihat lewat Android Studio → **Device Explorer** pada build debug. File ikut terhapus kalau aplikasi di-uninstall atau datanya dibersihkan, jadi bagikan dulu file yang perlu disimpan.

**Nama file:** `<jenis>_<dari>_sd_<sampai>_<waktu ekspor WIB>.csv`, contoh `rekap-presensi_2026-12-01_sd_2026-12-31_20261229-203400.csv`. Jenisnya `rekap-presensi`, `rekap-kas`, atau `statistik-pemain`.

**Isi:** CSV sesuai RFC 4180 (pemisah koma, UTF-8 dengan BOM): header kolom, baris data, satu baris kosong, lalu `Ringkasan,<nama>,<nilai>`. Angka ditulis polos dengan titik desimal.

**Membaca tanpa internet:** buka **Laporan → File Laporan**, lalu ketuk filenya. Isinya dibaca langsung dari perangkat. Internet hanya dibutuhkan untuk membuat laporan baru. Kalau server tidak terjangkau saat aplikasi dibuka, pengguna yang masih login tetap masuk Beranda memakai data login terakhir.

**Membuka di Excel:** kalau pengaturan regional Windows memakai titik koma sebagai pemisah (umum untuk Indonesia), klik dua kali akan menaruh semua isi di satu kolom. Pakai **Data → From Text/CSV** dan pilih pemisah koma. Google Sheets langsung membacanya dengan benar.

## Cara Kerja Notifikasi

Aplikasi tidak memakai push (FCM). Notifikasi baru diambil dari backend oleh WorkManager:

- **Berkala setiap 15 menit** selama login dan ada internet. 15 menit adalah interval terpendek yang diizinkan Android, dan sistem bisa menundanya lagi saat HP lama tidak dipakai (Doze) atau hemat baterai. Jadi notifikasi bisa terlambat.
- **Setiap aplikasi dibuka kembali**, supaya langsung terbaru.
- Sinkronisasi pertama setelah login hanya mencatat notifikasi terakhir, sehingga notifikasi lama tidak muncul sekaligus.
- Tipe yang dimatikan di Pengaturan Notifikasi tidak muncul sebagai notifikasi sistem, tetapi tetap ada di riwayat.

**Pengingat latihan** dijadwalkan di HP untuk jadwal aktif sampai 7 hari ke depan, setiap kali jadwal dimuat dan setelah sinkronisasi. Jadwal yang diubah, dibatalkan, atau dihapus ikut diperbarui pada kesempatan itu.

Semua pekerjaan latar dibatalkan saat logout atau sesi berakhir. Di Android 13+ izin notifikasi diminta sekali saat pertama masuk Beranda; setelah itu bisa diubah lewat **Pengaturan Notifikasi** (menu titik tiga di Beranda). Build debug punya tombol **Sinkron Sekarang** di layar itu untuk pengujian.

## Progres Mingguan

| Minggu | Progres |
| --- | --- |
| Minggu 1 (15–21 Des) | Setup project, jaringan & token, login/register/ganti password, beranda per role, kelola anggota, profil |
| Minggu 2 (22–28 Des) | Jadwal latihan: daftar, kalender, detail, dan form tambah/ubah; presensi: sesi QR, scan/kode, izin, koreksi, rekap; pertandingan: daftar & rekor, roster, skor per babak; statistik: input box score, rata-rata & grafik tren, leaderboard; iuran: tagihan, unggah & verifikasi bukti, catat tunai, rekap kas, pengingat. Minggu 2 selesai |
| Minggu 3 (mulai 29 Des) | Analisis AI: evaluasi pemain, rekomendasi latihan, saran starting five, riwayat & kuota; notifikasi: sinkronisasi latar, pengingat latihan, riwayat, badge, dan pengaturan; dashboard Beranda Pengurus dan Anggota; laporan: ekspor CSV, tabel offline, bagikan, dan hapus; finishing: keseragaman teks dan tampilan, ikon, splash, konfigurasi rilis, dan dokumentasi |

### Commit per Minggu

Jumlah commit di branch `main` kedua repo, dihitung sampai 30 Desember 2026 (Android `ee82e24`, backend `de55513`):

| Minggu | Android | Backend | Total | Isi commit |
| --- | ---: | ---: | ---: | --- |
| Minggu 1 (15–21 Des) | 0 | 4 | 4 | Backend: setup Express dan Supabase, migration dan model, autentikasi |
| Minggu 2 (22–28 Des) | 7 | 11 | 18 | Android: setup project, akun, anggota, profil, jadwal, presensi, pertandingan, statistik, iuran, analisis AI, notifikasi. Backend: modul untuk fitur yang sama |
| Minggu 3 (mulai 29 Des) | 42 | 14 | 56 | Android: dashboard, laporan CSV, `strings.xml`, konfigurasi rilis, desain ulang tampilan, screenshot. Backend: dashboard, laporan, pengamanan, data demo, dokumentasi |
| **Total** | **49** | **29** | **78** | |

Minggu dihitung berdasarkan tanggal commit, jadi bisa berbeda dari tabel progres di atas. Commit pertama repo Android dibuat 25 Desember. Riwayat lengkap: [Android](https://github.com/zaknisdev/0010_CourtHub/commits/main) dan [backend](https://github.com/zaknisdev/0010_CourtHub_backend/commits/main).

## Status Fitur

| Fitur | Status |
| --- | --- |
| Akun, sesi, dan peran | Selesai |
| Beranda Pengurus dan Anggota | Selesai |
| Profil dan foto | Selesai |
| Kelola anggota | Selesai |
| Jadwal latihan | Selesai |
| Presensi QR/kode dan izin | Selesai |
| Pertandingan, roster, dan skor | Selesai |
| Statistik dan leaderboard | Selesai |
| Iuran dan rekap kas | Selesai |
| Analisis AI | Selesai |
| Notifikasi dan pengingat | Selesai |
| Laporan CSV | Selesai |
