package com.zaknis.courthub

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.gson.JsonParser
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.local.UserSummary
import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.ScheduleRepository
import com.zaknis.courthub.ui.screen.schedule.Penanda
import com.zaknis.courthub.ui.screen.schedule.ScheduleDetailUiState
import com.zaknis.courthub.ui.screen.schedule.ScheduleField
import com.zaknis.courthub.ui.screen.schedule.ScheduleInput
import com.zaknis.courthub.ui.screen.schedule.mingguDalamBulan
import com.zaknis.courthub.ui.screen.schedule.penandaTanggal
import com.zaknis.courthub.util.ErrorParser
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.formatBulan
import com.zaknis.courthub.util.formatJam
import com.zaknis.courthub.util.formatLengkap
import com.zaknis.courthub.util.formatRentang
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

class ScheduleTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val server = MockWebServer()
    private lateinit var tokenStore: TokenStore
    private lateinit var repository: ScheduleRepository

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
        repository = ScheduleRepository(api, AuthRepository(api, tokenStore))
    }

    @After
    fun tearDown() {
        server.close()
        scope.cancel()
    }

    // --- Repository ---

    @Test
    fun `filter dikirim sebagai query dan yang kosong dilewati`() = runBlocking {
        enqueue("""{"items":[$ITEM],"pagination":{"page":1,"limit":20,"total":41,"totalPages":3}}""")
        enqueue("""{"items":[],"pagination":{"page":2,"limit":20,"total":0,"totalPages":0}}""")

        val page = repository.list(1, " gor ", "AKTIF", HARI_INI, HARI_INI.plusDays(7))
        repository.list(2, "  ")

        assertEquals(
            "/api/schedules?q=gor&dari=2026-12-26&sampai=2027-01-02&status=AKTIF&page=1&limit=20",
            server.takeRequest().target,
        )
        assertEquals("/api/schedules?page=2&limit=20", server.takeRequest().target)
        val data = (page as Resource.Success).data
        assertEquals(3, data.totalPages)
        assertEquals(jadwal(), data.items.single())
    }

    @Test
    fun `data per bulan tidak punya pagination`() = runBlocking {
        enqueue("""{"items":[$ITEM],"pagination":null}""")

        val result = repository.bulan(YearMonth.of(2027, 1)) as Resource.Success

        assertEquals("/api/schedules?bulan=2027-01", server.takeRequest().target)
        assertEquals(1, result.data.size)
    }

    @Test
    fun `tanggal yang formatnya salah menjadi error`() = runBlocking {
        enqueue(ITEM.replace("2026-12-26", "26/12/2026"))
        assertEquals(ErrorParser.MSG_UNEXPECTED, (repository.detail(1) as Resource.Error).message)
    }

    @Test
    fun `aksi memakai endpoint yang benar dan data null tetap berhasil`() = runBlocking {
        repeat(3) { enqueue("null") }

        assertEquals(Resource.Success(Unit, "ok"), repository.cancel(7, " "))
        repository.cancel(7, " hujan ")
        repository.delete(7)

        val tanpaAlasan = server.takeRequest()
        assertEquals("PATCH /api/schedules/7/cancel", "${tanpaAlasan.method} ${tanpaAlasan.target}")
        assertEquals("{}", tanpaAlasan.body!!.utf8())
        assertEquals("""{"alasan":"hujan"}""", server.takeRequest().body!!.utf8())
        val hapus = server.takeRequest()
        assertEquals("DELETE /api/schedules/7", "${hapus.method} ${hapus.target}")
    }

    @Test
    fun `403 memperbarui role yang tersimpan`() = runBlocking {
        tokenStore.save("a", "r", UserSummary(7, "Budi", Role.PENGURUS, "AKTIF", false))
        server.enqueue(
            MockResponse(403, body = """{"success":false,"message":"Akses ditolak","data":null}""")
        )
        enqueue("""{"id":7,"nama":"Budi","role":"ANGGOTA","status":"AKTIF"}""")

        assertEquals("Akses ditolak", (repository.delete(1) as Resource.Error).message)
        assertEquals(Role.ANGGOTA, tokenStore.user.first()?.role)
    }

    // --- Form ---

    @Test
    fun `tambah jadwal hanya mengirim field yang diisi`() = runBlocking {
        enqueue("""{"items":[$ITEM]}""")
        enqueue("""{"items":[$ITEM]}""")
        repository.create(INPUT.toCreateRequest())
        repository.create(INPUT.copy(isBerulang = true, materi = "Dribble").toCreateRequest())

        assertBody(
            """{"tanggal":"2026-12-26","jam_mulai":"16:00","jam_selesai":"18:00","lokasi":"GOR"}"""
        )
        assertBody(
            """{"tanggal":"2026-12-26","jam_mulai":"16:00","jam_selesai":"18:00","lokasi":"GOR",
                "materi":"Dribble","ulang_mingguan":4}"""
        )
    }

    @Test
    fun `ubah jadwal mengosongkan field opsional dan tidak mengirim waktu yang terkunci`() =
        runBlocking {
            enqueue(ITEM)
            enqueue(ITEM)
            repository.update(7, INPUT.toUpdateRequest(isTerkunci = false))
            repository.update(7, INPUT.toUpdateRequest(isTerkunci = true))

            assertBody(
                """{"tanggal":"2026-12-26","jam_mulai":"16:00","jam_selesai":"18:00",
                    "lokasi":"GOR","materi":"","catatan":""}"""
            )
            assertBody("""{"lokasi":"GOR","materi":"","catatan":""}""")
        }

    @Test
    fun `validasi form`() {
        assertTrue(INPUT.validate(HARI_INI).isEmpty())
        assertEquals(
            setOf(
                ScheduleField.TANGGAL,
                ScheduleField.JAM_MULAI,
                ScheduleField.JAM_SELESAI,
                ScheduleField.LOKASI,
            ),
            ScheduleInput(lokasi = " ").validate(HARI_INI).keys,
        )
        listOf(LocalTime.of(15, 0), LocalTime.of(16, 0)).forEach {
            assertEquals(
                mapOf(ScheduleField.JAM_SELESAI to "Jam selesai harus setelah jam mulai"),
                INPUT.copy(jamSelesai = it).validate(HARI_INI),
            )
        }
    }

    @Test
    fun `tanggal lampau ditolak kecuali tidak diubah`() {
        val besok = HARI_INI.plusDays(1)
        assertEquals(setOf(ScheduleField.TANGGAL), INPUT.validate(besok).keys)
        assertTrue(INPUT.validate(besok, awal = INPUT).isEmpty())
    }

    @Test
    fun `pratinjau jadwal berulang melewati pergantian tahun`() {
        assertEquals(
            listOf("2026-12-26", "2027-01-02", "2027-01-09").map(LocalDate::parse),
            INPUT.copy(jumlahMinggu = 3).tanggalBerulang,
        )
        assertTrue(ScheduleInput().tanggalBerulang.isEmpty())
    }

    // --- Tampilan ---

    @Test
    fun `aksi mengikuti peran, status, dan sesi presensi`() {
        fun aksi(isPengurus: Boolean, jadwal: Schedule) =
            ScheduleDetailUiState(jadwal, isPengurus).let { it.bisaDiubah to it.bisaDihapus }

        assertEquals(true to true, aksi(true, jadwal()))
        assertEquals(true to false, aksi(true, jadwal().copy(punyaSesiPresensi = true)))
        assertEquals(false to true, aksi(true, jadwal().copy(isDibatalkan = true)))
        assertEquals(false to false, aksi(false, jadwal()))
    }

    @Test
    fun `kalender dimulai hari Senin`() {
        // 1 Desember 2026 jatuh pada hari Selasa.
        val desember = mingguDalamBulan(YearMonth.of(2026, 12))
        assertEquals(5, desember.size)
        assertTrue(desember.all { it.size == 7 })
        assertNull(desember.first()[0])
        assertEquals(LocalDate.of(2026, 12, 1), desember.first()[1])
        assertEquals(31, desember.flatten().filterNotNull().size)

        // Februari 2027 mulai Senin dan tepat empat minggu, tanpa sel kosong.
        val februari = mingguDalamBulan(YearMonth.of(2027, 2))
        assertEquals(4, februari.size)
        assertFalse(februari.flatten().contains(null))
    }

    @Test
    fun `penanda abu-abu hanya kalau semua jadwal dibatalkan`() {
        val batal = jadwal().copy(isDibatalkan = true)
        val besok = HARI_INI.plusDays(1)
        assertEquals(
            mapOf(HARI_INI to Penanda.AKTIF, besok to Penanda.DIBATALKAN),
            penandaTanggal(listOf(batal, jadwal(), batal.copy(tanggal = besok))),
        )
    }

    @Test
    fun `format bahasa Indonesia`() {
        assertEquals("Sabtu, 26 Des 2026", HARI_INI.formatLengkap())
        assertEquals("16.00–18.00", formatJam(LocalTime.of(16, 0), LocalTime.of(18, 0)))
        assertEquals("Desember 2026", YearMonth.of(2026, 12).formatBulan())
        assertEquals("26 Des 2026–2 Jan 2027", formatRentang(HARI_INI, HARI_INI.plusDays(7)))
        assertEquals("26 Des 2026", formatRentang(HARI_INI, HARI_INI))
    }

    private fun assertBody(expected: String) = assertEquals(
        JsonParser.parseString(expected),
        JsonParser.parseString(server.takeRequest().body!!.utf8()),
    )

    private fun enqueue(data: String) =
        server.enqueue(MockResponse(200, body = """{"success":true,"message":"ok","data":$data}"""))

    private companion object {
        val HARI_INI: LocalDate = LocalDate.of(2026, 12, 26)
        val INPUT = ScheduleInput(
            tanggal = HARI_INI,
            jamMulai = LocalTime.of(16, 0),
            jamSelesai = LocalTime.of(18, 0),
            lokasi = " GOR ",
        )
        const val ITEM = """{"id":1,"tanggal":"2026-12-26","jam_mulai":"16:00",
            "jam_selesai":"18:00","lokasi":"GOR","materi":null,"catatan":"","berulang":false,
            "status":"AKTIF","punyaSesiPresensi":false}"""

        fun jadwal() = Schedule(
            id = 1,
            tanggal = HARI_INI,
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
