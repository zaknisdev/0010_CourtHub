package com.zaknis.courthub.util

import kotlin.math.absoluteValue

/** 50000 → "Rp50.000" */
fun formatRupiah(nilai: Long): String {
    val angka = "%,d".format(LOCALE_INDONESIA, nilai.absoluteValue)
    return if (nilai < 0) "-Rp$angka" else "Rp$angka"
}
