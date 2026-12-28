package com.zaknis.courthub.data.remote.dto

import com.google.gson.annotations.SerializedName

data class NotificationDto(
    @SerializedName("id") val id: Int,
    @SerializedName("judul") val judul: String,
    @SerializedName("isi") val isi: String,
    @SerializedName("tipe") val tipe: String,
    @SerializedName("dibaca") val dibaca: Boolean,
    /** Waktu ISO. */
    @SerializedName("created_at") val createdAt: String,
)

data class NotificationPageDto(
    @SerializedName("items") val items: List<NotificationDto>,
    @SerializedName("pagination") val pagination: PaginationDto,
)

data class UnreadCountDto(@SerializedName("total") val total: Int)

data class NewNotificationsDto(
    /** null kalau `after_id` tidak dikirim. */
    @SerializedName("items") val items: List<NotificationDto>?,
    /** Nilai `after_id` untuk permintaan berikutnya. */
    @SerializedName("latest_id") val latestId: Int?,
)
