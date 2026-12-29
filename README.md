# CourtHub AI

Aplikasi Android untuk manajemen UKM Basket: akun pengurus & anggota, jadwal, presensi, pertandingan, iuran, dan analisis AI. Aplikasi ini adalah client dari REST API CourtHub (repo `0010_CourtHub_backend`).

## Fitur

- Onboarding saat pertama kali membuka aplikasi
- Login, pendaftaran anggota, dan ganti password (wajib kalau password diatur ulang Pengurus)
- Sesi tersimpan: aplikasi langsung membuka Beranda, token diperbarui otomatis, dan kembali ke Login saat sesi berakhir
- Beranda sesuai peran dengan ringkasan yang dimuat ulang setiap kali tampil (bisa juga ditarik ke bawah):
  - Pengurus: anggota aktif dan pendaftar, rata-rata kehadiran bulan ini, rekor, tunggakan iuran, latihan berikutnya (langsung buka atau lihat sesi presensi), dan pertandingan berikutnya
  - Anggota: latihan berikutnya (tombol Presensi Sekarang saat sesi terbuka), kehadiran 30 hari terakhir, statistik, pertandingan berikutnya, dan iuran yang belum lunas
- Profil (Pengurus dan Anggota), dibuka dari avatar di Beranda:
  - ubah no HP dan tinggi badan; data lain diatur Pengurus
  - ganti atau hapus foto; foto dari galeri otomatis ditegakkan, dikecilkan (maks 1080 px), dan dikompres sebelum dikirim
- Kelola anggota (khusus Pengurus):
  - daftar dengan pencarian nama/NIM serta filter posisi, status, dan angkatan
  - persetujuan atau penolakan pendaftar baru
  - tambah dan ubah data, nonaktifkan/aktifkan, ganti peran, dan reset password dengan password sementara
  - ganti atau hapus foto anggota
- Jadwal latihan (Pengurus dan Anggota):
  - tampilan daftar per tanggal dengan pencarian lokasi/materi serta filter status dan rentang tanggal
  - tampilan kalender bulanan dengan penanda tanggal yang punya jadwal
  - khusus Pengurus: tambah jadwal (tunggal atau berulang 2–12 minggu), ubah, batalkan, dan hapus
  - jadwal yang sudah punya sesi presensi tidak bisa dihapus atau diganti tanggal dan jamnya
- Presensi latihan:
  - Pengurus membuka sesi dari detail jadwal hari ini; layar sesi menampilkan QR dan kode 6 karakter, serta daftar sudah/belum presensi yang diperbarui otomatis tiap 10 detik
  - Pengurus bisa mengoreksi status, mencatat manual, dan menutup sesi (yang belum presensi menjadi Alpa)
  - rekap persentase kehadiran per anggota dan riwayat sesi untuk rentang tanggal tertentu
  - Pengurus dan Anggota presensi dengan memindai QR atau mengetik kode, atau mengajukan izin/sakit
  - ringkasan dan riwayat kehadiran sendiri 30 hari terakhir
- Pertandingan (Pengurus dan Anggota):
  - daftar dengan rekor menang–kalah, pencarian nama lawan, serta filter jenis, status, dan hasil
  - detail dengan skor per babak dan roster
  - khusus Pengurus: tambah, ubah, batalkan, dan hapus pertandingan
  - khusus Pengurus: atur roster (maksimal 12 pemain aktif) dan isi atau koreksi skor per kuarter, termasuk babak OT kalau seri
- Statistik pemain:
  - khusus Pengurus: input box score per pertandingan dengan poin otomatis, validasi langsung, dan pembanding total poin dengan skor tim; ubah dan hapus per pemain
  - khusus Pengurus: daftar statistik semua pemain serta pencarian nama pemain atau lawan
  - statistik per pemain: rata-rata, persentase tembakan, EFF, grafik tren 5/10 pertandingan terakhir, dan riwayat per pertandingan (Anggota hanya miliknya sendiri)
  - leaderboard tim per kategori dengan filter jenis pertandingan
- Iuran:
  - khusus Pengurus: buat tagihan per periode untuk semua anggota aktif, ubah, hapus, dan sinkronkan ke anggota yang baru aktif; nominal terkunci dan tagihan tidak bisa dihapus kalau sudah ada yang lunas
  - khusus Pengurus: daftar pembayaran per anggota dengan pencarian nama/NIM dan filter status; lihat bukti, verifikasi atau tolak dengan alasan, catat tunai, dan batalkan pelunasan
  - khusus Pengurus: rekap kas (total tagihan, terbayar, tunggakan, per periode, penunggak) dengan rentang tanggal, serta kirim pengingat
  - Pengurus dan Anggota: ringkasan dan status iuran sendiri, unggah atau ganti foto bukti dari galeri (dikecilkan dan dikompres di bawah 2 MB, dengan pratinjau dan progres), dan lihat bukti layar penuh
- Analisis AI, selalu dengan label "Rekomendasi AI — keputusan akhir tetap pada pelatih/pengurus":
  - evaluasi pemain: ringkasan, kekuatan, kelemahan, tren, dan perbandingan dengan tim (Anggota hanya miliknya sendiri)
  - rekomendasi latihan per hari untuk satu pemain, atau untuk tim (khusus Pengurus)
  - khusus Pengurus: saran starting five untuk pertandingan terjadwal dengan roster minimal 5 pemain, lengkap dengan gambar posisi di lapangan
  - khusus Pengurus: pusat Analisis AI berisi kuota hari ini, tombol cepat, dan riwayat analisis
  - hasil terakhir langsung tampil saat layar dibuka; kalau datanya belum berubah, hasil tersimpan dipakai tanpa mengurangi kuota (maksimal 10 analisis per hari)
