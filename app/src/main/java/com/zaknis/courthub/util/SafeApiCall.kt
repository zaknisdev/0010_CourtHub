package com.zaknis.courthub.util

import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import com.zaknis.courthub.data.remote.dto.ApiResponse
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

/** Untuk endpoint yang selalu mengembalikan `data`. */
suspend fun <T : Any> safeApiCall(call: suspend () -> ApiResponse<T>): Resource<T> =
    execute(call) { response ->
        response.data
            ?.let { Resource.Success(it, response.message.orEmpty()) }
            ?: Resource.Error(ErrorParser.MSG_INVALID_RESPONSE)
    }

/** Untuk endpoint yang `data`-nya null (logout, ganti password). */
suspend fun safeApiCallNoData(call: suspend () -> ApiResponse<*>): Resource<Unit> =
    execute(call) { Resource.Success(Unit, it.message.orEmpty()) }

private suspend fun <R, T> execute(
    call: suspend () -> R,
    onSuccess: (R) -> Resource<T>,
): Resource<T> =
    try {
        onSuccess(call())
    } catch (e: HttpException) {
        ErrorParser.parse(e.code(), e.response()?.errorBody()?.string())
    } catch (_: MalformedJsonException) {
        // Turunan IOException, tapi artinya server menjawab dengan sesuatu yang bukan JSON.
        Resource.Error(ErrorParser.MSG_INVALID_RESPONSE)
    } catch (_: JsonParseException) {
        Resource.Error(ErrorParser.MSG_INVALID_RESPONSE)
    } catch (_: IOException) {
        // Termasuk ConnectException, SocketTimeoutException, dan UnknownHostException.
        Resource.Error(ErrorParser.MSG_NETWORK)
    } catch (e: CancellationException) {
        throw e // pembatalan coroutine bukan error, jangan ditelan
    } catch (_: Exception) {
        Resource.Error(ErrorParser.MSG_UNEXPECTED)
    }
