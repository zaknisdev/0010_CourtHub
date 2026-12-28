package com.zaknis.courthub

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.zaknis.courthub.data.local.NotificationSettingsStore
import com.zaknis.courthub.data.local.PengaturanNotifikasi
import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.local.UserSummary
import com.zaknis.courthub.data.model.Notifikasi
import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.data.model.TipeNotifikasi
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.NotificationRepository
import com.zaknis.courthub.data.repository.ScheduleRepository
import com.zaknis.courthub.notifikasi.NotificationSyncer
import com.zaknis.courthub.notifikasi.RencanaPengingat
import com.zaknis.courthub.notifikasi.judulPengingat
import com.zaknis.courthub.notifikasi.rencanaPengingat
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.waktuRelatif
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class NotifikasiTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val server = MockWebServer()
    private val user = MutableStateFlow<UserSummary?>(user(2))
    private val tampil = mutableListOf<Notifikasi>()
    private lateinit var api: ApiService
    private lateinit var authRepository: AuthRepository
    private lateinit var settings: NotificationSettingsStore
    private lateinit var repository: NotificationRepository
    private lateinit var syncer: NotificationSyncer

    @Before
    fun setUp() {
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/api/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
        fun dataStore(nama: String) = PreferenceDataStoreFactory.create(scope = scope) {
            tmp.root.resolve("$nama.preferences_pb")
        }
        authRepository = AuthRepository(api, TokenStore(dataStore("auth")))
        settings = NotificationSettingsStore(dataStore("notifikasi"))
        repository = NotificationRepository(api, authRepository)
        syncer = NotificationSyncer(repository, settings, user) { tampil += it }
    }

    @After
    fun tearDown() {
        server.close()
        scope.cancel()
    }

    private fun user(id: Int) = UserSummary(id, "Budi", "ANGGOTA", "AKTIF", false)

    private fun jawab(data: String) = server.enqueue(
        MockResponse(body = """{"success":true,"message":"OK","data":$data}""")
    )

    private fun item(id: Int, tipe: String = "JADWAL", dibaca: Boolean = false) =
        """{"id":$id,"judul":"J$id","isi":"I","tipe":"$tipe","dibaca":$dibaca,
            "created_at":"2026-12-28T05:00:00.000Z"}"""

    private fun baru(vararg items: String, latest: Int) =
        jawab("""{"items":[${items.joinToString()}],"latest_id":$latest}""")

    private fun permintaan() = server.takeRequest().target

    // --- Sinkronisasi ---

    @Test
    fun `sinkronisasi pertama hanya mencatat id terbaru`() = runBlocking {
        jawab("""{"latest_id":41}""")
        syncer.sinkron()

        assertEquals("/api/notifications/since?limit=100", permintaan())
        assertEquals(41, settings.lastNotificationId(2))
        assertTrue(tampil.isEmpty())
    }

    @Test
    fun `notifikasi baru ditampilkan lalu titiknya maju`() = runBlocking {
        settings.setLastNotificationId(2, 41)
        baru(item(42), item(43, "IURAN"), latest = 43)
        syncer.sinkron()

        assertEquals("/api/notifications/since?after_id=41&limit=100", permintaan())
        assertEquals(listOf(42, 43), tampil.map { it.id })
        assertEquals(43, settings.lastNotificationId(2))
    }

    @Test
    fun `tipe yang dimatikan dan yang sudah dibaca dilewati`() = runBlocking {
        settings.setLastNotificationId(2, 1)
        settings.setTipe(TipeNotifikasi.IURAN, false)
        baru(item(2, "IURAN"), item(3, dibaca = true), item(4, "TIPE_BARU"), latest = 4)
        syncer.sinkron()

        assertEquals(listOf(4), tampil.map { it.id })
        assertEquals(TipeNotifikasi.PENGINGAT, tampil.single().tipe)
        assertEquals(4, settings.lastNotificationId(2))
    }

    @Test
    fun `halaman penuh dilanjutkan ke halaman berikutnya`() = runBlocking {
        settings.setLastNotificationId(2, 0)
        baru(*Array(100) { item(it + 1) }, latest = 100)
        baru(item(101), latest = 101)
        syncer.sinkron()

        assertEquals(101, tampil.size)
        permintaan()
        assertEquals("/api/notifications/since?after_id=100&limit=100", permintaan())
        assertEquals(101, settings.lastNotificationId(2))
    }

    @Test
    fun `gagal tidak mengubah titik terakhir`() = runBlocking {
        settings.setLastNotificationId(2, 7)
        server.enqueue(MockResponse(500, body = "{}"))
        syncer.sinkron()

        assertEquals(7, settings.lastNotificationId(2))
        assertTrue(tampil.isEmpty())
    }

    @Test
    fun `akun lain mulai dari awal`() = runBlocking {
        settings.setLastNotificationId(2, 7)
        user.value = user(3)
        jawab("""{"latest_id":50}""")
        syncer.sinkron()

        assertEquals("/api/notifications/since?limit=100", permintaan())
        assertEquals(50, settings.lastNotificationId(3))
        assertNull(settings.lastNotificationId(2))
    }

    @Test
    fun `tanpa user tidak ada permintaan`() = runBlocking {
        user.value = null
        syncer.sinkron()
        assertEquals(0, server.requestCount)
    }

    // --- Repository dan pengaturan ---

    @Test
    fun `daftar dengan filter dan halaman`() = runBlocking {
        jawab(
            """{"items":[${item(5)}],
                "pagination":{"page":1,"limit":20,"total":21,"totalPages":2}}"""
        )
        val halaman = repository.daftar(1, TipeNotifikasi.JADWAL, true) as Resource.Success

        assertEquals(
            "/api/notifications?tipe=JADWAL&belum_dibaca=true&page=1&limit=20",
            permintaan(),
        )
        assertTrue(halaman.data.adaBerikutnya)
        assertEquals(Instant.parse("2026-12-28T05:00:00Z"), halaman.data.items.single().dibuatPada)
    }

    @Test
    fun `badge diperbarui setelah notifikasi dihapus`() = runBlocking {
        jawab("null")
        jawab("""{"total":3,"per_tipe":{"JADWAL":3}}""")
        assertTrue(repository.hapus(9) is Resource.Success)
        assertEquals(3, repository.belumDibaca.value)

        // Gagal menghitung ulang: angka lama tetap dipakai.
        server.enqueue(MockResponse(500, body = "{}"))
        repository.segarkanBelumDibaca()
        assertEquals(3, repository.belumDibaca.value)
    }

    @Test
    fun `semua pengaturan aktif secara default`() = runBlocking {
        assertEquals(PengaturanNotifikasi(), settings.pengaturan.first())
        settings.setPengingatLatihan(false)
        assertEquals(false, settings.pengaturan.first().pengingatLatihan)
    }

    // --- Pengingat latihan ---

    private val hari = LocalDate.of(2026, 12, 28)

    private fun jadwal(tanggal: LocalDate = hari, dibatalkan: Boolean = false) = Schedule(
        id = 1,
        tanggal = tanggal,
        jamMulai = LocalTime.of(16, 0),
        jamSelesai = LocalTime.of(18, 0),
        lokasi = "GOR",
        materi = null,
        catatan = null,
        berulang = false,
        isDibatalkan = dibatalkan,
        punyaSesiPresensi = false,
    )

    /** 16.00 WIB = 09.00 UTC, jadi pengingatnya 07.00 UTC. */
    private fun utc(jam: String) = Instant.parse("2026-12-28T${jam}Z")

    @Test
    fun `pengingat dipasang dua jam sebelum mulai`() {
        assertEquals(
            RencanaPengingat.Pasang(Duration.ofMinutes(5)),
            rencanaPengingat(jadwal(), utc("06:55:00")),
        )
        assertEquals(RencanaPengingat.Biarkan, rencanaPengingat(jadwal(), utc("07:00:00")))
        assertEquals(RencanaPengingat.Biarkan, rencanaPengingat(jadwal(), utc("08:59:59")))
        assertEquals(RencanaPengingat.Batalkan, rencanaPengingat(jadwal(), utc("09:00:00")))
    }

    @Test
    fun `jadwal dibatalkan atau lebih dari tujuh hari tidak diingatkan`() {
        val sekarang = utc("01:00:00")
        assertEquals(
            RencanaPengingat.Batalkan,
            rencanaPengingat(jadwal(dibatalkan = true), sekarang),
        )
        assertTrue(rencanaPengingat(jadwal(hari.plusDays(7)), sekarang) is RencanaPengingat.Pasang)
        assertEquals(
            RencanaPengingat.Batalkan,
            rencanaPengingat(jadwal(hari.plusDays(8)), sekarang),
        )
    }

    @Test
    fun `judul pengingat mengikuti sisa waktu`() {
        val mulai = utc("09:00:00")
        assertEquals("Latihan 2 jam lagi", judulPengingat(mulai, utc("07:00:20")))
        assertEquals("Latihan sebentar lagi", judulPengingat(mulai, utc("08:00:00")))
        assertNull(judulPengingat(mulai, mulai))
    }

    @Test
    fun `jadwal yang dimuat layar diteruskan ke pengingat`() = runBlocking {
        val dimuat = mutableListOf<Int>()
        val dihapus = mutableListOf<Int>()
        val schedules = ScheduleRepository(
            api, authRepository, { list -> dimuat += list.map { it.id } }, { dihapus += it },
        )
        fun halaman(id: Int, page: Int) = jawab(
            """{"items":[{"id":$id,"tanggal":"2026-12-28","jam_mulai":"16:00",
                "jam_selesai":"18:00","lokasi":"GOR","berulang":false,"status":"AKTIF"}],
                "pagination":{"page":$page,"limit":100,"total":2,"totalPages":2}}"""
        )
        halaman(1, 1)
        halaman(2, 2)
        val semua = schedules.semua(hari, hari.plusDays(7)) as Resource.Success
        assertEquals(listOf(1, 2), semua.data.map { it.id })
        assertTrue(dimuat.isEmpty())

        jawab("null")
        schedules.delete(1)
        assertEquals(listOf(1), dihapus)
    }

    // --- Waktu relatif ---

    @Test
    fun `waktu relatif`() {
        val sekarang = Instant.parse("2026-12-28T05:00:00Z")
        fun lalu(jarak: Duration) = waktuRelatif(sekarang - jarak, sekarang)

        assertEquals("Baru saja", lalu(Duration.ofSeconds(59)))
        // Jam perangkat bisa sedikit tertinggal dari server.
        assertEquals("Baru saja", lalu(Duration.ofSeconds(-30)))
        assertEquals("5 menit lalu", lalu(Duration.ofMinutes(5)))
        assertEquals("23 jam lalu", lalu(Duration.ofHours(23)))
        assertEquals("6 hari lalu", lalu(Duration.ofDays(6)))
        assertEquals("21 Des 2026", lalu(Duration.ofDays(7)))
    }
}
