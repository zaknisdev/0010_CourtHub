package com.zaknis.courthub.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

object Role {
    const val PENGURUS = "PENGURUS"
    const val ANGGOTA = "ANGGOTA"
}

/** Ringkasan user yang sedang login. */
data class UserSummary(
    val id: Int,
    val nama: String,
    val role: String,
    val status: String,
    val harusGantiPassword: Boolean,
    /** Path relatif dari backend, null = tidak ada foto. */
    val fotoUrl: String? = null,
)

class TokenStore(private val dataStore: DataStore<Preferences>) {

    val accessToken: Flow<String?> =
        dataStore.data.map { it[KEY_ACCESS_TOKEN] }.distinctUntilChanged()

    val refreshToken: Flow<String?> =
        dataStore.data.map { it[KEY_REFRESH_TOKEN] }.distinctUntilChanged()

    val user: Flow<UserSummary?> = dataStore.data.map { prefs ->
        prefs[KEY_USER_ID]?.let { id ->
            UserSummary(
                id = id,
                nama = prefs[KEY_USER_NAMA].orEmpty(),
                role = prefs[KEY_USER_ROLE].orEmpty(),
                status = prefs[KEY_USER_STATUS].orEmpty(),
                harusGantiPassword = prefs[KEY_USER_HARUS_GANTI_PASSWORD] ?: false,
                fotoUrl = prefs[KEY_USER_FOTO_URL],
            )
        }
    }.distinctUntilChanged()

    suspend fun save(accessToken: String, refreshToken: String, user: UserSummary) {
        dataStore.edit {
            it[KEY_ACCESS_TOKEN] = accessToken
            it[KEY_REFRESH_TOKEN] = refreshToken
            it.putUser(user)
        }
    }

    /** Memperbarui data user, diabaikan kalau sesinya sudah dihapus. */
    suspend fun updateUser(user: UserSummary) {
        dataStore.edit {
            if (KEY_REFRESH_TOKEN in it) it.putUser(user)
        }
    }

    /** Memperbarui foto, diabaikan kalau [userId] bukan user yang sedang login. */
    suspend fun updateFoto(userId: Int, fotoUrl: String?) {
        dataStore.edit {
            if (it[KEY_USER_ID] == userId) it.putFotoUrl(fotoUrl)
        }
    }

    private fun MutablePreferences.putUser(user: UserSummary) {
        this[KEY_USER_ID] = user.id
        this[KEY_USER_NAMA] = user.nama
        this[KEY_USER_ROLE] = user.role
        this[KEY_USER_STATUS] = user.status
        this[KEY_USER_HARUS_GANTI_PASSWORD] = user.harusGantiPassword
        putFotoUrl(user.fotoUrl)
    }

    private fun MutablePreferences.putFotoUrl(fotoUrl: String?) {
        if (fotoUrl == null) remove(KEY_USER_FOTO_URL) else this[KEY_USER_FOTO_URL] = fotoUrl
    }

    /**
     * Menyimpan hasil rotasi token, hanya jika [oldRefreshToken] masih token yang tersimpan.
     * Tanpa cek ini, refresh yang selesai setelah logout akan menghidupkan kembali sesi.
     *
     * @return true kalau token diganti.
     */
    suspend fun replaceTokens(
        oldRefreshToken: String,
        accessToken: String,
        refreshToken: String,
    ): Boolean {
        var replaced = false
        dataStore.edit {
            replaced = it[KEY_REFRESH_TOKEN] == oldRefreshToken
            if (replaced) {
                it[KEY_ACCESS_TOKEN] = accessToken
                it[KEY_REFRESH_TOKEN] = refreshToken
            }
        }
        return replaced
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
        val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val KEY_USER_ID = intPreferencesKey("user_id")
        val KEY_USER_NAMA = stringPreferencesKey("user_nama")
        val KEY_USER_ROLE = stringPreferencesKey("user_role")
        val KEY_USER_STATUS = stringPreferencesKey("user_status")
        val KEY_USER_HARUS_GANTI_PASSWORD = booleanPreferencesKey("user_harus_ganti_password")
        val KEY_USER_FOTO_URL = stringPreferencesKey("user_foto_url")
    }
}
