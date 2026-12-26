package com.zaknis.courthub

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.zaknis.courthub.data.local.SettingsStore
import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.local.UserSummary
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.AuthInterceptor
import com.zaknis.courthub.data.remote.HostInterceptor
import com.zaknis.courthub.data.remote.TokenAuthenticator
import com.zaknis.courthub.data.remote.dto.RegisterRequest
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.SettingsRepository
import com.zaknis.courthub.util.ErrorParser
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.safeApiCallNoData
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

/** Menguji interceptor, refresh token otomatis, dan penanganan error terhadap server tiruan. */
class NetworkLayerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val server = MockWebServer()
    private val requests = CopyOnWriteArrayList<RecordedRequest>()
    private val expiredEvents = AtomicInteger()

    @Volatile private var validAccess = "access-1"
    @Volatile private var validRefresh = "refresh-1"
    @Volatile private var alwaysReject = false
    @Volatile private var incompleteTokens = false
    @Volatile private var refreshOffline = false

    private lateinit var tokenStore: TokenStore
    private lateinit var settingsStore: SettingsStore
    private lateinit var repository: AuthRepository
    private lateinit var settingsRepository: SettingsRepository

    @Before
    fun setUp() = runBlocking {
        server.dispatcher = FakeBackend()
        server.start()

        fun dataStore(name: String) = PreferenceDataStoreFactory.create(scope = scope) {
            tmp.root.resolve("$name.preferences_pb")
        }
        tokenStore = TokenStore(dataStore("auth"))
        settingsStore = SettingsStore(dataStore("settings"))
        settingsStore.saveServerUrl("127.0.0.1:${server.port}")

        val host = HostInterceptor(settingsStore)
        val refreshApi = api(OkHttpClient.Builder().addInterceptor(host).build())
        val client = OkHttpClient.Builder()
            .addInterceptor(host)
            .addInterceptor(AuthInterceptor(tokenStore))
            .authenticator(
                TokenAuthenticator(tokenStore, refreshApi) { expiredEvents.incrementAndGet() }
            )
            .build()
        repository = AuthRepository(api(client), tokenStore)
        settingsRepository = SettingsRepository(api(client), settingsStore)
    }

    @After
    fun tearDown() {
        server.close()
        scope.cancel()
    }

    @Test
    fun `login menyimpan token dan user tanpa mengirim header Authorization`() = runBlocking {
        saveSession("token-lama", "refresh-lama")

        val result = repository.login("a@b.c", "benar")

        assertTrue(result is Resource.Success)
        assertEquals("access-1", tokenStore.accessToken.first())
        assertEquals("Budi", tokenStore.user.first()?.nama)
        assertNull(requests.single().headers["Authorization"])
    }

    @Test
    fun `login salah tidak memicu refresh`() = runBlocking {
        val result = repository.login("a@b.c", "salah") as Resource.Error

        assertEquals("Email atau password salah", result.message)
        assertEquals(401, result.code)
        assertEquals(0, count("/api/auth/refresh"))
    }

    @Test
    fun `banyak 401 bersamaan hanya sekali refresh`() = runBlocking {
        saveSession("kedaluwarsa", "refresh-1")

        // Lebih dari 5 (batas request per host OkHttp) supaya deadlock dispatcher ikut teruji.
        val results = List(12) { async { repository.me() } }.awaitAll()

        assertTrue(results.all { it is Resource.Success })
        assertEquals(1, count("/api/auth/refresh"))
        assertEquals("access-2", tokenStore.accessToken.first())
        assertEquals("refresh-2", tokenStore.refreshToken.first())
        assertEquals(0, expiredEvents.get())
    }

    @Test
    fun `refresh gagal menghapus token dan mengirim satu event`() = runBlocking {
        saveSession("kedaluwarsa", "refresh-dicabut")

        val results = List(6) { async { repository.me() } }.awaitAll()

        assertTrue(results.all { it is Resource.Error })
        assertFalse(repository.isLoggedIn.first())
        assertEquals(1, count("/api/auth/refresh"))
        assertEquals(1, expiredEvents.get())
    }

    @Test
    fun `request yang tetap 401 setelah refresh tidak refresh lagi`() = runBlocking {
        saveSession("kedaluwarsa", "refresh-1")
        alwaysReject = true

        assertEquals(401, (repository.me() as Resource.Error).code)
        assertEquals(1, count("/api/auth/refresh"))
        assertEquals(2, count("/api/auth/me"))
    }

    @Test
    fun `logout menghapus token walaupun server mati`() = runBlocking {
        saveSession("access-1", "refresh-1")
        server.close()

        val result = repository.logout() as Resource.Error

        assertEquals(ErrorParser.MSG_NETWORK, result.message)
        assertFalse(repository.isLoggedIn.first())
    }

    @Test
    fun `hasil refresh tidak disimpan kalau sudah logout`() = runBlocking {
        saveSession("access-1", "refresh-1")
        tokenStore.clear()

        assertFalse(tokenStore.replaceTokens("refresh-1", "access-2", "refresh-2"))
        assertNull(tokenStore.accessToken.first())
    }

    @Test
    fun `register mengirim field sesuai kontrak tanpa Authorization`() = runBlocking {
        val result = repository.register(registerRequest(nim = "20230140010"))

        assertTrue(result is Resource.Success)
        val request = requests.single()
        assertEquals("/api/auth/register", request.url.encodedPath)
        assertNull(request.headers["Authorization"])
        assertEquals(
            JsonParser.parseString(
                """{"nama":"Ani","nim":"20230140010","email":"ani@b.c","password":"rahasia1","konfirmasi_password":"rahasia1","no_hp":"081234567890","angkatan":"2023"}"""
            ),
            JsonParser.parseString(request.body?.utf8()),
        )
        // Pendaftar masih menunggu persetujuan, jadi belum dianggap login.
        assertFalse(repository.isLoggedIn.first())
    }

    @Test
    fun `register gagal validasi berisi error per field`() = runBlocking {
        val result = repository.register(registerRequest(nim = "123")) as Resource.Error

        assertEquals(400, result.code)
        assertEquals(mapOf("nim" to "nim harus 11 digit angka"), result.fieldErrors)
    }

    @Test
    fun `ganti password berhasil menghapus sesi lokal`() = runBlocking {
        saveSession("access-1", "refresh-1", harusGantiPassword = true)

        val result = repository.changePassword("lama1234", "baru1234", "baru1234")

        assertTrue(result is Resource.Success)
        val request = requests.single()
        assertEquals("PUT", request.method)
        assertEquals("Bearer access-1", request.headers["Authorization"])
        assertEquals(
            JsonParser.parseString(
                """{"password_lama":"lama1234","password_baru":"baru1234","konfirmasi_password":"baru1234"}"""
            ),
            JsonParser.parseString(request.body?.utf8()),
        )
        assertFalse(repository.isLoggedIn.first())
        assertNull(tokenStore.user.first())
    }

    @Test
    fun `ganti password gagal mempertahankan sesi`() = runBlocking {
        saveSession("access-1", "refresh-1", harusGantiPassword = true)

        val result = repository.changePassword("salah", "baru1234", "baru1234") as Resource.Error

        assertEquals("Password lama salah", result.message)
        assertTrue(repository.isLoggedIn.first())
    }

    @Test
    fun `login tanpa token di respons menjadi error`() = runBlocking {
        incompleteTokens = true

        val result = repository.login("a@b.c", "benar") as Resource.Error

        assertEquals(ErrorParser.MSG_INVALID_RESPONSE, result.message)
        assertFalse(repository.isLoggedIn.first())
    }

    @Test
    fun `refresh tanpa token di respons mengakhiri sesi`() = runBlocking {
        saveSession("kedaluwarsa", "refresh-1")
        incompleteTokens = true

        assertTrue(repository.me() is Resource.Error)
        assertFalse(repository.isLoggedIn.first())
        assertEquals(1, expiredEvents.get())
    }

    @Test
    fun `safeApiCall menangkap error tak terduga tapi meneruskan pembatalan`() {
        val result = runBlocking { safeApiCallNoData { throw IllegalStateException() } }
        assertEquals(Resource.Error(ErrorParser.MSG_UNEXPECTED), result)

        assertThrows(CancellationException::class.java) {
            runBlocking { safeApiCallNoData { throw CancellationException() } }
        }
    }

    @Test
    fun `refresh gagal karena jaringan mempertahankan token`() = runBlocking {
        saveSession("kedaluwarsa", "refresh-1")
        refreshOffline = true

        val result = repository.me() as Resource.Error

        assertEquals(ErrorParser.MSG_NETWORK, result.message)
        assertNull(result.code)
        assertTrue(repository.isLoggedIn.first())
        assertEquals(0, expiredEvents.get())
    }

    @Test
    fun `me memperbarui data user yang tersimpan`() = runBlocking {
        tokenStore.save("access-1", "refresh-1", UserSummary(1, "Lama", "ANGGOTA", "AKTIF", true))

        repository.me()

        assertEquals(UserSummary(1, "Budi", "PENGURUS", "AKTIF", false), tokenStore.user.first())
    }

    @Test
    fun `tes koneksi memakai alamat yang diketik tanpa menyimpannya`() = runBlocking {
        val saved = "http://127.0.0.1:1/api/"
        settingsStore.saveServerUrl(saved)

        assertTrue(settingsRepository.checkHealth("127.0.0.1:${server.port}") is Resource.Success)
        assertTrue(settingsRepository.checkHealth(saved) is Resource.Error)
        assertEquals(
            SettingsRepository.MSG_INVALID_URL,
            (settingsRepository.checkHealth("") as Resource.Error).message,
        )
        assertEquals(saved, settingsStore.serverUrl.first())
    }

    @Test
    fun `error validasi 400 berisi pesan per field`() {
        val error = ErrorParser.parse(
            400,
            """{"success":false,"message":"Validasi gagal","data":[{"field":"nim","message":"nim harus 11 digit angka"}]}""",
        )

        assertEquals("Validasi gagal", error.message)
        assertEquals(mapOf("nim" to "nim harus 11 digit angka"), error.fieldErrors)
        assertEquals("Terjadi kesalahan (502)", ErrorParser.parse(502, "<html>").message)
    }

    @Test
    fun `alamat server dirapikan`() {
        val expected = "http://192.168.1.5:3000/api/"
        listOf("192.168.1.5:3000", "http://192.168.1.5:3000", " $expected ").forEach {
            assertEquals(expected, SettingsStore.normalizeServerUrl(it))
        }
        assertNull(SettingsStore.normalizeServerUrl(""))
        assertNull(SettingsStore.normalizeServerUrl("ftp://192.168.1.5"))
    }

    private suspend fun saveSession(
        access: String,
        refresh: String,
        harusGantiPassword: Boolean = false,
    ) = tokenStore.save(
        access,
        refresh,
        UserSummary(1, "Budi", "PENGURUS", "AKTIF", harusGantiPassword),
    )

    private fun registerRequest(nim: String) = RegisterRequest(
        nama = "Ani",
        nim = nim,
        email = "ani@b.c",
        password = "rahasia1",
        konfirmasiPassword = "rahasia1",
        noHp = "081234567890",
        angkatan = "2023",
    )

    private fun count(path: String) = requests.count { it.url.encodedPath == path }

    private fun api(client: OkHttpClient) = Retrofit.Builder()
        .baseUrl(SettingsStore.DEFAULT_SERVER_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ApiService::class.java)

    private inner class FakeBackend : Dispatcher() {
        private val user =
            """{"id":1,"nama":"Budi","email":"a@b.c","role":"PENGURUS","status":"AKTIF","harus_ganti_password":false,"foto_path":null}"""

        override fun dispatch(request: RecordedRequest): MockResponse {
            requests += request
            val body = request.body?.utf8().orEmpty()
            return when (request.url.encodedPath) {
                "/api/health" -> ok("""{"time":"t"}""")
                "/api/auth/register" ->
                    if ("20230140010" in body) {
                        MockResponse(
                            code = 201,
                            body = """{"success":true,"message":"Registrasi berhasil","data":$user}""",
                        )
                    } else {
                        badRequest(
                            "Validasi gagal",
                            """[{"field":"nim","message":"nim harus 11 digit angka"}]""",
                        )
                    }
                "/api/auth/password" ->
                    if ("lama1234" in body) ok("null") else badRequest("Password lama salah", "null")
                "/api/auth/login" ->
                    if (incompleteTokens) {
                        ok("""{"user":$user}""")
                    } else if ("benar" in body) {
                        ok("""{"accessToken":"access-1","refreshToken":"refresh-1","user":$user}""")
                    } else {
                        unauthorized("Email atau password salah")
                    }
                "/api/auth/refresh" -> synchronized(this) {
                    if (refreshOffline) {
                        MockResponse.Builder().onRequestStart(SocketEffect.CloseSocket()).build()
                    } else if (incompleteTokens) {
                        ok("{}")
                    } else if ("\"$validRefresh\"" in body) {
                        validAccess = "access-2"
                        validRefresh = "refresh-2"
                        ok("""{"accessToken":"access-2","refreshToken":"refresh-2"}""")
                    } else {
                        unauthorized("Sesi berakhir, silakan login ulang")
                    }
                }
                "/api/auth/me" ->
                    if (!alwaysReject && request.headers["Authorization"] == "Bearer $validAccess") {
                        ok(user)
                    } else {
                        unauthorized("Token tidak valid atau kedaluwarsa")
                    }
                else -> MockResponse(code = 404)
            }
        }

        private fun ok(data: String) =
            MockResponse(body = """{"success":true,"message":"OK","data":$data}""")

        private fun badRequest(message: String, data: String) = MockResponse(
            code = 400,
            body = """{"success":false,"message":"$message","data":$data}""",
        )

        private fun unauthorized(message: String) = MockResponse(
            code = 401,
            body = """{"success":false,"message":"$message","data":null}""",
        )
    }
}
