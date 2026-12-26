package com.zaknis.courthub.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class SettingsStore(private val dataStore: DataStore<Preferences>) {

    val serverUrl: Flow<String> = dataStore.data.map { it[KEY_SERVER_URL] ?: DEFAULT_SERVER_URL }

    val onboardingSelesai: Flow<Boolean> =
        dataStore.data.map { it[KEY_ONBOARDING_SELESAI] ?: false }

    suspend fun setOnboardingSelesai() {
        dataStore.edit { it[KEY_ONBOARDING_SELESAI] = true }
    }

    /** Waktu terakhir ada foto yang diganti lewat aplikasi ini, 0 = belum pernah. */
    val fotoDiubahPada: Flow<Long> = dataStore.data.map { it[KEY_FOTO_DIUBAH_PADA] ?: 0L }

    suspend fun tandaiFotoDiubah() {
        dataStore.edit { it[KEY_FOTO_DIUBAH_PADA] = System.currentTimeMillis() }
    }

    /** @return alamat yang disimpan (sudah dirapikan), atau null kalau [input] bukan alamat valid. */
    suspend fun saveServerUrl(input: String): String? {
        val url = normalizeServerUrl(input) ?: return null
        dataStore.edit { it[KEY_SERVER_URL] = url }
        return url
    }

    companion object {
        /** 10.0.2.2 = localhost laptop jika dilihat dari emulator Android. */
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:3000/api/"

        private val KEY_SERVER_URL = stringPreferencesKey("server_url")
        private val KEY_ONBOARDING_SELESAI = booleanPreferencesKey("onboarding_selesai")
        private val KEY_FOTO_DIUBAH_PADA = longPreferencesKey("foto_diubah_pada")

        /** "192.168.1.5:3000" → "http://192.168.1.5:3000/api/" (base path backend selalu /api). */
        fun normalizeServerUrl(input: String): String? {
            val trimmed = input.trim()
            val withScheme = if ("://" in trimmed) trimmed else "http://$trimmed"
            val parsed = withScheme.toHttpUrlOrNull() ?: return null
            return HttpUrl.Builder()
                .scheme(parsed.scheme)
                .host(parsed.host)
                .port(parsed.port)
                .addPathSegments("api/")
                .build()
                .toString()
        }
    }
}