- Notifikasi (Pengurus dan Anggota):
  - lonceng di Beranda dengan jumlah belum dibaca, dan riwayat dengan filter tipe, tandai dibaca, serta geser untuk hapus (bisa diurungkan)
  - notifikasi sistem untuk jadwal, pengingat, pertandingan, dan iuran; tiap tipe bisa dimatikan
  - pengingat otomatis 2 jam sebelum latihan
- Laporan (khusus Pengurus):
  - rekap presensi, rekap kas, dan statistik pemain untuk bulan ini, bulan lalu, 3 bulan terakhir, atau rentang sendiri (maksimal 366 hari), dengan pratinjau ringkasan
  - ekspor ke file CSV di penyimpanan internal, lalu buka sebagai tabel tanpa internet, bagikan, atau hapus
- Pengaturan alamat server dengan tes koneksi
- Mode terang dan gelap

## Tech Stack

- Kotlin, Jetpack Compose, Material 3, Navigation Compose
- MVVM + Repository, dependency injection manual (`AppContainer`)
- Retrofit + OkHttp + Gson
- Coil (menampilkan foto; gambar bukti bayar lewat loader khusus yang membawa token) dan ExifInterface (orientasi foto)
- CameraX dan ML Kit (memindai QR), ZXing (membuat gambar QR)
- DataStore Preferences (token & pengaturan)
- WorkManager (sinkronisasi notifikasi dan pengingat latihan di latar)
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

## Cara Kerja Notifikasi

Aplikasi tidak memakai push (FCM). Notifikasi baru diambil dari backend oleh WorkManager:

- **Berkala setiap 15 menit** selama login dan ada internet. 15 menit adalah interval terpendek yang diizinkan Android, dan sistem bisa menundanya lagi saat HP lama tidak dipakai (Doze) atau hemat baterai. Jadi notifikasi bisa terlambat.
- **Setiap aplikasi dibuka kembali**, supaya langsung terbaru.
- Sinkronisasi pertama setelah login hanya mencatat notifikasi terakhir, sehingga notifikasi lama tidak muncul sekaligus.
- Tipe yang dimatikan di Pengaturan Notifikasi tidak muncul sebagai notifikasi sistem, tetapi tetap ada di riwayat.

**Pengingat latihan** dijadwalkan di HP untuk jadwal aktif sampai 7 hari ke depan, setiap kali jadwal dimuat dan setelah sinkronisasi. Jadwal yang diubah, dibatalkan, atau dihapus ikut diperbarui pada kesempatan itu.

Semua pekerjaan latar dibatalkan saat logout atau sesi berakhir. Di Android 13+ izin notifikasi diminta sekali saat pertama masuk Beranda; setelah itu bisa diubah lewat **Pengaturan Notifikasi** (menu titik tiga di Beranda). Build debug punya tombol **Sinkron Sekarang** di layar itu untuk pengujian.

## File Laporan CSV

**Lokasi:** `/data/data/com.zaknis.courthub/files/laporan/` (penyimpanan internal, tanpa permission). Bisa dilihat lewat Android Studio → **Device Explorer** pada build debug. File ikut terhapus kalau aplikasi di-uninstall atau datanya dibersihkan, jadi bagikan dulu file yang perlu disimpan.

**Nama file:** `<jenis>_<dari>_sd_<sampai>_<waktu ekspor WIB>.csv`, contoh `rekap-presensi_2026-12-01_sd_2026-12-31_20261229-203400.csv`. Jenisnya `rekap-presensi`, `rekap-kas`, atau `statistik-pemain`.

**Isi:** CSV sesuai RFC 4180 (pemisah koma, UTF-8 dengan BOM): header kolom, baris data, satu baris kosong, lalu `Ringkasan,<nama>,<nilai>`. Angka ditulis polos dengan titik desimal.

**Membaca tanpa internet:** buka **Laporan → File Laporan**, lalu ketuk filenya. Isinya dibaca langsung dari perangkat. Internet hanya dibutuhkan untuk membuat laporan baru dan saat aplikasi pertama dibuka, karena sesi login diperiksa ke server.

**Membuka di Excel:** kalau pengaturan regional Windows memakai titik koma sebagai pemisah (umum untuk Indonesia), klik dua kali akan menaruh semua isi di satu kolom. Pakai **Data → From Text/CSV** dan pilih pemisah koma. Google Sheets langsung membacanya dengan benar.

## Progres Mingguan

| Minggu | Progres |
| --- | --- |
| Minggu 1 (15–21 Des) | Setup project, jaringan & token, login/register/ganti password, beranda per role, kelola anggota, profil |
| Minggu 2 (22–28 Des) | Jadwal latihan: daftar, kalender, detail, dan form tambah/ubah; presensi: sesi QR, scan/kode, izin, koreksi, rekap; pertandingan: daftar & rekor, roster, skor per babak; statistik: input box score, rata-rata & grafik tren, leaderboard; iuran: tagihan, unggah & verifikasi bukti, catat tunai, rekap kas, pengingat. Minggu 2 selesai |
| Minggu 3 (mulai 29 Des) | Analisis AI: evaluasi pemain, rekomendasi latihan, saran starting five, riwayat & kuota; notifikasi: sinkronisasi latar, pengingat latihan, riwayat, badge, dan pengaturan; dashboard Beranda Pengurus dan Anggota; laporan: ekspor CSV, tabel offline, bagikan, dan hapus |
