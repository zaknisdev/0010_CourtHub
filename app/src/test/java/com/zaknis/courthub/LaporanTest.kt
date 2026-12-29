package com.zaknis.courthub

import com.google.gson.Gson
import com.zaknis.courthub.data.local.LocalReportStore
import com.zaknis.courthub.data.model.ItemRingkasan
import com.zaknis.courthub.data.model.JenisLaporan
import com.zaknis.courthub.data.model.Laporan
import com.zaknis.courthub.data.model.NamaLaporan
import com.zaknis.courthub.data.model.TabelLaporan
import com.zaknis.courthub.data.model.toLaporan
import com.zaknis.courthub.data.remote.dto.ReportDto
import com.zaknis.courthub.ui.screen.report.PeriodeCepat
import com.zaknis.courthub.ui.screen.report.Rentang
import com.zaknis.courthub.ui.screen.report.isKolomAngka
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.formatRentangRingkas
import com.zaknis.courthub.util.formatUkuran
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

class LaporanTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val folder by lazy { File(tmp.root, "laporan") }

    // 20.34.00 WIB
    private var sekarang = Instant.parse("2026-12-29T13:34:00Z")
    private val store by lazy { LocalReportStore(folder) { sekarang } }

    private val awal = LocalDate.of(2026, 12, 1)
    private val akhir = LocalDate.of(2026, 12, 31)

    private val tabel = TabelLaporan(
        kolom = listOf("No", "Nama", "Persentase Kehadiran (%)"),
        baris = listOf(
            listOf("1", "Budi, \"Si Jangkung\"", "85.7"),
            listOf("2", "Ñoño\nPutra", ""),
        ),
        ringkasan = listOf(
            ItemRingkasan("Jumlah Sesi", "7"),
            ItemRingkasan("Total Tagihan (Rp)", "1500000"),
        ),
    )

    private fun laporan(jenis: JenisLaporan = JenisLaporan.PRESENSI, isi: TabelLaporan = tabel) =
        Laporan(jenis, awal, akhir, LocalDateTime.of(2026, 12, 29, 20, 0), isi)

    private fun <T> Resource<T>.sukses(): T = (this as Resource.Success).data

    private fun assertGagal(pesan: String, result: Resource<*>) =
        assertEquals(pesan, (result as Resource.Error).message)

    @Test
    fun `nama file sesuai REQ-EXP-2 dan bisa dibaca lagi`() = runBlocking {
        val file = store.simpan(laporan()).sukses()
        assertEquals("rekap-presensi_2026-12-01_sd_2026-12-31_20261229-203400.csv", file.nama)
        assertEquals("Rekap Presensi • 1–31 Des 2026", file.judul)
        assertEquals(listOf(file.nama), folder.list()?.toList()) // tidak ada sisa file sementara

        assertNull(NamaLaporan.baca("catatan.csv"))
        assertNull(NamaLaporan.baca("rekap-lain_2026-12-01_sd_2026-12-31_20261229-203400.csv"))
        assertNull(NamaLaporan.baca("rekap-kas_2026-13-01_sd_2026-12-31_20261229-203400.csv"))
    }

    @Test
    fun `isi file sama persis setelah disimpan dan dibaca`() = runBlocking {
        val file = store.simpan(laporan()).sukses()
        val byte = file.file.readBytes()
        assertArrayEquals(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()), byte.copyOf(3))
        assertEquals(byte.size.toLong(), file.ukuran)
        assertTrue(byte.decodeToString().endsWith("\r\n\r\nRingkasan,Jumlah Sesi,7\r\nRingkasan,Total Tagihan (Rp),1500000\r\n"))
        assertEquals(tabel, store.baca(file.nama).sukses())

        val kosong = tabel.copy(baris = emptyList(), ringkasan = emptyList())
        sekarang = sekarang.plusSeconds(1)
        assertEquals(kosong, store.baca(store.simpan(laporan(isi = kosong)).sukses().nama).sukses())
    }

    @Test
    fun `daftar urut terbaru dan file bisa dihapus`() = runBlocking {
        assertEquals(emptyList<Any>(), store.daftar().sukses()) // folder belum ada
        val lama = store.simpan(laporan(JenisLaporan.IURAN)).sukses()
        val baru = store.simpan(laporan(JenisLaporan.STATISTIK)).sukses()
        lama.file.setLastModified(1_000_000)
        baru.file.setLastModified(2_000_000)
        File(folder, "sisa.csv.tmp").writeText("x")
        File(folder, "dari-luar.csv").apply { writeText("a,b") }.setLastModified(500_000)

        val daftar = store.daftar().sukses()
        assertEquals(listOf(baru.nama, lama.nama, "dari-luar.csv"), daftar.map { it.nama })
        assertEquals("dari-luar.csv", daftar.last().judul)

        store.hapus(baru.nama).sukses()
        store.hapus(baru.nama).sukses() // sudah tidak ada
        assertFalse(baru.file.exists())
        assertEquals(2, store.daftar().sukses().size)
    }

    @Test
    fun `kegagalan file menjadi pesan dan bukan crash`() = runBlocking {
        folder.mkdirs()
        fun tulis(nama: String, isi: ByteArray) = File(folder, nama).writeBytes(isi)
        tulis("kosong.csv", byteArrayOf())
        tulis("bukan-utf8.csv", byteArrayOf(0x50, 0x4B, 0xFF.toByte(), 0xFE.toByte()))
        tulis("terpotong.csv", "No,Nama\r\n1,\"Bud".toByteArray())
        File(folder, "folder.csv").mkdirs()
        val gagalBaca = "Gagal membaca file laporan"
        listOf("kosong.csv", "bukan-utf8.csv", "terpotong.csv", "folder.csv", "tidak-ada.csv", "../x.csv")
            .forEach { assertGagal(gagalBaca, store.baca(it)) }

        // Nama folder sudah dipakai file biasa, jadi folder tidak bisa dibuat.
        val terhalang = LocalReportStore(tmp.newFile("terhalang"))
        assertGagal("Gagal menyimpan file laporan", terhalang.simpan(laporan()))
        assertGagal(gagalBaca, terhalang.daftar())
    }

    @Test
    fun `file yang disimpan ulang dari Excel tetap terbaca`() = runBlocking {
        folder.mkdirs()
        File(folder, "excel.csv").writeText("No,Nama,Nilai\r\n1,Budi,5\r\n,,\r\nRingkasan,Total,5\r\n")
        val isi = store.baca("excel.csv").sukses()
        assertEquals(listOf(listOf("1", "Budi", "5")), isi.baris)
        assertEquals(listOf(ItemRingkasan("Total", "5")), isi.ringkasan)
    }

    @Test
    fun `respons server diubah tanpa mengubah angkanya`() {
        val json = """{"jenis":"IURAN","periode":{"dari":"2026-12-01","sampai":"2026-12-31"},
            "dibuat_pada":"2026-12-29T13:34:00.000Z","kolom":["No","Nama","Nominal (Rp)","Metode"],
            "baris":[[1,"Budi",50000,""],[2,"Ani",50000.5,null]],
            "ringkasan":{"total_tagihan":1500000,"persentase_terbayar":66.7,"hal_baru":3}}"""
        val hasil = Gson().fromJson(json, ReportDto::class.java).toLaporan(JenisLaporan.IURAN)
        assertEquals(LocalDateTime.of(2026, 12, 29, 20, 34), hasil.diambilPada)
        assertEquals(
            listOf(listOf("1", "Budi", "50000", ""), listOf("2", "Ani", "50000.5", "")),
            hasil.tabel.baris,
        )
        assertEquals(
            listOf("Total Tagihan" to "Rp1.500.000", "Persentase Terbayar" to "66,7%", "hal baru" to "3"),
            hasil.tabel.ringkasan.map { it.namaTampil to it.nilaiTampil },
        )
    }

    @Test
    fun `periode cepat berupa bulan penuh`() {
        val hariIni = LocalDate.of(2027, 1, 31)
        fun rentang(periode: PeriodeCepat) = periode.rentang(hariIni)
        assertEquals(Rentang(LocalDate.of(2027, 1, 1), hariIni), rentang(PeriodeCepat.BULAN_INI))
        assertEquals(Rentang(awal, akhir), rentang(PeriodeCepat.BULAN_LALU))
        assertEquals(Rentang(LocalDate.of(2026, 11, 1), hariIni), rentang(PeriodeCepat.TIGA_BULAN))
        assertEquals(31, Rentang(awal, akhir).jumlahHari)
    }

    @Test
    fun `format tampilan`() {
        assertEquals("1–31 Des 2026", formatRentangRingkas(awal, akhir))
        assertEquals("1 Okt–31 Des 2026", formatRentangRingkas(awal.withMonth(10), akhir))
        assertEquals("1 Des 2026–5 Jan 2027", formatRentangRingkas(awal, LocalDate.of(2027, 1, 5)))
        assertEquals("1 Des 2026", formatRentangRingkas(awal, awal))
        assertEquals("1,5 KB", formatUkuran(1536))
        assertTrue(isKolomAngka(listOf("1", "-2.5", "")))
        assertFalse(isKolomAngka(listOf("1", "Budi")))
        assertFalse(isKolomAngka(listOf("", "")))
        assertFalse(isKolomAngka(listOf("2026-12-01")))
    }
}
