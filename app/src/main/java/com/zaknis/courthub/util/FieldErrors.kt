package com.zaknis.courthub.util

// Untuk 409 backend hanya mengirim pesan, mis. "NIM sudah terdaftar", tanpa nama field.
private val AWALAN_KONFLIK = mapOf(
    "NIM" to "nim",
    "Email" to "email",
    "Nomor punggung" to "nomor_punggung",
    "Tagihan periode" to "periode",
)

/**
 * Memasangkan error server ke field form.
 *
 * @param fields nama field (versi backend) yang ada di form. Error untuk field lain diabaikan,
 * jadi hasil kosong berarti pesannya harus ditampilkan sebagai error umum.
 */
internal fun Resource.Error.toFieldErrors(fields: Set<String>): Map<String, String> {
    val known = fieldErrors.filterKeys { it in fields }
    if (known.isNotEmpty() || code != 409) return known
    return AWALAN_KONFLIK
        .filter { (awalan, field) -> field in fields && message.startsWith(awalan, true) }
        .entries.associate { it.value to message }
}
