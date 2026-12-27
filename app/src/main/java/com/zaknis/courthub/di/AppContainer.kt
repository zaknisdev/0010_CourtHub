package com.zaknis.courthub.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import coil3.ImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import com.zaknis.courthub.BuildConfig
import com.zaknis.courthub.data.local.SettingsStore
import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.AuthInterceptor
import com.zaknis.courthub.data.remote.HostInterceptor
import com.zaknis.courthub.data.remote.TokenAuthenticator
import com.zaknis.courthub.data.repository.AttendanceRepository
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.FeeRepository
import com.zaknis.courthub.data.repository.MatchRepository
import com.zaknis.courthub.data.repository.MemberRepository
import com.zaknis.courthub.data.repository.ProfileRepository
import com.zaknis.courthub.data.repository.ScheduleRepository
import com.zaknis.courthub.data.repository.SettingsRepository
import com.zaknis.courthub.data.repository.StatRepository
import com.zaknis.courthub.util.FotoProcessor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

private val Context.settingsDataStore by preferencesDataStore(name = "settings")
private val Context.authDataStore by preferencesDataStore(name = "auth")

/** Dependency injection manual. Dibuat sekali di [com.zaknis.courthub.CourtHubApp]. */
class AppContainer(context: Context) {

    private val settingsStore = SettingsStore(context.settingsDataStore)
    private val tokenStore = TokenStore(context.authDataStore)

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Terkirim saat refresh token ditolak; AppNavHost mengarahkan pengguna ke Login. */
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    private val hostInterceptor = HostInterceptor(settingsStore)

    // Client terpisah khusus /auth/refresh. Jangan dibuat dari apiClient.newBuilder():
    // dispatcher-nya akan ikut terpakai bersama (lihat TokenAuthenticator).
    private val refreshClient = OkHttpClient.Builder()
        .addInterceptor(hostInterceptor)
        .addDebugLogging()
        .build()

    private val apiClient = OkHttpClient.Builder()
        .addInterceptor(hostInterceptor)
        .addInterceptor(AuthInterceptor(tokenStore))
        .authenticator(
            TokenAuthenticator(
                tokenStore = tokenStore,
                refreshApi = createApi(refreshClient),
                onSessionExpired = { _sessionExpired.tryEmit(Unit) },
            )
        )
        .addDebugLogging()
        .build()

    private val api = createApi(apiClient)

    val authRepository = AuthRepository(api, tokenStore)
    val profileRepository = ProfileRepository(api, tokenStore, settingsStore)
    val memberRepository = MemberRepository(api, authRepository, profileRepository)
    val scheduleRepository = ScheduleRepository(api, authRepository)
    val attendanceRepository = AttendanceRepository(api, authRepository)
    val matchRepository = MatchRepository(api, authRepository)
    val statRepository = StatRepository(api, authRepository)
    val feeRepository = FeeRepository(api, authRepository)
    val settingsRepository = SettingsRepository(api, settingsStore)
    val fotoProcessor = FotoProcessor(context)

    /**
     * Khusus gambar bukti bayar: memakai [apiClient] supaya request-nya membawa token dan token
     * yang kedaluwarsa ikut diperbarui.
     *
     * Tanpa cache, karena alamatnya tetap sama setelah bukti diganti (Pengurus tidak boleh
     * memverifikasi gambar lama), dan bukti transfer tidak perlu tertinggal di perangkat.
     */
    val buktiImageLoader: ImageLoader by lazy {
        ImageLoader.Builder(context.applicationContext)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { apiClient })) }
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.DISABLED)
            .build()
    }

    private fun createApi(client: OkHttpClient): ApiService = Retrofit.Builder()
        // Host sebenarnya diatur HostInterceptor; dari sini hanya path /api/ yang terpakai.
        .baseUrl(SettingsStore.DEFAULT_SERVER_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ApiService::class.java)

    /**
     * Dipasang sebagai network interceptor supaya percobaan ulang setelah 401 ikut tercatat.
     * Level BASIC: password dan token di body/header tidak masuk Logcat.
     */
    private fun OkHttpClient.Builder.addDebugLogging() = apply {
        if (BuildConfig.DEBUG) {
            addNetworkInterceptor(
                HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC)
            )
        }
    }
}
