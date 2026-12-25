package com.zaknis.courthub.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Format seragam semua response backend: { success, message, data }. */
data class ApiResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String?,
    @SerializedName("data") val data: T?,
)

/** Satu item error validasi (400): { field, message }. */
data class FieldErrorDto(
    @SerializedName("field") val field: String?,
    @SerializedName("message") val message: String?,
)

data class HealthDto(
    @SerializedName("time") val time: String?,
)
