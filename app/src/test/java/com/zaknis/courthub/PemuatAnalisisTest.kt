package com.zaknis.courthub

import com.zaknis.courthub.data.model.AiError
import com.zaknis.courthub.data.model.Analysis
import com.zaknis.courthub.data.model.HasilAnalisis
import com.zaknis.courthub.data.model.PemakaianKuota
import com.zaknis.courthub.data.model.ScopeAnalisis
import com.zaknis.courthub.data.model.Starter
import com.zaknis.courthub.data.model.TipeAnalisis
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.repository.AiRepository
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.ui.component.ai.susunLapangan
import com.zaknis.courthub.ui.screen.ai.AnalisisState
import com.zaknis.courthub.ui.screen.ai.PemuatAnalisis
import com.zaknis.courthub.util.Resource
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDateTime
import java.util.concurrent.CopyOnWriteArrayList

class PemuatAnalisisTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val server = MockWebServer()
    private val diminta = CopyOnWriteArrayList<String>()
    private lateinit var repository: AiRepository

    /** Jawaban per awalan path. */
    private var jawaban: (path: String) -> String = { "null" }

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.target.removePrefix("/api/")
                diminta += path
                val data = if (path == "ai/quota") KUOTA else jawaban(path)
                return MockResponse(body = """{"success":true,"message":"OK","data":$data}""")
            }
        }
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
        val tokenStore = TokenStore(
            PreferenceDataStoreFactory.create(scope = scope) {
                tmp.root.resolve("auth.preferences_pb")
            }
        )
        repository = AiRepository(api, AuthRepository(api, tokenStore))
    }

    @After
    fun tearDown() {
        server.close()
        scope.cancel()
    }

    private fun analisis(id: Int, dariCache: Boolean = false, kuota: PemakaianKuota? = null) =
        Analysis(
            id = id,
            scope = ScopeAnalisis.TIM,
            target = null,
            match = null,
            hasil = HasilAnalisis.StartingFive(emptyList(), ""),
            dibuatPada = LocalDateTime.of(2026, 12, 28, 12, 0),
            label = "Rekomendasi AI",
            dariCache = dariCache,
            kuota = kuota,
        )

    private fun pemuat(
        terakhir: Resource<Analysis?> = Resource.Success(null, ""),
        buat: suspend (Boolean) -> Resource<Analysis>,
    ) = PemuatAnalisis(scope, repository, { terakhir }, buat)

    private suspend fun PemuatAnalisis.tunggu(syarat: (AnalisisState) -> Boolean) =
        withTimeout(5_000) { state.first(syarat) }

    @Test
    fun `hasil tersimpan dan kuota tampil saat dibuka`() = runBlocking {
        val pemuat = pemuat(Resource.Success(analisis(7), "")) { error("tidak dipanggil") }
        pemuat.muat()
        val state = pemuat.tunggu { !it.isMemuat && it.kuota != null }
        assertEquals(7, state.hasil?.id)
        assertEquals(PemakaianKuota(2, 10), state.kuota)
    }

    @Test
    fun `hasil dari cache memberi pesan`() = runBlocking {
        val pemuat = pemuat {
            Resource.Success(analisis(8, dariCache = true, PemakaianKuota(3, 10)), "")
        }
        pemuat.buat(paksa = false)
        val state = pemuat.tunggu { it.hasil != null }
        assertEquals("Data belum berubah, menampilkan hasil tersimpan", state.pesan)
        assertEquals(PemakaianKuota(3, 10), state.kuota)
    }

    @Test
    fun `hasil lama tetap ada saat gagal dan coba lagi mengulang paksa`() = runBlocking {
        val paksa = CopyOnWriteArrayList<Boolean>()
        val pemuat = pemuat(Resource.Success(analisis(7), "")) {
            paksa += it
            Resource.Error("Server bermasalah", code = 500)
        }
        pemuat.muat()
        pemuat.tunggu { !it.isMemuat }
        pemuat.buat(paksa = true)
        val state = pemuat.tunggu { it.error != null }
        assertEquals(AiError.Umum("Server bermasalah"), state.error)
        assertEquals(7, state.hasil?.id)

        pemuat.cobaLagi()
        pemuat.tunggu { paksa.size == 2 && !it.isMembuat }
        assertEquals(listOf(true, true), paksa.toList())
    }

    @Test
    fun `gagal memuat riwayat lalu coba lagi memuat ulang`() = runBlocking {
        val pemuat = pemuat(Resource.Error("Tidak ada koneksi")) { error("tidak dipanggil") }
        pemuat.muat()
        assertEquals("Tidak ada koneksi", pemuat.tunggu { !it.isMemuat }.errorMuat)
        pemuat.cobaLagi()
        assertTrue(pemuat.state.value.isMemuat || pemuat.state.value.errorMuat != null)
    }

    @Test
    fun `latihan tim terakhir dicari melewati program pemain`() = runBlocking {
        fun halaman(page: Int, scope: String) =
            """{"items":[{"id":$page,"tipe":"LATIHAN","scope":"$scope","target":null,
                "match":null,"dibuat_pada":"2026-12-28T05:00:00.000Z","label":"Rekomendasi AI",
                "hasil":{"fokus":["Passing"],"frekuensi_per_minggu":3,"program":[],
                "catatan":"-"}}],
                "pagination":{"page":$page,"limit":20,"total":60,"totalPages":3}}"""
        jawaban = { if ("page=2" in it) halaman(2, "tim") else halaman(1, "pemain") }

        val hasil = repository.terakhir(TipeAnalisis.LATIHAN, ScopeAnalisis.TIM)
        assertEquals(2, (hasil as Resource.Success).data?.id)
        assertEquals(2, diminta.size)
    }

    // --- Lapangan ---

    private fun starter(kode: String, posisi: String) = Starter(kode, null, posisi, "")

    @Test
    fun `lima pemain selalu mendapat tempat berbeda`() {
        val susunan = susunLapangan(
            listOf(
                starter("P1", "PG"),
                starter("P2", "PG"),
                starter("P3", "C"),
                starter("P4", "Guard"),
                starter("P5", "SF"),
            )
        )
        assertEquals(setOf("PG", "SG", "SF", "PF", "C"), susunan.keys)
        assertEquals(5, susunan.values.map { it.kode }.toSet().size)
        assertEquals("P1", susunan["PG"]?.kode)
        assertEquals("P3", susunan["C"]?.kode)
        assertNotNull(susunan["SG"])
        assertNull(susunLapangan(emptyList())["PG"])
    }

    private companion object {
        const val KUOTA =
            """{"terpakai":2,"batas":10,"sisa":8,"reset_pada":"2026-12-28T17:00:00.000Z"}"""
    }
}
