package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.model.BoxScore
import com.zaknis.courthub.data.model.HasilCari
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.KategoriStat
import com.zaknis.courthub.data.model.PemainRingkas
import com.zaknis.courthub.data.model.PeringkatPemain
import com.zaknis.courthub.data.model.StatMatch
import com.zaknis.courthub.data.model.StatPemain
import com.zaknis.courthub.data.model.toHasilCari
import com.zaknis.courthub.data.model.toPemainRingkas
import com.zaknis.courthub.data.model.toPeringkat
import com.zaknis.courthub.data.model.toRequest
import com.zaknis.courthub.data.model.toStatMatch
import com.zaknis.courthub.data.model.toStatPemain
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.dto.MatchStatsRequest
import com.zaknis.courthub.data.remote.dto.PaginationDto
import com.zaknis.courthub.util.Halaman
import com.zaknis.courthub.util.Resource

/** @property peringatan terisi kalau total poin pemain berbeda dengan skor tim. */
data class HasilSimpanStat(val peringatan: String?)

/** Statistik pemain. Anggota hanya boleh membaca miliknya sendiri dan leaderboard. */
class StatRepository(
    private val api: ApiService,
    private val authRepository: AuthRepository,
) {
    // --- Pengurus ---

    suspend fun pertandingan(matchId: Int): Resource<StatMatch> =
        authRepository.ambil({ api.matchStats(matchId) }) { it.toStatMatch() }

    /** @param stat statistik per id pemain. Pemain lain di roster tidak diubah. */
    suspend fun simpan(matchId: Int, stat: Map<Int, BoxScore>): Resource<HasilSimpanStat> =
        authRepository.ambil(
            {
                val stats = stat.map { (userId, angka) -> angka.toRequest(userId) }
                api.saveMatchStats(matchId, MatchStatsRequest(stats))
            },
        ) { HasilSimpanStat(it.peringatan?.ifBlank { null }) }

    suspend fun ubah(statId: Int, angka: BoxScore): Resource<Unit> =
        authRepository.aksi { api.updateStat(statId, angka.toRequest()) }

    suspend fun hapus(statId: Int): Resource<Unit> =
        authRepository.aksi { api.deleteStat(statId) }

    suspend fun daftarPemain(
        page: Int,
        q: String,
        posisi: String?,
    ): Resource<Halaman<PemainRingkas>> = authRepository.ambil(
        { api.playerStatsList(q.trim().ifEmpty { null }, posisi, page, PAGE_SIZE) },
    ) { it.pagination.halaman(it.items.map { item -> item.toPemainRingkas() }) }

    /** Mencari statistik per pertandingan menurut nama pemain atau lawan. */
    suspend fun cari(page: Int, q: String): Resource<Halaman<HasilCari>> =
        authRepository.ambil({ api.searchStats(q.trim(), page, PAGE_SIZE) }) {
            it.pagination.halaman(it.items.map { item -> item.toHasilCari() })
        }

    private fun <T> PaginationDto.halaman(items: List<T>) =
        Halaman(items, adaBerikutnya = page < totalPages)

    // --- Semua peran ---

    /** @param userId null = statistik milik user yang login. */
    suspend fun pemain(userId: Int?): Resource<StatPemain> = authRepository.ambil(
        { if (userId == null) api.myStats(MAKS_TREN) else api.playerStats(userId, MAKS_TREN) },
    ) { it.toStatPemain() }

    suspend fun leaderboard(
        kategori: KategoriStat,
        jenis: JenisMatch?,
    ): Resource<List<PeringkatPemain>> = authRepository.ambil(
        { api.leaderboard(kategori.kode, jenis?.name, LIMIT_LEADERBOARD) },
    ) { data -> data.items.map { it.toPeringkat() } }

    companion object {
        const val MAKS_TREN = 10
        private const val PAGE_SIZE = 20
        private const val LIMIT_LEADERBOARD = 50
    }
}
