package com.zaknis.courthub.data.model

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.zaknis.courthub.data.remote.dto.AiBusyDto
import com.zaknis.courthub.data.remote.dto.AiQuotaDto
import com.zaknis.courthub.util.ErrorKhusus
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.parseWaktuWib
import java.time.LocalDateTime

/** Penyebab gagalnya endpoint /ai. Pesan dari server tetap ada di [Resource.Error.message]. */
sealed class AiError : ErrorKhusus {

    /** 422: statistiknya kurang dari jumlah pertandingan minimal. */
    data object DataBelumCukup : AiError()

    /** 429. @property resetPada WIB */
    data class KuotaHabis(val resetPada: LocalDateTime) : AiError()

    /** 503. @property terakhir hasil tersimpan yang masih bisa ditampilkan, null kalau tidak ada. */
    data class LayananSibuk(val terakhir: Analysis?) : AiError()

    /** 502: jawaban AI tidak sesuai format, boleh langsung dicoba lagi. */
    data object ResponsTidakValid : AiError()

    /** Selain di atas, mis. jaringan, 403, atau 409 roster belum lengkap. */
    data class Umum(val pesan: String) : AiError()
}

/** Selalu terisi untuk error dari AiRepository. */
val Resource.Error.ai: AiError get() = khusus as? AiError ?: AiError.Umum(message)

private val gson = Gson()

internal fun Resource.Error.toAiError(): AiError = when (code) {
    422 -> AiError.DataBelumCukup
    429 -> bacaData { gson.fromJson(it, AiQuotaDto::class.java).resetPada }
        ?.let { waktu -> bacaData { AiError.KuotaHabis(parseWaktuWib(waktu)) } }
        ?: AiError.Umum(message)
    502 -> AiError.ResponsTidakValid
    503 -> AiError.LayananSibuk(
        bacaData { gson.fromJson(it, AiBusyDto::class.java).terakhir?.toAnalysis() }
    )
    else -> AiError.Umum(message)
}

/** null kalau `data` tidak ada atau isinya tidak dikenali; error aslinya tetap harus sampai. */
private fun <T> Resource.Error.bacaData(baca: (JsonObject) -> T?): T? =
    data?.let { runCatching { baca(it) }.getOrNull() }
