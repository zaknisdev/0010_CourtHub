package com.zaknis.courthub

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.local.UserSummary
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.ui.screen.splash.SplashResult
import com.zaknis.courthub.ui.screen.splash.periksaSesi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class SplashTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val server = MockWebServer()
    private val user = UserSummary(1, "Zaki", "PENGURUS", "AKTIF", false)
    private lateinit var tokenStore: TokenStore
    private lateinit var auth: AuthRepository

    @Before
    fun setUp() {
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
        tokenStore = TokenStore(
            PreferenceDataStoreFactory.create(scope = scope) {
                tmp.root.resolve("auth.preferences_pb")
            }
        )
        auth = AuthRepository(api, tokenStore)
    }

    @After
    fun tearDown() {
        server.close()
        scope.cancel()
    }

    private fun jawab(code: Int) = server.enqueue(
        MockResponse(code = code, body = """{"success":false,"message":"Pesan","data":null}""")
    )

    private suspend fun periksa() = periksaSesi(auth) { true }

    @Test
    fun `server tidak terjangkau tetap masuk dengan data tersimpan`() = runBlocking {
        tokenStore.save("a", "r", user)
        server.close()

        assertEquals(SplashResult.SudahLogin(user), periksa())
        assertTrue(auth.isLoggedIn.first())
    }

    @Test
    fun `server bermasalah tetap masuk dengan data tersimpan`() = runBlocking {
        tokenStore.save("a", "r", user)
        for (code in listOf(500, 503, 429)) {
            jawab(code)
            assertEquals(SplashResult.SudahLogin(user), periksa())
        }
    }

    @Test
    fun `token ditolak menghapus sesi dan kembali ke Login`() = runBlocking {
        tokenStore.save("a", "r", user)
        jawab(401)

        assertEquals(SplashResult.KeLogin(), periksa())
        assertFalse(auth.isLoggedIn.first())
    }

    @Test
    fun `akses ditolak kembali ke Login dengan pesan server`() = runBlocking {
        tokenStore.save("a", "r", user)
        jawab(403)

        assertEquals(SplashResult.KeLogin("Pesan"), periksa())
    }

    @Test
    fun `belum login tidak menghubungi server`() = runBlocking {
        assertEquals(SplashResult.KeLogin(), periksa())
        assertEquals(SplashResult.KeOnboarding, periksaSesi(auth) { false })
        assertEquals(0, server.requestCount)
    }
}
