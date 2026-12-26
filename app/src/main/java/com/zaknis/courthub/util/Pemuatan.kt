package com.zaknis.courthub.util

/** Jenis pemuatan daftar berhalaman. */
enum class Pemuatan {
    /** Daftar dikosongkan dan dimuat dari halaman pertama. */
    AWAL,

    /** Tarik untuk memuat ulang. */
    SEGARKAN,

    /** Memuat ulang semua halaman yang sudah terbuka tanpa indikator, posisi scroll tetap. */
    DIAM,

    HALAMAN_BERIKUTNYA,
}
