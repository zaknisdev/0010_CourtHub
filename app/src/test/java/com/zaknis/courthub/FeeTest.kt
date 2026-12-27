package com.zaknis.courthub

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.AnnotatedString
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.gson.JsonParser
import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.model.AksiBayar
import com.zaknis.courthub.data.model.MetodeBayar
import com.zaknis.courthub.data.model.StatusBayar
import com.zaknis.courthub.data.model.aksiTersedia
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.dto.FeeRequest
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.FeeRepository
import com.zaknis.courthub.ui.component.Zoom
import com.zaknis.courthub.ui.screen.fee.FeeField
import com.zaknis.courthub.ui.screen.fee.FeeFormUiState
import com.zaknis.courthub.ui.screen.fee.FeeInput
import com.zaknis.courthub.ui.screen.fee.RibuanTransformation
import com.zaknis.courthub.ui.screen.fee.periodeBulanDepan
import com.zaknis.courthub.util.ErrorParser
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.formatRupiah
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDate
import java.util.concurrent.CopyOnWriteArrayList

class FeeTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val server = MockWebServer()
    private lateinit var repository: FeeRepository

    @Before
    fun setUp() {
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
        repository = FeeRepository(api, AuthRepository(api, tokenStore))
    }

    @After
    fun tearDown() {
        server.close()
        scope.cancel()
    }

    private fun jawab(data: String) = server.enqueue(
        MockResponse(body = """{"success":true,"message":"OK","data":$data}""")
    )

    // --- Format dan isian ---

    @Test
    fun `rupiah memakai titik ribuan`() {
        assertEquals("Rp0", formatRupiah(0))
        assertEquals("Rp50.000", formatRupiah(50_000))
        assertEquals("Rp4.000.000.000", formatRupiah(4_000_000_000))
        assertEquals("-Rp1.500", formatRupiah(-1_500))
    }

    @Test
    fun `posisi kursor nominal konsisten dengan titik ribuan`() {
        listOf("" to "", "500" to "500", "50000" to "50.000", "1500000" to "1.500.000")
            .forEach { (angka, tampil) ->
                val hasil = RibuanTransformation.filter(AnnotatedString(angka))
                assertEquals(tampil, hasil.text.text)
                val posisi = (0..angka.length).map(hasil.offsetMapping::originalToTransformed)
                assertEquals(posisi.sorted(), posisi)
                assertEquals(0, posisi.first())
                assertEquals(tampil.length, posisi.last())
                posisi.forEachIndexed { asli, baru ->
                    assertEquals(asli, hasil.offsetMapping.transformedToOriginal(baru))
                }
                (0..tampil.length).forEach {
                    assertTrue(hasil.offsetMapping.transformedToOriginal(it) in 0..angka.length)
                }
            }
    }

    @Test
    fun `periode bulan depan melewati pergantian tahun`() {
        assertEquals("Januari 2027", periodeBulanDepan(LocalDate.of(2026, 12, 31)))
        assertEquals("Februari 2027", periodeBulanDepan(LocalDate.of(2027, 1, 31)))
    }

    @Test
    fun `isian tagihan wajib lengkap`() {
        assertEquals(FeeField.ALL, FeeInput().validate().keys)
        assertEquals(
            setOf(FeeField.NOMINAL),
            FeeInput("Januari 2027", "0", LocalDate.of(2027, 1, 10)).validate().keys,
        )
        val penuh = FeeInput("Januari 2027", "10000000", LocalDate.of(2027, 1, 10))
        assertTrue(penuh.validate().isEmpty())
        assertEquals(
            "Nominal maksimal Rp10.000.000",
            penuh.copy(nominal = "10000001").validate()[FeeField.NOMINAL],
        )
    }

    @Test
    fun `ubah tagihan hanya mengirim yang berubah`() {
        val awal = FeeInput("Januari 2027", "50000", LocalDate.of(2027, 1, 10))
        assertEquals(FeeRequest("Januari 2027", 50_000, "2027-01-10"), awal.toRequest())
        val baru = awal.copy(jatuhTempo = LocalDate.of(2027, 1, 20))
        assertEquals(FeeRequest(null, null, "2027-01-20"), baru.toRequest(awal))

        val state = FeeFormUiState(isUbah = true, input = awal, awal = awal)
        assertFalse(state.bisaSimpan)
        assertFalse(state.copy(input = awal.copy(periode = "Januari 2027 ")).bisaSimpan)
        assertTrue(state.copy(input = baru).bisaSimpan)
    }

    @Test
    fun `aksi mengikuti status pembayaran`() {
        assertEquals(listOf(AksiBayar.CATAT_TUNAI), StatusBayar.BELUM_BAYAR.aksiTersedia)
        assertEquals(
            listOf(AksiBayar.VERIFIKASI, AksiBayar.TOLAK, AksiBayar.CATAT_TUNAI),
            StatusBayar.MENUNGGU_VERIFIKASI.aksiTersedia,
        )
        assertEquals(listOf(AksiBayar.BATALKAN_PELUNASAN), StatusBayar.LUNAS.aksiTersedia)
    }

    @Test
    fun `zoom dibatasi dan tidak melewati tepi`() {
        val layar = Size(1000f, 2000f)
        val tengah = Offset(500f, 1000f)
        assertEquals(Zoom(), Zoom().ubah(tengah, Offset(300f, 300f), 0.5f, layar))
        assertEquals(5f, Zoom().ubah(tengah, Offset.Zero, 100f, layar).skala)
        // Diperbesar 2x di pojok kiri atas: pojok itu tetap di tempatnya.
        assertEquals(
            Zoom(2f, Offset(500f, 1000f)),
            Zoom().ubah(Offset.Zero, Offset.Zero, 2f, layar),
        )
        assertEquals(500f, Zoom(2f).ubah(tengah, Offset(9000f, 0f), 1f, layar).geser.x)
        assertEquals(Zoom(), Zoom(3f, Offset(10f, 10f)).ketukDuaKali(tengah, layar))
    }

    // --- Request dan respons ---

    @Test
    fun `daftar tagihan`() = runBlocking {
        jawab(
            """{"items":[{"id":1,"periode":"Januari 2027","nominal":50000,
            "jatuh_tempo":"2027-01-10","ringkasan":$RINGKASAN}],
            "pagination":{"page":1,"limit":20,"total":21,"totalPages":2}}"""
        )
        val data = (repository.daftar(1, " jan ") as Resource.Success).data

        assertEquals("/api/fees?q=jan&page=1&limit=20", server.takeRequest().target)
        assertTrue(data.adaBerikutnya)
        assertTrue(data.items.single().adaLunas)
        assertEquals(3, data.items.single().ringkasan.jumlahTagihan)
    }

    @Test
    fun `detail tagihan`() = runBlocking {
        jawab(
            """{"id":1,"periode":"Januari 2027","nominal":50000,"jatuh_tempo":"2027-01-10",
            "ringkasan":$RINGKASAN,"pembayaran":[{"id":9,"status":"LUNAS","metode":"TUNAI",
            "tanggal":"2026-12-28","alasan_tolak":null,"adaBukti":false,
            "verifier":{"id":2,"nama":"Sari"},
            "anggota":{"id":4,"nama":"Budi","nim":"1","foto_url":null}},
            {"id":10,"status":"BELUM_BAYAR","metode":null,"tanggal":null,"alasan_tolak":null,
            "adaBukti":false,"verifier":null,
            "anggota":{"id":5,"nama":"Ani","nim":"2","foto_url":null}}]}"""
        )
        val detail = (repository.detail(1, "bud", StatusBayar.MENUNGGU_VERIFIKASI)
            as Resource.Success).data

        assertEquals("/api/fees/1?q=bud&status=MENUNGGU_VERIFIKASI", server.takeRequest().target)
        assertEquals(50_000L, detail.tagihan.nominal)
        val bayar = detail.pembayaran.first()
        assertEquals(MetodeBayar.TUNAI, bayar.metode)
        assertEquals("Sari", bayar.verifier)
        assertEquals(LocalDate.of(2026, 12, 28), bayar.tanggal)
    }

    @Test
    fun `iuran saya dan sisa yang belum lunas`() = runBlocking {
        jawab(
            """{"items":[{"id":7,"fee_id":3,"periode":"Januari 2027","nominal":50000,
            "jatuh_tempo":"2027-01-10","status":"BELUM_BAYAR","metode":null,"tanggal":null,
            "alasan_tolak":"Buram","adaBukti":false,"terlambat":true}],
            "ringkasan":{"total_tagihan":150000,"total_terbayar":50000,"belum_lunas":2}}"""
        )
        val data = (repository.iuranSaya("", null) as Resource.Success).data

        assertEquals("/api/fees/me", server.takeRequest().target)
        assertEquals(7, data.tagihan.single().paymentId)
        assertEquals(100_000L, data.ringkasan.belumLunas)
        assertEquals("Buram", data.tagihan.single().alasanTolak)
        assertTrue(data.tagihan.single().terlambat)
    }

    @Test
    fun `rekap kas`() = runBlocking {
        jawab(
            """{"total_tagihan":150000,"total_terbayar":50000,"total_tunggakan":100000,
            "persentase_terbayar":33.3,"menunggu_verifikasi":1,
            "per_periode":[{"id":1,"periode":"November 2026","nominal":50000,
            "jatuh_tempo":"2026-11-10","ringkasan":$RINGKASAN}],
            "penunggak":[{"anggota":{"id":4,"nama":"Budi","nim":"1","foto_url":null},
            "jumlah_tagihan_tertunggak":2,"total_rupiah":100000,
            "periode":["Oktober 2026","November 2026"]}]}"""
        )
        val rekap = (repository.rekap(null, null) as Resource.Success).data

        assertEquals("/api/fees/recap", server.takeRequest().target)
        assertEquals(50_000L, rekap.perPeriode.single().ringkasan.totalTerbayar)
        val penunggak = rekap.penunggak.single()
        assertEquals(2, penunggak.jumlah)
        assertEquals(100_000L, penunggak.total)
        assertEquals(listOf("Oktober 2026", "November 2026"), penunggak.periode)
    }

    @Test
    fun `total yang hilang menjadi error, bukan Rp0`() = runBlocking {
        jawab("""{"items":[],"ringkasan":{}}""")
        val result = repository.iuranSaya("", null) as Resource.Error
        assertEquals(ErrorParser.MSG_INVALID_RESPONSE, result.message)
    }

    @Test
    fun `bukti dikirim sebagai multipart dengan progres sampai selesai`() = runBlocking {
        jawab("null")
        val progres = CopyOnWriteArrayList<Float>()
        val jpeg = ByteArray(40_000) { it.toByte() }
        assertTrue(repository.unggahBukti(7, jpeg, progres::add) is Resource.Success)

        val request = server.takeRequest()
        assertEquals("POST /api/fees/payments/7/proof", "${request.method} ${request.target}")
        val body = request.body!!.string(Charsets.ISO_8859_1)
        assertTrue("name=\"bukti\"; filename=\"bukti.jpg\"" in body)
        assertTrue("Content-Type: image/jpeg" in body)
        assertTrue(String(jpeg, Charsets.ISO_8859_1) in body)
        assertEquals(3, progres.size)
        assertEquals(1f, progres.last())
        assertEquals(progres.sorted(), progres.toList())
    }

    @Test
    fun `aksi pengurus memakai endpoint yang benar`() = runBlocking {
        repeat(8) { jawab("null") }
        repository.verifikasi(1)
        repository.catatTunai(2)
        repository.tolak(3, " Buram ")
        repository.batalkanPelunasan(4, "Salah catat")
        repository.sinkronkan(5)
        repository.hapus(6)
        repository.kirimPengingat()
        repository.ubah(8, FeeRequest(null, null, "2027-01-20"))

        val requests = List(8) { server.takeRequest() }
        assertEquals(
            listOf(
                "PATCH /api/fees/payments/1/verify",
                "PATCH /api/fees/payments/2/cash",
                "PATCH /api/fees/payments/3/reject",
                "PATCH /api/fees/payments/4/revert",
                "POST /api/fees/5/sync",
                "DELETE /api/fees/6",
                "POST /api/fees/reminders/run",
                "PUT /api/fees/8",
            ),
            requests.map { "${it.method} ${it.target}" },
        )
        val tolak = JsonParser.parseString(requests[2].body!!.utf8()).asJsonObject
        assertEquals("Buram", tolak["alasan"].asString)
        assertEquals("""{"jatuh_tempo":"2027-01-20"}""", requests[7].body!!.utf8())
    }

    private companion object {
        const val RINGKASAN = """{"jumlah_tagihan":3,"lunas":1,"menunggu":1,"belum_bayar":1,
            "total_tagihan":150000,"total_terbayar":50000}"""
    }
}
