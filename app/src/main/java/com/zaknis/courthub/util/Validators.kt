package com.zaknis.courthub.util

/**
 * Validasi form di sisi app, aturannya mengikuti validator backend.
 * Setiap fungsi mengembalikan pesan error, atau null kalau valid.
 */
object Validators {
    private val EMAIL = Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$""")

    fun nama(value: String): String? = when {
        value.isBlank() -> "Nama wajib diisi"
        value.trim().length > 100 -> "Nama maksimal 100 karakter"
        else -> null
    }

    fun nim(value: String): String? = digits(value, "NIM", 11..11, "NIM harus 11 digit angka")

    fun email(value: String): String? = when {
        value.isBlank() -> "Email wajib diisi"
        !EMAIL.matches(value.trim()) -> "Format email tidak valid"
        value.trim().length > 100 -> "Email maksimal 100 karakter"
        else -> null
    }

    fun noHp(value: String): String? =
        digits(value, "No HP", 10..15, "No HP harus 10-15 digit angka")

    fun angkatan(value: String): String? =
        digits(value, "Angkatan", 4..4, "Angkatan harus 4 digit angka")

    fun nomorPunggung(value: String): String? =
        optionalNumber(value, 0..99, "Nomor punggung harus angka 0-99")

    fun tinggi(value: String): String? =
        optionalNumber(value, 1..999, "Tinggi harus angka 1-999 cm")

    /** Batas untuk profil sendiri lebih ketat daripada form Pengurus, dan tidak boleh kosong. */
    fun tinggiProfil(value: String): String? =
        if (value.isBlank()) {
            "Tinggi badan tidak bisa dikosongkan"
        } else {
            optionalNumber(value, 1..250, "Tinggi badan harus angka 1-250 cm")
        }

    fun password(value: String): String? = when {
        value.isBlank() -> "Password wajib diisi"
        value.length < 8 -> "Password minimal 8 karakter"
        else -> null
    }

    fun konfirmasi(value: String, password: String): String? = when {
        value.isEmpty() -> "Konfirmasi password wajib diisi"
        value != password -> "Konfirmasi tidak sama dengan password"
        else -> null
    }

    private fun optionalNumber(value: String, range: IntRange, message: String): String? =
        message.takeIf { value.isNotBlank() && value.toIntOrNull() !in range }

    private fun digits(value: String, label: String, length: IntRange, message: String): String? =
        when {
            value.isBlank() -> "$label wajib diisi"
            value.length !in length || value.any { it !in '0'..'9' } -> message
            else -> null
        }
}

/** Membatasi isian field angka saat diketik. */
internal fun String.digitsOnly(max: Int) = filter { it in '0'..'9' }.take(max)
