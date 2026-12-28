package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.model.AiError
import com.zaknis.courthub.data.model.Analysis
import com.zaknis.courthub.data.model.KuotaAi
import com.zaknis.courthub.data.model.ScopeAnalisis
import com.zaknis.courthub.data.model.TipeAnalisis
import com.zaknis.courthub.data.model.toAiError
import com.zaknis.courthub.data.model.toAnalysis
import com.zaknis.courthub.data.model.toKuota
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.dto.AiEvaluationRequest
import com.zaknis.courthub.data.remote.dto.AiStartingFiveRequest
import com.zaknis.courthub.data.remote.dto.AiTrainingRequest
import com.zaknis.courthub.data.remote.dto.ApiResponse
import com.zaknis.courthub.util.Halaman
import com.zaknis.courthub.util.Resource

/**
 * Analisis AI. Anggota hanya bisa meminta dan melihat analisis tentang dirinya sendiri.
 *
 * Setiap [Resource.Error] dari sini membawa [AiError], dibaca lewat `error.ai`.
 *
 * `force` = minta analisis baru walau datanya belum berubah (memakai kuota).
 */
class AiRepository(
    private val api: ApiService,
    private val authRepository: AuthRepository,
) {
    /** @param userId null = diri sendiri. */
    suspend fun evaluate(userId: Int? = null, force: Boolean = false): Resource<Analysis> =
        ambilAi({ api.aiEvaluation(AiEvaluationRequest(userId, force)) }) { it.toAnalysis() }

    /**
     * @param scope [ScopeAnalisis.TIM] khusus Pengurus.
     * @param userId null = diri sendiri, diabaikan untuk [ScopeAnalisis.TIM].
     */
    suspend fun training(
        scope: ScopeAnalisis,
        userId: Int? = null,
        force: Boolean = false,
    ): Resource<Analysis> {
        val target = userId.takeIf { scope == ScopeAnalisis.PEMAIN }
        return ambilAi({ api.aiTraining(AiTrainingRequest(scope.kode, target, force)) }) {
            it.toAnalysis()
        }
    }

    /** Khusus Pengurus. Pertandingannya harus terjadwal dengan minimal 5 pemain di roster. */
    suspend fun startingFive(matchId: Int, force: Boolean = false): Resource<Analysis> =
        ambilAi({ api.aiStartingFive(AiStartingFiveRequest(matchId, force)) }) { it.toAnalysis() }

    /** Terbaru dulu. */
    suspend fun history(
        page: Int,
        tipe: TipeAnalisis? = null,
        userId: Int? = null,
        matchId: Int? = null,
    ): Resource<Halaman<Analysis>> =
        ambilAi({ api.aiAnalyses(tipe?.name, userId, matchId, page, PAGE_SIZE) }) { data ->
            Halaman(
                items = data.items.map { it.toAnalysis() },
                adaBerikutnya = data.pagination.page < data.pagination.totalPages,
            )
        }

    /**
     * Analisis terbaru yang tersimpan, null kalau belum ada.
     *
     * Backend tidak punya filter scope, jadi untuk [ScopeAnalisis.TIM] program latihan terbaru
     * diperiksa satu per satu, paling banyak [MAKS_HALAMAN_TIM] halaman.
     */
    suspend fun terakhir(
        tipe: TipeAnalisis,
        scope: ScopeAnalisis,
        userId: Int? = null,
        matchId: Int? = null,
    ): Resource<Analysis?> {
        for (page in 1..MAKS_HALAMAN_TIM) {
            when (val result = history(page, tipe, userId, matchId)) {
                is Resource.Error -> return result
                is Resource.Success -> {
                    val cocok = result.data.items.find { it.scope == scope }
                    if (cocok != null || !result.data.adaBerikutnya) {
                        return Resource.Success(cocok, result.message)
                    }
                }
            }
        }
        return Resource.Success(null, "")
    }

    suspend fun detail(id: Int): Resource<Analysis> =
        ambilAi({ api.aiAnalysis(id) }) { it.toAnalysis() }

    suspend fun quota(): Resource<KuotaAi> = ambilAi({ api.aiQuota() }) { it.toKuota() }

    private suspend fun <D, T : Any> ambilAi(
        call: suspend () -> ApiResponse<D>,
        ubah: (D & Any) -> T,
    ): Resource<T> = when (val result = authRepository.ambil(call, ubah)) {
        is Resource.Success -> result
        is Resource.Error -> result.copy(khusus = result.toAiError())
    }

    companion object {
        private const val PAGE_SIZE = 20
        private const val MAKS_HALAMAN_TIM = 5
    }
}
