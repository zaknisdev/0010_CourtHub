package com.zaknis.courthub

import com.google.gson.Gson
import com.zaknis.courthub.data.model.KategoriStat
import com.zaknis.courthub.data.model.Pemain
import com.zaknis.courthub.data.model.StatField
import com.zaknis.courthub.data.model.StatRoster
import com.zaknis.courthub.data.model.assist
import com.zaknis.courthub.data.model.poin
import com.zaknis.courthub.data.model.rebound
import com.zaknis.courthub.data.model.toRequest
import com.zaknis.courthub.data.model.toStatPemain
import com.zaknis.courthub.data.remote.dto.PlayerStatsDto
import com.zaknis.courthub.ui.screen.stat.InputStat
import com.zaknis.courthub.ui.screen.stat.StatInputUiState
import com.zaknis.courthub.ui.screen.stat.garisBantu
import com.zaknis.courthub.ui.screen.stat.labelLawan
import com.zaknis.courthub.ui.screen.stat.susunIsian
import com.zaknis.courthub.util.formatAngka
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatTest {

    private fun input(vararg isi: Pair<StatField, Int>) =
        isi.fold(InputStat()) { input, (field, n) -> input.ubah(field, n.toString()) }

    private fun pemain(id: Int) = Pemain(id, "Pemain $id", null, null, null)

    @Test
    fun `poin dan rebound dihitung dari isian`() {
        val angka = input(
            StatField.FGM to 7, StatField.TPM to 2, StatField.FTM to 3,
            StatField.OREB to 2, StatField.DREB to 5, StatField.AST to 4,
        ).angka
        assertEquals(19, angka.poin) // 5 x 2 + 2 x 3 + 3
        assertEquals(7, angka.rebound)
        assertEquals(4, angka.assist)
    }

    @Test
    fun `isian yang tidak masuk akal ditolak`() {
        assertEquals(
            setOf(StatField.FGM),
            input(StatField.FGM to 3, StatField.FGA to 2).errors.keys,
        )
        assertEquals(setOf(StatField.FTM), input(StatField.FTM to 1).errors.keys)
        assertEquals("Maks. 5", input(StatField.PF to 6).errors[StatField.PF])
        assertEquals("Maks. 60", input(StatField.MENIT to 61).errors[StatField.MENIT])
        // 3PM ≤ 3PA, tetapi melebihi FGM dan FGA
        assertEquals(
            setOf(StatField.TPM, StatField.TPA),
            input(StatField.TPM to 2, StatField.TPA to 2).errors.keys,
        )
        assertTrue(input(StatField.FGM to 2, StatField.FGA to 2).errors.isEmpty())
    }

    @Test
    fun `tombol tambah kurang berhenti di batas`() {
        val nol = InputStat().tambah(StatField.PF, -1)
        assertEquals(0, nol.angka[StatField.PF])
        assertFalse(nol.bisaDikurangi(StatField.PF))
        assertFalse(input(StatField.PF to 5).bisaDitambah(StatField.PF))
        assertEquals("12", InputStat().ubah(StatField.AST, "-1a2").isi[StatField.AST])
        assertTrue(input(StatField.AST to 1).ubah(StatField.AST, "").isKosong)
    }

    @Test
    fun `hanya pemain terisi yang dikirim dan dijumlahkan`() {
        val tersimpan = input(StatField.FGM to 5, StatField.FGA to 9).angka
        val roster = listOf(StatRoster(pemain(1), 10, tersimpan), StatRoster(pemain(2), null, null))
        val state = StatInputUiState(isian = susunIsian(roster, emptyList()))
        assertEquals(setOf(1), state.untukDikirim().keys)
        assertEquals(10, state.totalPoin)
        assertTrue(state.bisaDisimpan)
        assertFalse(state.adaPerubahan)
    }

    @Test
    fun `isian yang belum disimpan bertahan saat dimuat ulang`() {
        val roster = listOf(
            StatRoster(pemain(1), null, null),
            StatRoster(pemain(2), 5, input().angka),
        )
        val lama = susunIsian(roster, emptyList())
            .map { if (it.pemain.id == 1) it.copy(input = input(StatField.AST to 3)) else it }
        // Statistik pemain 2 dihapus di server.
        val baru = susunIsian(roster.map { it.copy(statId = null, angka = null) }, lama)
        assertEquals(3, baru[0].input.angka[StatField.AST])
        assertTrue(baru[1].input.isKosong)
    }

    @Test
    fun `garis bantu bulat, tiga atau empat, dan mencakup semua nilai`() {
        assertEquals(listOf(0, 10, 20, 30), garisBantu(listOf(4, 22, 13)))
        assertEquals(listOf(0, 1, 2), garisBantu(listOf(0, 0)))
        listOf(listOf(-7, 12), listOf(-3, -1), listOf(47), listOf(0, 100), listOf(1)).forEach {
            val garis = garisBantu(it)
            assertTrue("$it $garis", garis.size in 3..4)
            assertTrue(0 in garis && garis.first() <= it.min() && garis.last() >= it.max())
        }
    }

    @Test
    fun `label lawan pendek`() {
        assertEquals("Elang UGM", labelLawan("Elang UGM", 9))
        assertEquals("UGM", labelLawan("Universitas Gadjah Mada", 9))
        assertEquals("L12", labelLawan("Lawan 12", 4))
        assertEquals("Gar…", labelLawan("Garuda", 4))
    }

    @Test
    fun `angka tampil dengan satu desimal`() {
        assertEquals("12,5", formatAngka(12.53))
        assertEquals("-3,0", formatAngka(-3.0))
    }

    @Test
    fun `user_id tidak dikirim saat mengubah satu statistik`() {
        val angka = input(StatField.AST to 2).angka
        assertFalse(Gson().toJson(angka.toRequest()).contains("user_id"))
        assertTrue(Gson().toJson(angka.toRequest(userId = 7)).contains("\"user_id\":7"))
        assertFalse(Gson().toJson(angka.toRequest()).contains("poin"))
    }

    @Test
    fun `profil statistik dibaca dari respons server`() {
        val stat = Gson().fromJson(
            """{"player":{"id":2,"nama":"Ani","nim":"1","posisi":"PG","nomor_punggung":7,
            "foto_url":null},"ringkasan":{"games":1,"ppg":7,"rpg":3,"apg":2,"spg":1,"bpg":0,
            "mpg":20,"tpg":1,"fg_pct":50,"tp_pct":null,"ft_pct":100,"eff":8.5,"totals":{}},
            "tren":[{"match_id":1,"tanggal":"2026-12-01","lawan":"UGM","poin":7,"reb":3,"ast":2,
            "stl":1,"blk":0,"eff":8}],"game_log":[{"stat_id":44,"match_id":1,
            "tanggal":"2026-12-01","lawan":"UGM","jenis":"LIGA","hasil":"MENANG","menit":20,
            "poin":7,"fgm":3,"fga":6,"tpm":0,"tpa":0,"ftm":1,"fta":1,"oreb":1,"dreb":2,"ast":2,
            "stl":1,"blk":0,"tov":1,"pf":2,"reb":3,"eff":8}]}""",
            PlayerStatsDto::class.java,
        ).toStatPemain()
        assertEquals(44, stat.gameLog.single().id)
        assertEquals(7, stat.gameLog.single().angka.poin)
        assertNull(stat.ringkasan.nilai[KategoriStat.TP])
        assertEquals(8.5, stat.ringkasan.nilai[KategoriStat.EFF]!!, 0.0)
    }

    @Test
    fun `rata-rata tanpa pertandingan dianggap belum ada`() {
        val stat = Gson().fromJson(
            """{"player":{"id":2,"nama":"Ani"},"ringkasan":{"games":0,"ppg":0,"rpg":0,"apg":0,
            "spg":0,"bpg":0,"fg_pct":null,"tp_pct":null,"ft_pct":null,"eff":0},
            "tren":[],"game_log":[]}""",
            PlayerStatsDto::class.java,
        ).toStatPemain()
        assertTrue(stat.ringkasan.nilai.values.all { it == null })
    }
}
