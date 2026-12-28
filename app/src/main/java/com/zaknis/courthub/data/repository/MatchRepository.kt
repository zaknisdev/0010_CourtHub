package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.model.HasilMatch
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.Match
import com.zaknis.courthub.data.model.MatchDetail
import com.zaknis.courthub.data.model.Rekor
import com.zaknis.courthub.data.model.SkorBabak
import com.zaknis.courthub.data.model.StatusMatch
import com.zaknis.courthub.data.model.toDetail
import com.zaknis.courthub.data.model.toDto
import com.zaknis.courthub.data.model.toMatch
import com.zaknis.courthub.data.model.toRekor
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.dto.CancelMatchRequest
import com.zaknis.courthub.data.remote.dto.MatchRequest
import com.zaknis.courthub.data.remote.dto.RosterRequest
import com.zaknis.courthub.data.remote.dto.ScoreRequest
import com.zaknis.courthub.util.Halaman
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.hariIniWib

data class MatchPage(val halaman: Halaman<Match>, val rekor: Rekor)

/** Pertandingan. Semua peran bisa membaca, perubahan hanya untuk Pengurus. */
class MatchRepository(
    private val api: ApiService,
    private val authRepository: AuthRepository,
) {
    /** Parameter null atau kosong berarti tanpa filter tersebut. */
    suspend fun list(
        page: Int,
        q: String = "",
        jenis: JenisMatch? = null,
        status: StatusMatch? = null,
        hasil: HasilMatch? = null,
    ): Resource<MatchPage> = authRepository.ambil(
        {
            api.matches(
                q = q.trim().ifEmpty { null },
                jenis = jenis?.name,
                status = status?.name,
                hasil = hasil?.name,
                page = page,
                limit = PAGE_SIZE,
            )
        },
    ) { data ->
        MatchPage(
            halaman = Halaman(
                items = data.items.map { it.toMatch() },
                adaBerikutnya = data.pagination.page < data.pagination.totalPages,
            ),
            rekor = data.rekor.toRekor(),
        )
    }

    /** Pertandingan terjadwal mulai hari ini, yang terdekat dulu. */
    suspend fun mendatang(): Resource<List<Match>> {
        val semua = mutableListOf<Match>()
        var page = 1
        while (true) {
            when (val result = list(page, status = StatusMatch.TERJADWAL)) {
                is Resource.Error -> return result
                is Resource.Success -> {
                    semua += result.data.halaman.items
                    if (!result.data.halaman.adaBerikutnya) {
                        val hariIni = hariIniWib()
                        return Resource.Success(
                            semua.distinctBy { it.id }
                                .filter { it.tanggal >= hariIni }
                                .sortedWith(compareBy({ it.tanggal }, { it.jam })),
                            result.message,
                        )
                    }
                    page++
                }
            }
        }
    }

    suspend fun detail(id: Int): Resource<MatchDetail> =
        authRepository.ambil({ api.match(id) }) { it.toDetail() }

    suspend fun create(request: MatchRequest): Resource<Unit> =
        authRepository.aksi { api.createMatch(request) }

    suspend fun update(id: Int, request: MatchRequest): Resource<Unit> =
        authRepository.aksi { api.updateMatch(id, request) }

    suspend fun simpanRoster(id: Int, userIds: List<Int>): Resource<Unit> =
        authRepository.aksi { api.updateRoster(id, RosterRequest(userIds)) }

    suspend fun simpanSkor(id: Int, skor: List<SkorBabak>): Resource<Unit> =
        authRepository.aksi { api.updateScore(id, ScoreRequest(skor.map { it.toDto() })) }

    suspend fun cancel(id: Int, alasan: String): Resource<Unit> =
        authRepository.aksi {
            api.cancelMatch(id, CancelMatchRequest(alasan.trim().ifEmpty { null }))
        }

    suspend fun delete(id: Int): Resource<Unit> =
        authRepository.aksi { api.deleteMatch(id) }

    companion object {
        const val PAGE_SIZE = 20
    }
}
