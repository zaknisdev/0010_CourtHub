package com.zaknis.courthub

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.gson.JsonParser
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.local.UserSummary
import com.zaknis.courthub.data.model.JadwalSesi
import com.zaknis.courthub.data.model.KodeSesi
import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.data.model.StatusPresensi
import com.zaknis.courthub.data.model.normalkanKode
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.repository.AttendanceRepository
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.ui.screen.attendance.validasiAlasanIzin
import com.zaknis.courthub.ui.screen.schedule.ScheduleDetailUiState
import com.zaknis.courthub.util.DaftarBerhalaman
import com.zaknis.courthub.util.ErrorParser
import com.zaknis.courthub.util.Halaman
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.formatPersen
import com.zaknis.courthub.util.hariIniWib
import com.zaknis.courthub.util.parseWaktuWib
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
import org.junit.Assert.assertNotNull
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
import java.time.LocalTime

class AttendanceTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val server = MockWebServer()
    private lateinit var tokenStore: TokenStore
    private lateinit var repository: AttendanceRepository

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
        repository = AttendanceRepository(api, AuthRepository(api, tokenStore))
    }

    @After
    fun tearDown() {
        server.close()
        scope.cancel()
    }

    // --- Sesi ---

    @Test
    fun `buka sesi mengembalikan id sesi`() = runBlocking {
        enqueue("""{"session":${sesi(9)},"qrText":"COURTHUB:ABC234"}""")

        assertEquals(9, (repository.bukaSesi(3) as Resource.Success).data)
        assertRequest("POST", "/api/attendance/sessions", """{"schedule_id":3}""")
    }

    @Test
    fun `detail sesi terbuka memuat kode, presensi, dan yang belum`() = runBlocking {
        enqueue(detail(ditutup = "null", belum = """[{"id":5,"nama":"Cici","nim":"3"}]"""))

        val data = (repository.detailSesi(9) as Resource.Success).data

        assertTrue(data.sesi.isTerbuka)
        assertEquals(KodeSesi("ABC234", "COURTHUB:ABC234"), data.kode)
        assertEquals(JADWAL, data.sesi.jadwal)
        val presensi = data.presensi.single()
        assertEquals(StatusPresensi.IZIN, presensi.status)
        assertEquals("Ani", presensi.orang.nama)
        assertEquals(LocalDateTime.of(2026, 12, 26, 16, 5), presensi.waktu)
        assertEquals(5, data.belumPresensi.single().userId)
        assertEquals(1, data.ringkasan[StatusPresensi.IZIN])
    }

    @Test
    fun `kode sesi yang sudah ditutup tidak ditampilkan lagi`() = runBlocking {
        enqueue(detail(ditutup = "\"2026-12-26T11:00:00.000Z\"", belum = "[]"))

        val data = (repository.detailSesi(9) as Resource.Success).data

        assertFalse(data.sesi.isTerbuka)
        assertNull(data.kode)
    }

    @Test
    fun `status yang tidak dikenal menjadi error`() = runBlocking {
        enqueue(detail("null", "[]").replace("IZIN", "LIBUR"))
        assertEquals(ErrorParser.MSG_UNEXPECTED, (repository.detailSesi(9) as Resource.Error).message)
    }

    @Test
    fun `sesi milik jadwal dicari lewat tanggalnya`() = runBlocking {
        val halaman = """{"items":[${sesi(8, jadwalId = 2)},${sesi(9)}],$SATU_HALAMAN}"""
        repeat(2) { enqueue(halaman) }

        assertEquals(9, (repository.cariIdSesi(jadwal()) as Resource.Success).data)
        assertTrue(repository.cariIdSesi(jadwal().copy(id = 99)) is Resource.Error)
        assertEquals(
            "/api/attendance/sessions?dari=2026-12-26&sampai=2026-12-26&page=1&limit=100",
            server.takeRequest().target,
        )
    }

    @Test
    fun `tutup sesi mengembalikan ringkasan`() = runBlocking {
        enqueue("""{"hadir":3,"terlambat":1,"izin":1,"sakit":0,"alpa":2,"total":7}""")

        val data = (repository.tutupSesi(9) as Resource.Success).data

        assertRequest("PATCH", "/api/attendance/sessions/9/close")
        assertEquals(7, data.total)
        assertEquals(2, data[StatusPresensi.ALPA])
    }

    @Test
    fun `koreksi tidak mengirim user_id dan catat manual mengirimnya`() = runBlocking {
        repeat(2) { enqueue("{}") }
        repository.koreksi(4, StatusPresensi.HADIR, null)
        repository.catatManual(9, 5, StatusPresensi.SAKIT, "Demam")

        assertRequest("PATCH", "/api/attendance/records/4", """{"status":"HADIR"}""")
        assertRequest(
            "POST",
            "/api/attendance/sessions/9/records",
            """{"user_id":5,"status":"SAKIT","alasan":"Demam"}""",
        )
    }

    @Test
    fun `403 memperbarui role yang tersimpan`() = runBlocking {
        tokenStore.save("a", "r", UserSummary(7, "Budi", Role.PENGURUS, "AKTIF", false))
        enqueueError(403, "Akses ditolak")
        enqueue("""{"id":7,"nama":"Budi","role":"ANGGOTA","status":"AKTIF"}""")

        repository.tutupSesi(9)

        assertEquals(Role.ANGGOTA, tokenStore.user.first()?.role)
    }

    // --- Rekap ---

    @Test
    fun `persentase memakai angka backend dan kosong kalau belum ada sesi`() = runBlocking {
        fun item(id: Int, total: Int, persen: Double) =
            """{"id":$id,"nama":"A","nim":"1","foto_url":null,"total_sesi":$total,"hadir":2,
                "terlambat":0,"izin":0,"sakit":0,"alpa":1,"persentase_kehadiran":$persen}"""
        enqueue("""{"periode":{},"items":[${item(1, 3, 66.7)},${item(2, 0, 0.0)}]}""")

        val hari = LocalDate.of(2026, 12, 26)
        val data = (repository.rekap(hari.minusDays(29), hari, " ") as Resource.Success).data

        assertEquals(
            "/api/attendance/recap?dari=2026-11-27&sampai=2026-12-26",
            server.takeRequest().target,
        )
        assertEquals(listOf(66.7, null), data.map { it.kehadiran.persentase })
    }

    // --- Anggota ---

    @Test
    fun `tidak ada sesi aktif bukan error`() = runBlocking {
        enqueue("null")
        assertNull((repository.sesiAktif() as Resource.Success).data.aktif)
    }

    @Test
    fun `sesi aktif memuat status saya`() = runBlocking {
        val tanpaKode = sesi(9).replace("\"kode\":\"ABC234\",", "")
        enqueue("""{"session":$tanpaKode,"presensi":null}""")
        enqueue("""{"session":$tanpaKode,"presensi":{"id":1,"status":"HADIR","waktu":"x"}}""")

        val belum = (repository.sesiAktif() as Resource.Success).data.aktif
        val sudah = (repository.sesiAktif() as Resource.Success).data.aktif

        assertNotNull(belum)
        assertNull(belum?.statusSaya)
        assertEquals(StatusPresensi.HADIR, sudah?.statusSaya)
    }

    @Test
    fun `scan mengirim isi QR apa adanya dan 409 menampilkan pesan backend`() = runBlocking {
        enqueue(
            """{"status":"TERLAMBAT","waktu":"2026-12-26T09:20:00.000Z","jadwal":$JADWAL_JSON}"""
        )
        enqueueError(409, "Kamu sudah melakukan presensi di sesi ini", """{"status":"HADIR"}""")

        val hasil = (repository.scan("COURTHUB:ABC234") as Resource.Success).data
        val ganda = repository.scan("ABC234") as Resource.Error

        assertRequest("POST", "/api/attendance/scan", """{"kode":"COURTHUB:ABC234"}""")
        assertEquals(StatusPresensi.TERLAMBAT, hasil.status)
        assertEquals(LocalTime.of(16, 20), hasil.waktu.toLocalTime())
        assertEquals("Kamu sudah melakukan presensi di sesi ini", ganda.message)
    }

    @Test
    fun `riwayat saya memuat ringkasan, periode, dan halaman`() = runBlocking {
        enqueue(
            """{"periode":{"dari":"2026-11-27","sampai":"2026-12-26"},
                "ringkasan":{"total_sesi":4,"hadir":3,"terlambat":0,"izin":0,"sakit":0,"alpa":1,
                    "persentase_kehadiran":75},
                "items":[{"id":1,"status":"ALPA","waktu":"2026-12-26T11:00:00.000Z","alasan":null,
                    "session_id":9,"tanggal":"2026-12-26","jam_mulai":"16:00",
                    "jam_selesai":"18:00","lokasi":"GOR"}],
                "pagination":{"page":1,"limit":20,"total":21,"totalPages":2}}"""
        )

        val data = (repository.riwayatSaya(1) as Resource.Success).data

        assertEquals("/api/attendance/me?page=1&limit=20", server.takeRequest().target)
        assertTrue(data.halaman.adaBerikutnya)
        assertEquals(75.0, data.kehadiran.persentase!!, 0.0)
        assertEquals(JADWAL, data.halaman.items.single().jadwal)
        assertEquals(LocalDate.of(2026, 11, 27), data.dari)
    }

    // --- Aturan tampilan ---

    @Test
    fun `kode dibersihkan sebelum dikirim`() {
        assertEquals("ABC234", normalkanKode(" abc-234 "))
        assertEquals("ABC234", normalkanKode("courthub:abc234"))
        assertEquals("ABC234", normalkanKode("ABC2345"))
        assertEquals("", normalkanKode("é- "))
    }

    @Test
    fun `alasan izin minimal 5 karakter`() {
        assertNotNull(validasiAlasanIzin("flu"))
        assertNull(validasiAlasanIzin("demam"))
    }

    @Test
    fun `sesi hanya bisa dibuka Pengurus untuk jadwal aktif hari ini`() {
        val hariIni = jadwal().copy(tanggal = hariIniWib())
        fun aksi(jadwal: Schedule, isPengurus: Boolean = true) =
            ScheduleDetailUiState(jadwal, isPengurus).let { it.bisaBukaSesi to it.bisaLihatSesi }

        assertEquals(true to false, aksi(hariIni))
        assertEquals(false to true, aksi(hariIni.copy(punyaSesiPresensi = true)))
        assertEquals(false to false, aksi(hariIni.copy(isDibatalkan = true)))
        assertEquals(false to false, aksi(hariIni.copy(tanggal = hariIniWib().plusDays(1))))
        assertEquals(false to false, aksi(hariIni.copy(punyaSesiPresensi = true), false))
    }

    @Test
    fun `format persen dan waktu`() {
        assertEquals("66,7%", formatPersen(66.7))
        assertEquals("80%", formatPersen(80.0))
        // Lewat tengah malam di Jakarta walaupun masih tanggal sebelumnya di UTC.
        assertEquals(
            LocalDateTime.of(2026, 12, 27, 0, 30),
            parseWaktuWib("2026-12-26T17:30:00.000Z"),
        )
    }

    // --- Daftar berhalaman ---

    @Test
    fun `daftar berhalaman menambah, memuat ulang, dan mempertahankan data saat gagal`() =
        runBlocking {
            val gagal = mutableListOf<String>()
            val diminta = mutableListOf<Int>()
            var putus = false
            val daftar = DaftarBerhalaman<Int>(
                scope = CoroutineScope(Dispatchers.Unconfined),
                kunci = { it },
                onGagalPerbarui = { gagal += it.message },
            ) { page ->
                diminta += page
                if (putus) {
                    Resource.Error("putus")
                } else {
                    Resource.Success(Halaman(listOf(page * 2, page * 2 + 1, 4), page < 2), "")
                }
            }

            daftar.muat(Pemuatan.DIAM)
            assertEquals(listOf(2, 3, 4), daftar.state.value.items)

            putus = true
            daftar.muatBerikutnya()
            assertEquals("putus", daftar.state.value.errorBerikutnya)
            assertEquals(listOf(2, 3, 4), daftar.state.value.items)

            putus = false
            daftar.muatBerikutnya()
            assertEquals(listOf(2, 3, 4, 5), daftar.state.value.items)
            daftar.muatBerikutnya() // sudah halaman terakhir
            daftar.muat(Pemuatan.DIAM)
            assertEquals(listOf(1, 2, 2, 1, 2), diminta)

            putus = true
            daftar.muat(Pemuatan.SEGARKAN)
            assertEquals(listOf("putus"), gagal)
            assertEquals(4, daftar.state.value.items.size)
            daftar.muat(Pemuatan.AWAL)
            assertEquals("putus", daftar.state.value.error)
        }

    private fun assertRequest(method: String, target: String, body: String? = null) {
        val request = server.takeRequest()
        assertEquals("$method $target", "${request.method} ${request.target}")
        if (body != null) {
            assertEquals(
                JsonParser.parseString(body),
                JsonParser.parseString(request.body!!.utf8()),
            )
        }
    }

    private fun enqueue(data: String) =
        server.enqueue(MockResponse(200, body = """{"success":true,"message":"ok","data":$data}"""))

    private fun enqueueError(code: Int, message: String, data: String = "null") = server.enqueue(
        MockResponse(code, body = """{"success":false,"message":"$message","data":$data}""")
    )

    private companion object {
        const val SATU_HALAMAN = """"pagination":{"page":1,"limit":100,"total":2,"totalPages":1}"""
        const val JADWAL_JSON = """{"id":1,"tanggal":"2026-12-26","jam_mulai":"16:00",
            "jam_selesai":"18:00","lokasi":"GOR","materi":null,"status":"AKTIF"}"""
        val JADWAL = JadwalSesi(
            tanggal = LocalDate.of(2026, 12, 26),
            jamMulai = LocalTime.of(16, 0),
            jamSelesai = LocalTime.of(18, 0),
            lokasi = "GOR",
            materi = null,
        )

        fun sesi(id: Int, jadwalId: Int = 1, ditutup: String = "null") =
            """{"id":$id,"kode":"ABC234","dibuka_pada":"2026-12-26T09:00:00.000Z",
                "ditutup_pada":$ditutup,
                "jadwal":${JADWAL_JSON.replace("\"id\":1", "\"id\":$jadwalId")}}"""

        fun detail(ditutup: String, belum: String) =
            """{"session":${sesi(9, ditutup = ditutup)},"qrText":"COURTHUB:ABC234",
                "ringkasan":{"hadir":0,"terlambat":0,"izin":1,"sakit":0,"alpa":0,"total":1},
                "attendances":[{"id":4,"status":"IZIN","waktu":"2026-12-26T09:05:00.000Z",
                    "alasan":"Kuliah","user":{"id":2,"nama":"Ani","nim":"1","foto_url":null}}],
                "belum_presensi":$belum}"""

        fun jadwal() = Schedule(
            id = 1,
            tanggal = LocalDate.of(2026, 12, 26),
            jamMulai = LocalTime.of(16, 0),
            jamSelesai = LocalTime.of(18, 0),
            lokasi = "GOR",
            materi = null,
            catatan = null,
            berulang = false,
            isDibatalkan = false,
            punyaSesiPresensi = false,
        )
    }
}
