package com.zaknis.courthub.util

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.reflect.TypeToken
import com.zaknis.courthub.data.remote.dto.ApiResponse
import com.zaknis.courthub.data.remote.dto.FieldErrorDto

object ErrorParser {

    const val MSG_NETWORK =
        "Server tidak dapat dihubungi. Pastikan terhubung ke jaringan yang sama dengan server"
    const val MSG_INVALID_RESPONSE = "Respons server tidak dikenali. Periksa alamat server"
    const val MSG_UNEXPECTED = "Terjadi kesalahan tidak terduga"

    private val gson = Gson()
    private val errorType = object : TypeToken<ApiResponse<JsonElement>>() {}.type

    /** Mengubah body error backend menjadi [Resource.Error]. */
    fun parse(code: Int, body: String?): Resource.Error {
        val response = try {
            gson.fromJson<ApiResponse<JsonElement>?>(body, errorType)
        } catch (_: JsonParseException) {
            null // bukan JSON, mis. halaman error HTML dari server lain
        }
        return Resource.Error(
            message = response?.message?.takeIf { it.isNotBlank() } ?: "Terjadi kesalahan ($code)",
            code = code,
            fieldErrors = parseFieldErrors(response?.data),
            data = response?.data as? JsonObject,
        )
    }

    private fun parseFieldErrors(data: JsonElement?): Map<String, String> {
        if (data == null || !data.isJsonArray) return emptyMap()
        return try {
            data.asJsonArray
                .map { gson.fromJson(it, FieldErrorDto::class.java) }
                .mapNotNull { error -> error?.field?.let { it to error.message.orEmpty() } }
                .toMap()
        } catch (_: JsonParseException) {
            emptyMap()
        }
    }
}
