package com.zaknis.courthub

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.gson.JsonParser
import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.model.AiError
import com.zaknis.courthub.data.model.ArahTren
import com.zaknis.courthub.data.model.HasilAnalisis
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.PemakaianKuota
import com.zaknis.courthub.data.model.ScopeAnalisis
import com.zaknis.courthub.data.model.StatusMatch
import com.zaknis.courthub.data.model.TipeAnalisis
import com.zaknis.courthub.data.model.ai
import com.zaknis.courthub.data.remote.AiTimeoutInterceptor
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.repository.AiRepository
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.util.ErrorParser
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Bentuk JSON-nya disalin dari jawaban backend di dokumen pengujian 2026-12-27_ai.md. */
class AiTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val server = MockWebServer()
    private lateinit var api: ApiService
    private lateinit var repository: AiRepository

    @Before
    fun setUp() {
        server.start()
        // Waktu tunggu biasa dibuat sangat pendek supaya bedanya dengan /ai cepat terlihat.
        val client = OkHttpClient.Builder()
            .addInterceptor(AiTimeoutInterceptor(batasDetik = 20))
            .readTimeout(300, TimeUnit.MILLISECONDS)
            .build()
        api = Retrofit.Builder()
            .baseUrl(server.url("/api/"))
            .client(client)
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

    private fun jawab(data: String) = server.enqueue(
        MockResponse(body = """{"success":true,"message":"OK","data":$data}""")
    )

    private fun gagal(code: Int, message: String, data: String = "null") = server.enqueue(
        MockResponse(code, body = """{"success":false,"message":"$message","data":$data}""")
    )

    private fun <T> Resource<T>.sukses() = (this as Resource.Success).data

    private fun Resource<*>.aiError() = (this as Resource.Error).ai

    private fun bodyTerkirim() = JsonParser.parseString(server.takeRequest().body!!.utf8())

    // --- Tiga bentuk hasil ---

    @Test
    fun `evaluasi pemain`() = runBlocking {
        jawab(analisis("EVALUASI", "pemain", EVALUASI, TAMBAHAN))
        val data = repository.evaluate(103).sukses()

        assertEquals(TipeAnalisis.EVALUASI, data.tipe)
        assertEquals(ScopeAnalisis.PEMAIN, data.scope)
        assertEquals("Budi", data.target?.nama)
        assertNull(data.match)
        assertEquals(LocalDateTime.of(2026, 12, 28, 12, 51, 50), data.dibuatPada)
        assertEquals("Rekomendasi AI", data.label)
        assertTrue(data.dariCache)
        assertEquals(PemakaianKuota(1, 10), data.kuota)
        assertEquals(
            HasilAnalisis.Evaluasi(
                ringkasan = "Budi tampil konsisten.",
                kekuatan = listOf("Penyelesaian akhir", "Rebound"),
                kelemahan = listOf("Turnover", "Akurasi 3 angka"),
                arahTren = ArahTren.STABIL,
                penjelasanTren = "Relatif sama.",
                perbandinganTim = "Sekitar rata-rata tim.",
            ),
            data.hasil,
        )
        assertEquals(JsonParser.parseString("""{"user_id":103,"force":false}"""), bodyTerkirim())
    }

    @Test
    fun `latihan tim`() = runBlocking {
        jawab(analisis("LATIHAN", "tim", LATIHAN, target = "null"))
        val data = repository.training(ScopeAnalisis.TIM, userId = 9, force = true).sukses()

        assertEquals(ScopeAnalisis.TIM, data.scope)
        assertNull(data.target)
        val hasil = data.hasil as HasilAnalisis.Latihan
        assertEquals(listOf("Ball handling", "Shooting"), hasil.fokus)
        assertEquals(3, hasil.frekuensiPerMinggu)
        assertEquals("Program tiruan.", hasil.catatan)
        val hari = hasil.program.single()
        assertEquals("Senin", hari.hari)
        val latihan = hari.latihan.single()
        assertEquals("Dribble zig-zag", latihan.nama)
        assertEquals(20, latihan.durasiMenit)
        assertEquals("4 x 5 kali", latihan.setRepetisi)
        // user_id tidak ikut dikirim untuk tim
        assertEquals(JsonParser.parseString("""{"scope":"tim","force":true}"""), bodyTerkirim())
    }

    @Test
    fun `starting five memetakan pemain`() = runBlocking {
        jawab(analisis("STARTING5", "tim", STARTING5, target = "null", match = MATCH))
        val data = repository.startingFive(42).sukses()

        val match = data.match!!
        assertEquals("Merpati", match.lawan)
        assertEquals(LocalDate.of(2027, 1, 4), match.tanggal)
        assertEquals(JenisMatch.LIGA, match.jenis)
        assertEquals(StatusMatch.TERJADWAL, match.status)

        val (pertama, kedua) = (data.hasil as HasilAnalisis.StartingFive).lineup
        assertEquals("P5", pertama.kode)
        assertEquals("Ani", pertama.pemain?.nama)
        assertEquals(7, pertama.pemain?.nomorPunggung)
        // Posisi yang disarankan terpisah dari posisi di profil
        assertEquals("SF", pertama.posisi)
        assertEquals("PG", pertama.pemain?.posisi)
        // Akun yang sudah tidak ada
        assertEquals("P2", kedua.kode)
        assertNull(kedua.pemain)
        assertEquals(JsonParser.parseString("""{"match_id":42,"force":false}"""), bodyTerkirim())
    }

    @Test
    fun `hasil yang tidak lengkap menjadi error`() = runBlocking {
        jawab(analisis("LATIHAN", "tim", """{"fokus":[],"program":[],"catatan":"x"}"""))
        val error = repository.detail(1) as Resource.Error
        assertEquals(AiError.Umum(ErrorParser.MSG_INVALID_RESPONSE), error.ai)
    }

    // --- Riwayat dan kuota ---

    @Test
    fun `riwayat berisi tipe campuran`() = runBlocking {
        jawab(
            """{"items":[${analisis("LATIHAN", "pemain", LATIHAN)},
            ${analisis("EVALUASI", "pemain", EVALUASI)}],
            "pagination":{"page":1,"limit":20,"total":30,"totalPages":2}}"""
        )
        val data = repository.history(1, TipeAnalisis.EVALUASI, userId = 103).sukses()

        assertEquals(
            "/api/ai/analyses?tipe=EVALUASI&user_id=103&page=1&limit=20",
            server.takeRequest().target,
        )
        assertEquals(
            listOf(TipeAnalisis.LATIHAN, TipeAnalisis.EVALUASI),
            data.items.map { it.tipe },
        )
        assertTrue(data.adaBerikutnya)
        // dariCache dan kuota tidak dikirim di riwayat
        assertFalse(data.items.first().dariCache)
        assertNull(data.items.first().kuota)
    }

    @Test
    fun `kuota direset tengah malam WIB`() = runBlocking {
        jawab("""{"terpakai":4,"batas":10,"sisa":6,"reset_pada":"2026-12-28T17:00:00.000Z"}""")
        val kuota = repository.quota().sukses()

        assertEquals("/api/ai/quota", server.takeRequest().target)
        assertEquals(6, kuota.sisa)
        assertEquals(LocalDateTime.of(2026, 12, 29, 0, 0), kuota.resetPada)
    }

    // --- Error ---

    @Test
    fun `422 data belum cukup`() = runBlocking {
        gagal(422, "Data statistik belum cukup untuk dianalisis")
        val error = repository.evaluate() as Resource.Error
        assertEquals(AiError.DataBelumCukup, error.ai)
        assertEquals("Data statistik belum cukup untuk dianalisis", error.message)
    }

    @Test
    fun `429 kuota habis membawa waktu reset`() = runBlocking {
        gagal(
            429,
            "Batas 10 analisis AI per hari sudah tercapai",
            """{"terpakai":10,"batas":10,"reset_pada":"2026-12-28T17:00:00.000Z"}""",
        )
        assertEquals(
            AiError.KuotaHabis(LocalDateTime.of(2026, 12, 29, 0, 0)),
            repository.evaluate().aiError(),
        )
    }

    @Test
    fun `429 tanpa waktu reset tetap menampilkan pesan server`() = runBlocking {
        gagal(429, "Terlalu banyak permintaan")
        assertEquals(AiError.Umum("Terlalu banyak permintaan"), repository.evaluate().aiError())
    }

    @Test
    fun `503 membawa analisis terakhir`() = runBlocking {
        gagal(503, "Sibuk", """{"terakhir":${analisis("EVALUASI", "pemain", EVALUASI)}}""")
        val error = repository.evaluate().aiError() as AiError.LayananSibuk
        assertEquals(23, error.terakhir?.id)
        assertEquals(TipeAnalisis.EVALUASI, error.terakhir?.tipe)
    }

    @Test
    fun `503 tanpa analisis terakhir`() = runBlocking {
        // null, tidak ada data, dan isi yang tidak dikenali
        listOf("""{"terakhir":null}""", "null", """{"terakhir":{"tipe":"BARU"}}""").forEach {
            gagal(503, "Sibuk", it)
            assertEquals(AiError.LayananSibuk(null), repository.evaluate().aiError())
        }
    }

    @Test
    fun `502 dan error lain`() = runBlocking {
        gagal(502, "Respons AI tidak valid, coba lagi")
        assertEquals(AiError.ResponsTidakValid, repository.evaluate().aiError())

        gagal(409, "Lengkapi roster")
        assertEquals(AiError.Umum("Lengkapi roster"), repository.startingFive(1).aiError())
    }

    // --- Waktu tunggu ---

    @Test
    fun `hanya endpoint ai yang menunggu lebih lama`() = runBlocking {
        fun lambat(data: String) = server.enqueue(
            MockResponse.Builder()
                .body("""{"success":true,"message":"OK","data":$data}""")
                .headersDelay(1, TimeUnit.SECONDS)
                .build()
        )
        lambat(analisis("EVALUASI", "pemain", EVALUASI))
        assertTrue(repository.evaluate() is Resource.Success)

        lambat("{}")
        assertTrue(runCatching { api.me() }.isFailure)
    }

    private companion object {
        const val PEMAIN =
            """{"id":103,"nama":"Budi","nomor_punggung":null,"posisi":"PG","foto_url":null}"""
        const val MATCH = """{"id":42,"lawan":"Merpati","tanggal":"2027-01-04",
            "jenis":"LIGA","status":"TERJADWAL"}"""
        const val TAMBAHAN = ""","dariCache":true,"kuota":{"terpakai":1,"batas":10}"""

        const val EVALUASI = """{"tren":{"arah":"stabil","penjelasan":"Relatif sama."},
            "kekuatan":["Penyelesaian akhir","Rebound"],
            "kelemahan":["Turnover","Akurasi 3 angka"],
            "ringkasan":"Budi tampil konsisten.","perbandingan_tim":"Sekitar rata-rata tim."}"""
        const val LATIHAN = """{"fokus":["Ball handling","Shooting"],"catatan":"Program tiruan.",
            "program":[{"hari":"Senin","fokus":"Ball handling","latihan":[
            {"nama":"Dribble zig-zag","deskripsi":"Dribble melewati cone.",
            "durasi_menit":20,"set_repetisi":"4 x 5 kali"}]}],"frekuensi_per_minggu":3}"""
        const val STARTING5 = """{"lineup":[{"kode":"P5","pemain":
            {"id":107,"nama":"Ani","nomor_punggung":7,"posisi":"PG","foto_url":null},
            "posisi":"SF","alasan":"Pemain tertinggi."},
            {"kode":"P2","pemain":null,"posisi":"SG","alasan":"P2 cocok."}],
            "catatan":"Seimbang."}"""

        fun analisis(
            tipe: String,
            scope: String,
            hasil: String,
            tambahan: String = "",
            target: String = PEMAIN,
            match: String = "null",
        ) = """{"id":23,"tipe":"$tipe","scope":"$scope","target":$target,"match":$match,
            "hasil":$hasil,"dibuat_pada":"2026-12-28T05:51:50.000Z",
            "label":"Rekomendasi AI"$tambahan}"""
    }
}
