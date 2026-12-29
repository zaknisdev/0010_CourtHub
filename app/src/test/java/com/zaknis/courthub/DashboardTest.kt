package com.zaknis.courthub

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.model.JenisLaporan
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.StatusBayar
import com.zaknis.courthub.data.model.StatusPresensi
import com.zaknis.courthub.data.model.selain
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.DashboardRepository
import com.zaknis.courthub.data.repository.NotificationRepository
import com.zaknis.courthub.data.repository.ReportRepository
import com.zaknis.courthub.ui.screen.beranda.PemuatDashboard
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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

private const val LATIHAN_5 = """{"id":5,"tanggal":"2026-12-29","jam_mulai":"19:00",
    "jam_selesai":"21:00","lokasi":"GOR","materi":""}"""
private const val LATIHAN_4 = """{"id":4,"tanggal":"2026-12-29","jam_mulai":"16:00",
    "jam_selesai":"18:00","lokasi":"GOR","materi":null,"status":"AKTIF"}"""

class DashboardTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val server = MockWebServer()
    private val hariIni = LocalDate.of(2026, 12, 29)
    private lateinit var notifikasi: NotificationRepository
    private lateinit var dashboard: DashboardRepository
    private lateinit var laporan: ReportRepository

    @Before
    fun setUp() {
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
        val auth = AuthRepository(
            api,
            TokenStore(
                PreferenceDataStoreFactory.create(scope = scope) {
                    tmp.root.resolve("auth.preferences_pb")
                }
            ),
        )
        notifikasi = NotificationRepository(api, auth)
        dashboard = DashboardRepository(api, auth, notifikasi)
        laporan = ReportRepository(api, auth)
    }

    @After
    fun tearDown() {
        server.close()
        scope.cancel()
    }

    private fun jawab(data: String) = server.enqueue(
        MockResponse(body = """{"success":true,"message":"OK","data":$data}""")
    )

    private fun pengurus(latihan: String, sesi: String, iuran: String = """{"total_tunggakan":150000,
        "jumlah_penunggak":3,"menunggu_verifikasi":2}""") = """{"anggota_aktif":18,
        "pendaftar_menunggu":2,"latihan_berikutnya":$latihan,"sesi_presensi_terbuka":$sesi,
        "rata_kehadiran_bulan_ini":82.5,"pertandingan_berikutnya":{"id":9,"lawan":"UGM",
        "tanggal":"2027-01-03","jam":"15:30","lokasi":"GOR","jenis":"LIGA","jumlah_roster":10},
        "rekor":{"menang":5,"kalah":2},"iuran":$iuran,"notifikasi_belum_dibaca":7}"""

    @Test
    fun `dashboard pengurus dan badge lonceng`() = runBlocking {
        jawab(pengurus(LATIHAN_5, "null"))
        val data = (dashboard.pengurus() as Resource.Success).data
        assertEquals("/api/dashboard/pengurus", server.takeRequest().url.encodedPath)
        assertEquals(18, data.anggotaAktif)
        assertEquals(150_000L, data.totalTunggakan)
        assertEquals(10, data.pertandingan?.jumlahRoster)
        assertEquals(7, notifikasi.belumDibaca.value)
        assertTrue(data.bisaBukaSesi(hariIni))
        assertFalse(data.bisaBukaSesi(hariIni.minusDays(1)))
    }

    @Test
    fun `sesi terbuka dibedakan antara latihan berikutnya dan yang sedang berjalan`() = runBlocking {
        jawab(pengurus(LATIHAN_5, """{"id":1,"jadwal":$LATIHAN_5}"""))
        val sama = (dashboard.pengurus() as Resource.Success).data
        assertFalse(sama.bisaBukaSesi(hariIni))
        assertNull(sama.sesiTerbuka.selain(sama.latihan))

        jawab(pengurus(LATIHAN_5, """{"id":1,"jadwal":$LATIHAN_4}"""))
        val berjalan = (dashboard.pengurus() as Resource.Success).data
        assertTrue(berjalan.bisaBukaSesi(hariIni))
        assertEquals(4, berjalan.sesiTerbuka.selain(berjalan.latihan)?.latihan?.id)

        jawab(pengurus("null", """{"id":1,"jadwal":$LATIHAN_4}"""))
        val terakhir = (dashboard.pengurus() as Resource.Success).data
        assertFalse(terakhir.bisaBukaSesi(hariIni))
        assertEquals(1, terakhir.sesiTerbuka.selain(terakhir.latihan)?.id)
    }

    @Test
    fun `respons yang tidak lengkap menjadi error, bukan angka nol`() = runBlocking {
        jawab(pengurus(LATIHAN_5, "null", iuran = "null"))
        assertTrue(dashboard.pengurus() is Resource.Error)
        assertEquals(0, notifikasi.belumDibaca.value)
    }

    @Test
    fun `dashboard anggota`() = runBlocking {
        jawab(
            """{"latihan_berikutnya":null,"sesi_presensi_terbuka":{"id":1,"jadwal":$LATIHAN_4,
            "status_presensi_saya":"IZIN"},"kehadiran_saya":{"persentase":80,"hadir":7,"terlambat":1,
            "total_sesi":10},"statistik_saya":{"games":3,"ppg":12.33,"rpg":4,"apg":2.5,"eff":-1.5},
            "pertandingan_berikutnya":{"id":9,"lawan":"UGM","tanggal":"2027-01-03","jam":"15:30",
            "lokasi":"GOR","jenis":"LIGA","jumlah_roster":10,"saya_di_roster":true},
            "iuran_saya":{"belum_lunas":2,"total_belum_lunas":100000,"menunggu_verifikasi":1,
            "tagihan_terdekat":{"periode":"Des 2026","nominal":50000,"jatuh_tempo":"2026-12-10",
            "status":"BELUM_BAYAR"}},"notifikasi_belum_dibaca":0}"""
        )
        val data = (dashboard.anggota() as Resource.Success).data
        assertEquals(StatusPresensi.IZIN, data.sesiTerbuka?.statusSaya)
        assertEquals(80.0, data.kehadiran.persentase)
        assertEquals(-1.5, data.statistik?.eff)
        assertTrue(data.pertandingan?.sayaDiRoster == true)
        assertEquals(StatusBayar.BELUM_BAYAR, data.iuran.terdekat?.status)

        jawab(
            """{"latihan_berikutnya":null,"sesi_presensi_terbuka":null,"kehadiran_saya":
            {"persentase":0,"hadir":0,"terlambat":0,"total_sesi":0},"statistik_saya":null,
            "pertandingan_berikutnya":null,"iuran_saya":{"belum_lunas":0,"total_belum_lunas":0,
            "menunggu_verifikasi":0,"tagihan_terdekat":null},"notifikasi_belum_dibaca":0}"""
        )
        val baru = (dashboard.anggota() as Resource.Success).data
        assertNull(baru.kehadiran.persentase) // belum ada sesi, bukan 0%
        assertNull(baru.statistik)
    }

    @Test
    fun `data lama tetap tampil saat pembaruan gagal`() = runBlocking {
        var jawaban: Resource<String> = Resource.Error("Putus")
        // Unconfined: hasilnya sudah ada begitu muat() kembali.
        val pemuat = PemuatDashboard(CoroutineScope(Dispatchers.Unconfined)) { jawaban }
        pemuat.muat(Pemuatan.DIAM)
        assertNull(pemuat.state.value.data)
        assertEquals("Putus", pemuat.state.value.error)

        jawaban = Resource.Success("isi", "")
        pemuat.muat(Pemuatan.DIAM)
        assertEquals("isi", pemuat.state.value.data)
        assertNull(pemuat.state.value.error)

        jawaban = Resource.Error("Putus lagi")
        pemuat.muat(Pemuatan.SEGARKAN)
        assertEquals("isi", pemuat.state.value.data)
        assertEquals("Putus lagi", pemuat.state.value.error)
        assertNull(pemuat.state.value.pemuatan)
    }

    @Test
    fun `parameter laporan dan catatan filter statistik`() = runBlocking {
        val isi = """{"jenis":"X","periode":{"dari":"2026-12-01","sampai":"2026-12-31"},
            "dibuat_pada":"2026-12-29T13:34:00.000Z","kolom":["No"],"baris":[],
            "ringkasan":{"menang":1}}"""
        suspend fun ambil(jenis: JenisLaporan, match: JenisMatch?) =
            laporan.ambil(jenis, hariIni.withDayOfMonth(1), hariIni.withDayOfMonth(31), match)

        jawab(isi)
        val stat = (ambil(JenisLaporan.STATISTIK, JenisMatch.LIGA) as Resource.Success).data
        assertEquals(
            "/api/reports/stats?dari=2026-12-01&sampai=2026-12-31&jenis=LIGA",
            server.takeRequest().target,
        )
        assertEquals(listOf("Liga", "1"), stat.tabel.ringkasan.map { it.nilai })

        jawab(isi)
        ambil(JenisLaporan.PRESENSI, JenisMatch.LIGA)
        assertEquals(
            "/api/reports/attendance?dari=2026-12-01&sampai=2026-12-31",
            server.takeRequest().target,
        )
        jawab(isi)
        ambil(JenisLaporan.IURAN, null)
        assertEquals("/api/reports/fees", server.takeRequest().url.encodedPath)
    }
}
