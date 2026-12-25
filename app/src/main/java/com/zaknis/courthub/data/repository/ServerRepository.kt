package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.local.SettingsStore
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.dto.HealthDto
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.safeApiCall
import kotlinx.coroutines.flow.Flow

/** Alamat server dan pengecekan koneksinya. */
class ServerRepository(
    private val api: ApiService,
    private val settingsStore: SettingsStore,
) {
    val serverUrl: Flow<String> = settingsStore.serverUrl

    /** @return alamat yang disimpan, atau null kalau tidak valid. */
    suspend fun saveServerUrl(input: String): String? = settingsStore.saveServerUrl(input)

    suspend fun checkHealth(): Resource<HealthDto> = safeApiCall { api.health() }
}
