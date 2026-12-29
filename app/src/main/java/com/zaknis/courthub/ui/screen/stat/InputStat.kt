package com.zaknis.courthub.ui.screen.stat

import com.zaknis.courthub.data.model.BoxScore
import com.zaknis.courthub.data.model.StatField
import com.zaknis.courthub.util.digitsOnly
import java.io.Serializable

private const val DIGIT_STAT = 3

/** Isian satu pemain. Field yang belum diisi tidak ada di [isi] dan dihitung 0. */
data class InputStat(val isi: Map<StatField, String> = emptyMap()) : Serializable {

    val isKosong: Boolean get() = isi.isEmpty()

    val angka: BoxScore get() = StatField.entries.associateWith(::nilai)

    /** Pesan error per field, langsung dihitung saat mengetik. */
    val errors: Map<StatField, String>
        get() = buildMap {
            StatField.entries.forEach {
                if (nilai(it) > it.maks) put(it, "Maks. ${it.maks}")
            }
            fun maksimal(field: StatField, batas: StatField) {
                if (field !in this && nilai(field) > nilai(batas)) {
                    put(field, "Maks. ${batas.label} (${nilai(batas)})")
                }
            }
            maksimal(StatField.FGM, StatField.FGA)
            maksimal(StatField.TPM, StatField.TPA)
            maksimal(StatField.TPM, StatField.FGM)
            maksimal(StatField.TPA, StatField.FGA)
            maksimal(StatField.FTM, StatField.FTA)
        }

    private fun nilai(field: StatField): Int = isi[field]?.toIntOrNull() ?: 0

    fun ubah(field: StatField, teks: String): InputStat {
        val angka = teks.digitsOnly(DIGIT_STAT)
        return InputStat(if (angka.isEmpty()) isi - field else isi + (field to angka))
    }

    fun tambah(field: StatField, selisih: Int): InputStat =
        ubah(field, (nilai(field) + selisih).coerceIn(0, field.maks).toString())

    fun bisaDitambah(field: StatField): Boolean = nilai(field) < field.maks

    fun bisaDikurangi(field: StatField): Boolean = nilai(field) > 0

    companion object {
        fun dari(angka: BoxScore) = InputStat(angka.mapValues { it.value.toString() })
    }
}
