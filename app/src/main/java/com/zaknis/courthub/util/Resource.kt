package com.zaknis.courthub.util

import com.google.gson.JsonObject

/** Penyebab error yang khusus untuk satu fitur, mis. AiError. */
interface ErrorKhusus

sealed class Resource<out T> {

    data class Success<T>(val data: T, val message: String) : Resource<T>()

    /**
     * @param code status HTTP, null kalau tidak ada respons dari server.
     * @param fieldErrors pesan validasi per nama field (400), kosong kalau bukan error validasi.
     * @param data isi `data` dari server kalau berupa objek.
     * @param khusus diisi repository yang membedakan penyebab error-nya.
     */
    data class Error(
        val message: String,
        val code: Int? = null,
        val fieldErrors: Map<String, String> = emptyMap(),
        val data: JsonObject? = null,
        val khusus: ErrorKhusus? = null,
    ) : Resource<Nothing>()
}

/** Pesan untuk Snackbar. null untuk 401, karena AppNavHost sudah menampilkan "Sesi berakhir". */
internal fun Resource<*>.pesanAksi(): String? = when (this) {
    is Resource.Success -> message
    is Resource.Error -> message.takeIf { code != 401 }
}
