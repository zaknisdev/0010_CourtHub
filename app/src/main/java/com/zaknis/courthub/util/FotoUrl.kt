package com.zaknis.courthub.util

import com.zaknis.courthub.data.local.SettingsStore
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Alamat gambar bukti bayar. Host-nya diganti HostInterceptor, jadi hanya bisa dimuat dengan
 * ImageLoader khusus bukti di AppContainer.
 */
fun buildBuktiUrl(paymentId: Int): String =
    "${SettingsStore.DEFAULT_SERVER_URL}fees/payments/$paymentId/bukti"

/**
 * Alamat lengkap foto: skema, host, dan port dari [serverUrl] (path "/api/" dibuang) digabung
 * dengan [fotoUrl] dari backend, mis. "/uploads/profiles/abc.jpg".
 *
 * @param versi waktu foto terakhir diubah, supaya cache Coil tidak menampilkan foto lama.
 * @return null kalau tidak ada foto atau alamat server tidak valid.
 */
fun buildFotoUrl(serverUrl: String, fotoUrl: String?, versi: Long): String? {
    if (fotoUrl.isNullOrBlank()) return null
    return serverUrl.toHttpUrlOrNull()
        ?.newBuilder()
        ?.encodedPath("/")
        ?.addPathSegments(fotoUrl.trimStart('/'))
        ?.query(null)
        ?.addQueryParameter("v", versi.toString())
        ?.build()
        ?.toString()
}
