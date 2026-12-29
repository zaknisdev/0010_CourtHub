package com.zaknis.courthub.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

/** Kolom dan ringkasannya berbeda per jenis laporan, jadi nilainya dibaca apa adanya. */
data class ReportDto(
    @SerializedName("periode") val periode: PeriodeDto?,
    @SerializedName("dibuat_pada") val dibuatPada: String?,
    @SerializedName("kolom") val kolom: List<String>?,
    @SerializedName("baris") val baris: List<List<JsonElement>>?,
    @SerializedName("ringkasan") val ringkasan: JsonObject?,
)
