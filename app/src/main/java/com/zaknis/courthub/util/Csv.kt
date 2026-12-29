package com.zaknis.courthub.util

import java.io.IOException

class CsvRusakException(message: String) : IOException(message)

/**
 * Penulis dan pembaca CSV sesuai RFC 4180: pemisah koma, baris diakhiri CRLF, dan nilai yang
 * mengandung koma, kutip, atau baris baru dibungkus kutip ganda.
 *
 * Record kosong (`emptyList()`) ditulis sebagai baris kosong. Hasil [tulis] yang dibaca lagi dengan
 * [baca] selalu sama persis dengan aslinya.
 */
object Csv {
    /** Tanpa BOM, Excel tidak membaca filenya sebagai UTF-8. */
    private const val BOM = "\uFEFF"
    private const val AKHIR_BARIS = "\r\n"
    private val PERLU_KUTIP = charArrayOf(',', '"', '\r', '\n')

    fun tulis(records: List<List<String>>): String = buildString {
        append(BOM)
        records.forEach { record ->
            // Satu sel kosong harus dikutip supaya tidak tertukar dengan baris kosong.
            if (record == listOf("")) append("\"\"") else record.joinTo(this, ",") { kutip(it) }
            append(AKHIR_BARIS)
        }
    }

    private fun kutip(nilai: String): String =
        if (nilai.indexOfAny(PERLU_KUTIP) < 0) nilai else "\"${nilai.replace("\"", "\"\"")}\""

    /**
     * Juga menerima akhir baris LF atau CR saja, dan file tanpa BOM.
     *
     * @throws CsvRusakException kalau ada kutip yang tidak ditutup atau isinya bukan teks.
     */
    fun baca(teks: String): List<List<String>> {
        if ('\u0000' in teks) throw CsvRusakException("Bukan file teks")
        val isi = teks.removePrefix(BOM)
        val records = mutableListOf<List<String>>()
        var record = mutableListOf<String>()
        val sel = StringBuilder()
        var dalamKutip = false
        var adaIsi = false // false = baris yang sedang dibaca masih kosong sama sekali

        fun tutupSel() {
            record += sel.toString()
            sel.clear()
        }

        fun tutupRecord() {
            if (adaIsi) tutupSel()
            records += record
            record = mutableListOf()
            adaIsi = false
        }

        var i = 0
        while (i < isi.length) {
            val c = isi[i]
            val berikutnya = isi.getOrNull(i + 1)
            when {
                dalamKutip && c == '"' && berikutnya == '"' -> {
                    sel.append('"')
                    i++
                }
                dalamKutip && c == '"' -> dalamKutip = false
                dalamKutip -> sel.append(c)
                c == '"' && sel.isEmpty() -> {
                    dalamKutip = true
                    adaIsi = true
                }
                c == ',' -> {
                    adaIsi = true
                    tutupSel()
                }
                c == '\r' || c == '\n' -> {
                    if (c == '\r' && berikutnya == '\n') i++
                    tutupRecord()
                }
                else -> {
                    sel.append(c)
                    adaIsi = true
                }
            }
            i++
        }
        if (dalamKutip) throw CsvRusakException("Kutip tidak ditutup")
        if (adaIsi) tutupRecord()
        return records
    }
}
