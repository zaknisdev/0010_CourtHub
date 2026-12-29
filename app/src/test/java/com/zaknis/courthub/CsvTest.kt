package com.zaknis.courthub

import com.zaknis.courthub.util.Csv
import com.zaknis.courthub.util.CsvRusakException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CsvTest {

    private fun bolakBalik(vararg records: List<String>) =
        assertEquals(records.toList(), Csv.baca(Csv.tulis(records.toList())))

    @Test
    fun `penulis mengikuti RFC 4180 dengan BOM`() {
        assertEquals(
            "\uFEFFNama,Catatan\r\n\"Budi, S.Kom\",\"bilang \"\"siap\"\"\"\r\n\r\nA,\"1\n2\"\r\n",
            Csv.tulis(
                listOf(
                    listOf("Nama", "Catatan"),
                    listOf("Budi, S.Kom", "bilang \"siap\""),
                    emptyList(),
                    listOf("A", "1\n2"),
                )
            ),
        )
    }

    @Test
    fun `hasil tulis lalu baca sama persis`() {
        bolakBalik(listOf("koma, di tengah", ",", ",,"))
        bolakBalik(listOf("\"", "\"\"", "a\"b", "\"dikutip\"", "\",\""))
        bolakBalik(listOf("baris\nbaru", "windows\r\nbaru", "\r", "\n", "akhir\n"))
        bolakBalik(listOf("Rp50.000 – é ñ “kutip” 🏀", "Jum'at", "  spasi  ", "\tTab"))
        bolakBalik(listOf("", "", ""), listOf("a", "", ""), listOf("", "b"))
        bolakBalik(listOf("a"), emptyList(), emptyList(), listOf(""), listOf("z"))
        bolakBalik()
    }

    @Test
    fun `pembaca menerima file dari program lain`() {
        val harapan = listOf(listOf("a", "b"), listOf("1", "2"))
        assertEquals(harapan, Csv.baca("a,b\n1,2")) // LF, tanpa BOM dan baris baru di akhir
        assertEquals(harapan, Csv.baca("a,b\r1,2\r"))
        assertEquals(harapan, Csv.baca("\uFEFF\"a\",\"b\"\r\n\"1\",\"2\"\r\n"))
        assertEquals(listOf(listOf("5\" bola", "")), Csv.baca("5\" bola,"))
        assertEquals(emptyList<List<String>>(), Csv.baca(""))
        assertEquals(emptyList<List<String>>(), Csv.baca("\uFEFF"))
    }

    @Test
    fun `file rusak ditolak`() {
        assertThrows(CsvRusakException::class.java) { Csv.baca("a,\"tidak ditutup\r\n1,2\r\n") }
        assertThrows(CsvRusakException::class.java) { Csv.baca("a\u0000b") }
    }
}
