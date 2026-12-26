package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.local.SettingsStore
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.ServerOverride
import com.zaknis.courthub.data.remote.dto.HealthDto
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.safeApiCall
import kotlinx.coroutines.flow.Flow

/** Alamat server (beserta pengecekan koneksinya), status onboarding, dan versi foto. */
class SettingsRepository(
    private val api: ApiService,
    private val settingsStore: SettingsStore,
) {
    val serverUrl: Flow<String> = settingsStore.serverUrl

    val onboardingSelesai: Flow<Boolean> = settingsStore.onboardingSelesai

    val fotoDiubahPada: Flow<Long> = settingsStore.fotoDiubahPada

    /** @return alamat yang disimpan, atau null kalau tidak valid. */
    suspend fun saveServerUrl(input: String): String? = settingsStore.saveServerUrl(input)

    /** Mengetes [input] tanpa menyimpannya. */
    suspend fun checkHealth(input: String): Resource<HealthDto> {
        val url = SettingsStore.normalizeServerUrl(input)
            ?: return Resource.Error(MSG_INVALID_URL)
        return safeApiCall { api.health(ServerOverride(url)) }
    }

    suspend fun setOnboardingSelesai() = settingsStore.setOnboardingSelesai()

    companion object {
        const val MSG_INVALID_URL = "Alamat server tidak valid"
    }
}
