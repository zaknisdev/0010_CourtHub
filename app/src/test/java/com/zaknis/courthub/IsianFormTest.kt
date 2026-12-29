package com.zaknis.courthub

import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.StatField
import com.zaknis.courthub.ui.screen.fee.FeeInput
import com.zaknis.courthub.ui.screen.match.MatchInput
import com.zaknis.courthub.ui.screen.match.SkorInput
import com.zaknis.courthub.ui.screen.member.MemberInput
import com.zaknis.courthub.ui.screen.schedule.ScheduleInput
import com.zaknis.courthub.ui.screen.stat.InputStat
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.io.Serializable
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

/** Isian form disimpan SavedStateHandle, jadi harus utuh setelah diserialisasi. */
class IsianFormTest {

    @Test
    fun `isian semua form utuh setelah disimpan dan dipulihkan`() {
        val tanggal = LocalDate.of(2027, 1, 5)
        val jam = LocalTime.of(16, 30)
        val skor = SkorInput().ubah(0, tim = "20", lawan = "18").tambahOt()
        val stat = InputStat().ubah(StatField.FGM, "3").ubah(StatField.FGA, "7")

        listOf<Serializable>(
            MemberInput(nama = "Budi", nim = "20210140001"),
            ScheduleInput(tanggal, jam, jam.plusHours(2), "GOR UMY", isBerulang = true),
            MatchInput("UGM", tanggal, jam, "GOR UMY", JenisMatch.LIGA),
            FeeInput("Januari 2027", "50000", tanggal),
            skor,
            skor.hapusOt(),
            HashMap(mapOf(1 to stat, 2 to stat.ubah(StatField.FGM, ""), 3 to InputStat())),
        ).forEach { assertEquals(it, simpanDanPulihkan(it)) }
    }

    private fun simpanDanPulihkan(isian: Serializable): Any {
        val hasil = ByteArrayOutputStream()
        ObjectOutputStream(hasil).use { it.writeObject(isian) }
        return ObjectInputStream(ByteArrayInputStream(hasil.toByteArray())).use { it.readObject() }
    }
}
