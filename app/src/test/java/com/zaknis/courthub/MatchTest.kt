package com.zaknis.courthub

import com.google.gson.Gson
import com.zaknis.courthub.data.model.HasilMatch
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.Rekor
import com.zaknis.courthub.data.model.RosterPlayer
import com.zaknis.courthub.data.model.Skor
import com.zaknis.courthub.data.model.SkorBabak
import com.zaknis.courthub.data.model.StatusMatch
import com.zaknis.courthub.data.model.toDetail
import com.zaknis.courthub.data.model.toMatch
import com.zaknis.courthub.data.remote.dto.MatchDto
import com.zaknis.courthub.data.remote.dto.MemberDto
import com.zaknis.courthub.ui.screen.match.CalonPemain
import com.zaknis.courthub.ui.screen.match.MatchDetailUiState
import com.zaknis.courthub.ui.screen.match.MatchField
import com.zaknis.courthub.ui.screen.match.MatchInput
import com.zaknis.courthub.ui.screen.match.RosterPickerUiState
import com.zaknis.courthub.ui.screen.match.SkorInput
import com.zaknis.courthub.ui.screen.match.gabungCalon
import com.zaknis.courthub.ui.screen.match.pilihanAwal
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchTest {

    private fun isi(vararg skor: Pair<Int, Int>): SkorInput {
        var input = SkorInput()
        skor.forEachIndexed { index, (tim, lawan) ->
            if (index >= input.babak.size) input = input.tambahOt()
            input = input.ubah(index, tim = "$tim").ubah(index, lawan = "$lawan")
        }
        return input
    }

    private fun json(status: String, statistik: Boolean = false, tambahan: String = "") =
        Gson().fromJson(
            """{"id":1,"lawan":"UGM","tanggal":"2026-12-27","jam":"19:00","lokasi":"GOR",
            "jenis":"LIGA","status":"$status","punyaStatistik":$statistik$tambahan}""",
            MatchDto::class.java,
        )

    private fun pemain(id: Int, statistik: Boolean = false) =
        RosterPlayer(id, "P$id", "$id", null, null, null, statistik)

    private fun anggota(id: Int) = MemberDto(
        id, "A$id", "$id", "", "", "ANGGOTA", "AKTIF", 2023, "PG", id, null, null, false, null,
    )

    private fun calon(id: Int, aktif: Boolean = true, terkunci: Boolean = false) =
        CalonPemain(id, "P$id", "PG", id, null, aktif, terkunci)

    // --- Skor ---

    @Test
    fun `skor baru bisa disimpan kalau semua babak terisi dan tidak seri`() {
        assertNull(isi(20 to 10).hasil)
        assertEquals(HasilMatch.MENANG, isi(20 to 10, 10 to 10, 5 to 9, 0 to 0).hasil)
        assertEquals(HasilMatch.KALAH, isi(1 to 2, 1 to 1, 1 to 1, 1 to 1).hasil)
        assertEquals(Skor(20, 10), isi(20 to 10).total)
    }

    @Test
    fun `skor seri membuka OT dan bisa lebih dari satu`() {
        val seri = isi(10 to 10, 10 to 10, 10 to 10, 10 to 10)
        assertTrue(seri.bisaTambahOt)
        assertNull(seri.hasil)
        assertFalse("OT1 belum diisi", seri.tambahOt().bisaTambahOt)

        val ot2 = isi(10 to 10, 10 to 10, 10 to 10, 10 to 10, 5 to 5, 7 to 4)
        assertEquals(listOf("OT1", "OT2"), ot2.babak.drop(4).map { it.babak })
        assertEquals(HasilMatch.MENANG, ot2.hasil)
        assertFalse(ot2.bisaTambahOt)
    }

    @Test
    fun `OT tidak sah kalau skor sebelumnya tidak lagi seri`() {
        val input = isi(10 to 10, 10 to 10, 10 to 10, 10 to 10, 5 to 3).ubah(0, tim = "12")
        assertFalse(input.isOtSah)
        assertNull(input.hasil)
        assertEquals(HasilMatch.MENANG, input.hapusOt().hasil)
    }

    @Test
    fun `Q1 sampai Q4 tidak bisa dihapus dan isian hanya angka`() {
        assertEquals(4, SkorInput().hapusOt().babak.size)
        assertEquals("123", SkorInput().ubah(0, tim = "1a2-345").babak[0].tim)
    }

    @Test
    fun `skor per babak dan jumlah OT mengikuti batas backend`() {
        assertEquals(HasilMatch.MENANG, isi(200 to 0, 0 to 0, 0 to 0, 0 to 0).hasil)
        assertNull(isi(201 to 0, 0 to 0, 0 to 0, 0 to 0).hasil)
        assertTrue(isi(*Array(13) { 1 to 1 }).bisaTambahOt)
        assertFalse(isi(*Array(14) { 1 to 1 }).bisaTambahOt)
    }

    @Test
    fun `mode koreksi mengisi ulang semua babak yang tersimpan`() {
        val tersimpan = isi(10 to 10, 10 to 10, 10 to 10, 10 to 10, 5 to 3).toSkor()
        assertEquals(SkorBabak("OT1", 5, 3), tersimpan.last())
        assertEquals(tersimpan, SkorInput.dari(tersimpan.shuffled()).toSkor())
        assertEquals(SkorInput(), SkorInput.dari(emptyList()))
    }

    // --- Roster ---

    @Test
    fun `pemain ke-13 dan pemain terkunci tidak bisa diubah`() {
        val penuh = RosterPickerUiState(terpilih = (1..12).toSet())
        assertFalse(penuh.bisaDiubah(calon(13)))
        assertTrue(penuh.bisaDiubah(calon(12)))
        assertFalse(penuh.bisaDiubah(calon(12, terkunci = true)))
        assertFalse(RosterPickerUiState().bisaDiubah(calon(1, aktif = false)))
    }

    @Test
    fun `pemain roster yang sudah nonaktif tetap ada di daftar`() {
        val roster = listOf(pemain(2, statistik = true), pemain(9), pemain(8, statistik = true))
        val calon = gabungCalon(listOf(anggota(1), anggota(2)), roster)
        // 9 nonaktif tanpa statistik akan ditolak backend, jadi tidak ikut terpilih.
        assertEquals(setOf(2, 8), pilihanAwal(calon, roster))
        val hasil = calon.associateBy { it.id }
        assertEquals(setOf(1, 2, 8, 9), hasil.keys)
        assertTrue(hasil.getValue(2).isTerkunci)
        assertFalse(hasil.getValue(1).isTerkunci)
        assertFalse(hasil.getValue(9).isAktif)
    }

    // --- Data dan aksi ---

    @Test
    fun `respons backend diubah ke model`() {
        val selesai = json(
            "SELESAI",
            tambahan = ""","skor_tim":70,"skor_lawan":60,"hasil":"MENANG",
                "skor_kuarter":[{"babak":"Q1","tim":70,"lawan":60}],
                "roster":[{"id":4,"nama":"D","nim":"1","posisi":"C","nomor_punggung":7,
                "foto_url":null,"punyaStatistik":true}]""",
        ).toDetail()
        assertEquals(Skor(70, 60), selesai.match.skor)
        assertEquals(HasilMatch.MENANG, selesai.match.hasil)
        assertEquals(7, selesai.roster.single().nomorPunggung)

        val terjadwal = json("TERJADWAL", tambahan = ""","skor_kuarter":null""").toMatch()
        assertNull(terjadwal.skor)
        assertTrue(terjadwal.skorBabak.isEmpty())
        assertEquals(StatusMatch.TERJADWAL, terjadwal.status)
    }

    @Test
    fun `aksi mengikuti peran, status, dan statistik`() {
        fun state(status: String, statistik: Boolean = false, pengurus: Boolean = true) =
            MatchDetailUiState(json(status, statistik).toDetail(), isPengurus = pengurus)

        with(state("TERJADWAL")) {
            assertTrue(bisaDiubah && bisaDibatalkan && bisaDihapus)
            assertFalse(bisaInputStatistik)
        }
        with(state("SELESAI", statistik = true)) {
            assertTrue(bisaDiubah && bisaInputStatistik)
            assertFalse(bisaDibatalkan || bisaDihapus)
        }
        with(state("DIBATALKAN")) {
            assertFalse(bisaDiubah || bisaDibatalkan || bisaInputStatistik)
            assertTrue(bisaDihapus)
        }
        with(state("SELESAI", pengurus = false)) {
            assertFalse(bisaDiubah || bisaDibatalkan || bisaInputStatistik || bisaDihapus)
        }
    }

    @Test
    fun `persentase menang kosong kalau belum ada pertandingan selesai`() {
        assertNull(Rekor(0, 0, 0).persentaseMenang)
        assertEquals(75.0, Rekor(3, 1, 4).persentaseMenang!!, 0.0)
    }

    @Test
    fun `form divalidasi dan dirapikan sebelum dikirim`() {
        assertEquals(
            setOf(MatchField.LAWAN, MatchField.TANGGAL, MatchField.JAM, MatchField.LOKASI),
            MatchInput().validate().keys,
        )
        assertNull(MatchInput().toRequest())
        val request = MatchInput(
            " UGM ", LocalDate.of(2026, 12, 27), LocalTime.of(9, 5), " GOR ", JenisMatch.TURNAMEN,
        ).toRequest()!!
        assertEquals("UGM", request.lawan)
        assertEquals("2026-12-27", request.tanggal)
        assertEquals("09:05", request.jam)
        assertEquals("TURNAMEN", request.jenis)
    }
}
