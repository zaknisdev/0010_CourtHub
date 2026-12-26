package com.zaknis.courthub

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.gson.JsonParser
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.local.UserSummary
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.MemberRepository
import com.zaknis.courthub.ui.screen.member.MemberInput
import com.zaknis.courthub.util.Resource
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Menguji bentuk request yang dikirim ke endpoint /members. */
class MemberRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val server = MockWebServer()
    private lateinit var tokenStore: TokenStore
    private lateinit var repository: MemberRepository

    @Before
    fun setUp() {
        server.start()
        tokenStore = TokenStore(
            PreferenceDataStoreFactory.create(scope = scope) {
                tmp.root.resolve("auth.preferences_pb")
            }
        )
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
        repository = MemberRepository(api, AuthRepository(api, tokenStore))
    }

    @After
    fun tearDown() {
        server.close()
        scope.cancel()
    }

    @Test
    fun `filter kosong tidak ikut dikirim`() = runBlocking {
        enqueue(200, PAGE)
        val result = repository.list(page = 2, q = "  ")

        assertEquals("/api/members?page=2&limit=20", server.takeRequest().target)
        val data = (result as Resource.Success).data
        assertEquals("Budi", data.items.single().nama)
        assertEquals(3, data.pagination.totalPages)
    }

    @Test
    fun `semua filter dikirim sebagai query`() = runBlocking {
        enqueue(200, PAGE)
        repository.list(page = 1, q = " budi ", posisi = "PG", angkatan = 2023, status = "AKTIF")

        assertEquals(
            "/api/members?q=budi&posisi=PG&angkatan=2023&status=AKTIF&page=1&limit=20",
            server.takeRequest().target,
        )
    }

    @Test
    fun `field opsional yang dikosongkan tetap dikirim supaya terhapus`() = runBlocking {
        enqueue(200, MEMBER)
        repository.update(7, MemberInput(nama = " Budi ", nim = "20230140010").toRequest())

        val request = server.takeRequest()
        val body = JsonParser.parseString(request.body!!.utf8()).asJsonObject
        assertEquals("PUT /api/members/7", "${request.method} ${request.target}")
        assertEquals("Budi", body["nama"].asString)
        listOf("posisi", "nomor_punggung", "tinggi_cm").forEach {
            assertEquals(it, "", body[it].asString)
        }
    }

    @Test
    fun `aksi tanpa body dan alasan kosong`() = runBlocking {
        enqueue(200, MEMBER)
        enqueue(200, MEMBER)
        assertTrue(repository.approve(7) is Resource.Success)
        assertTrue(repository.reject(7, " ") is Resource.Success)

        assertEquals("/api/members/7/approve", server.takeRequest().target)
        assertEquals("{}", server.takeRequest().body!!.utf8())
    }

    @Test
    fun `403 memperbarui role yang tersimpan`() = runBlocking {
        tokenStore.save("a", "r", UserSummary(7, "Budi", Role.PENGURUS, "AKTIF", false))
        server.enqueue(
            MockResponse(403, body = """{"success":false,"message":"Akses ditolak","data":null}""")
        )
        enqueue(200, MEMBER)

        val result = repository.list(page = 1) as Resource.Error

        assertEquals("Akses ditolak", result.message)
        assertEquals(Role.ANGGOTA, tokenStore.user.first()?.role)
    }

    private fun enqueue(code: Int, data: String) =
        server.enqueue(MockResponse(code, body = """{"success":true,"message":"ok","data":$data}"""))

    private companion object {
        const val MEMBER = """{"id":7,"nama":"Budi","nim":"20230140010","email":"b@b.c",
            "no_hp":"0812345678","role":"ANGGOTA","status":"AKTIF","angkatan":2023,"posisi":null,
            "nomor_punggung":null,"tinggi_cm":null,"foto_path":null,"harus_ganti_password":false,
            "created_at":"2026-12-15T10:00:00.000Z"}"""
        const val PAGE =
            """{"items":[$MEMBER],"pagination":{"page":2,"limit":20,"total":41,"totalPages":3}}"""
    }
}
