package com.zaknis.courthub.data.local

import com.zaknis.courthub.data.model.FileLaporan
import com.zaknis.courthub.data.model.Laporan
import com.zaknis.courthub.data.model.NamaLaporan
import com.zaknis.courthub.data.model.TabelLaporan
import com.zaknis.courthub.data.model.toCsv
import com.zaknis.courthub.data.model.toTabelLaporan
import com.zaknis.courthub.util.Csv
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.ZONA_WIB
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Instant
import java.time.LocalDateTime

/** File laporan CSV di penyimpanan internal aplikasi, jadi tidak butuh permission. */
class LocalReportStore(
    private val folder: File,
    private val sekarang: () -> Instant = Instant::now,
) {
    suspend fun simpan(laporan: Laporan): Resource<FileLaporan> = operasi(MSG_GAGAL_SIMPAN) {
        if (!folder.isDirectory && !folder.mkdirs()) throw IOException("Folder gagal dibuat")
        // Sisa ekspor yang terputus, mis. aplikasi dimatikan saat menulis.
        folder.listFiles { file -> file.name.endsWith(AKHIRAN_SEMENTARA) }?.forEach { it.delete() }

        val tujuan = File(
            folder,
            NamaLaporan(laporan.jenis, laporan.dari, laporan.sampai).namaFile(sekarang().keWib()),
        )
        val sementara = File(folder, tujuan.name + AKHIRAN_SEMENTARA)
        try {
            FileOutputStream(sementara).use {
                it.write(Csv.tulis(laporan.tabel.toCsv()).toByteArray())
                it.fd.sync() // isinya harus sudah di disk sebelum namanya diganti
            }
            Files.move(sementara.toPath(), tujuan.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } finally {
            sementara.delete() // sudah tidak ada kalau rename berhasil
        }
        tujuan.toLaporan()
    }

    /** Terbaru dulu. */
    suspend fun daftar(): Resource<List<FileLaporan>> = operasi(MSG_GAGAL_BACA) {
        if (!folder.exists()) return@operasi emptyList()
        val files = folder.listFiles { file -> file.isFile && file.extension == "csv" }
            ?: throw IOException("Folder gagal dibaca")
        files.map { it.toLaporan() }
            .sortedWith(compareByDescending<FileLaporan> { it.dibuat }.thenByDescending { it.nama })
    }

    suspend fun baca(nama: String): Resource<TabelLaporan> = operasi(MSG_GAGAL_BACA) {
        val teks = file(nama).readBytes().decodeToString(throwOnInvalidSequence = true)
        Csv.baca(teks).toTabelLaporan()
    }

    /** File yang ternyata sudah tidak ada dianggap berhasil dihapus. */
    suspend fun hapus(nama: String): Resource<Unit> = operasi(MSG_GAGAL_HAPUS) {
        Files.deleteIfExists(file(nama).toPath())
        Unit
    }

    private fun file(nama: String): File {
        if (nama != File(nama).name) throw IOException("Nama file tidak valid")
        return File(folder, nama)
    }

    private fun File.toLaporan() = FileLaporan(
        file = this,
        keterangan = NamaLaporan.baca(name),
        dibuat = Instant.ofEpochMilli(lastModified()).keWib(),
        ukuran = length(),
    )

    private fun Instant.keWib(): LocalDateTime = atZone(ZONA_WIB).toLocalDateTime()

    private suspend fun <T> operasi(pesanGagal: String, aksi: () -> T): Resource<T> =
        withContext(Dispatchers.IO) {
            try {
                Resource.Success(aksi(), "")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Resource.Error(pesanGagal)
            }
        }

    companion object {
        const val NAMA_FOLDER = "laporan"
        const val MSG_GAGAL_SIMPAN = "Gagal menyimpan file laporan"
        const val MSG_GAGAL_BACA = "Gagal membaca file laporan"
        const val MSG_GAGAL_HAPUS = "Gagal menghapus file laporan"
        private const val AKHIRAN_SEMENTARA = ".tmp"
    }
}
