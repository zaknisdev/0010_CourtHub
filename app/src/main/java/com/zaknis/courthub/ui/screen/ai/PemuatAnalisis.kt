package com.zaknis.courthub.ui.screen.ai

import com.zaknis.courthub.data.model.AiError
import com.zaknis.courthub.data.model.Analysis
import com.zaknis.courthub.data.model.PemakaianKuota
import com.zaknis.courthub.data.model.ai
import com.zaknis.courthub.data.repository.AiRepository
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MSG_DARI_CACHE = "Data belum berubah, menampilkan hasil tersimpan"

data class AnalisisState(
    /** null = belum pernah dibuat. */
    val hasil: Analysis? = null,
    val kuota: PemakaianKuota? = null,
    /** Sedang mencari hasil yang tersimpan. */
    val isMemuat: Boolean = false,
    /** Sedang menunggu jawaban AI. */
    val isMembuat: Boolean = false,
    val errorMuat: String? = null,
    /** Gagal membuat analisis. [hasil] lama tetap ditampilkan. */
    val error: AiError? = null,
    val pesan: String? = null,
)

/**
 * Alur yang sama untuk evaluasi, latihan, dan starting five: tampilkan hasil terakhir yang
 * tersimpan, lalu buat yang baru kalau diminta.
 */
class PemuatAnalisis(
    private val scope: CoroutineScope,
    private val repository: AiRepository,
    private val ambilTerakhir: suspend () -> Resource<Analysis?>,
    private val buat: suspend (paksa: Boolean) -> Resource<Analysis>,
) {
    private val _state = MutableStateFlow(AnalisisState())
    val state: StateFlow<AnalisisState> = _state.asStateFlow()

    private var job: Job? = null
    private var paksaTerakhir = false

    /** Mengosongkan layar lalu mencari hasil tersimpan, juga setelah pilihan pemain berganti. */
    fun muat() {
        job?.cancel()
        _state.update { AnalisisState(kuota = it.kuota, isMemuat = true) }
        job = scope.launch {
            launch { segarkanKuota() }
            val result = ambilTerakhir()
            _state.update {
                when (result) {
                    is Resource.Success -> it.copy(isMemuat = false, hasil = result.data)
                    is Resource.Error -> it.copy(isMemuat = false, errorMuat = result.message)
                }
            }
        }
    }

    /** Untuk pilihan yang belum lengkap, mis. pemain belum dipilih. */
    fun kosongkan() {
        job?.cancel()
        _state.update { AnalisisState(kuota = it.kuota) }
    }

    /** @param paksa buat baru walau datanya belum berubah. */
    fun buat(paksa: Boolean) {
        if (_state.value.isMembuat || _state.value.isMemuat) return
        paksaTerakhir = paksa
        _state.update { it.copy(isMembuat = true, error = null, errorMuat = null) }
        job = scope.launch {
            val result = buat.invoke(paksa)
            _state.update {
                when (result) {
                    is Resource.Success -> it.copy(
                        isMembuat = false,
                        hasil = result.data,
                        kuota = result.data.kuota ?: it.kuota,
                        pesan = MSG_DARI_CACHE.takeIf { result.data.dariCache },
                    )
                    is Resource.Error -> {
                        val error = result.ai
                        it.copy(
                            isMembuat = false,
                            // Layar Login sudah menampilkan "Sesi berakhir".
                            error = error.takeIf { result.pesanAksi() != null },
                            hasil = (error as? AiError.LayananSibuk)?.terakhir ?: it.hasil,
                        )
                    }
                }
            }
            if (result is Resource.Error) segarkanKuota()
        }
    }

    fun cobaLagi() = if (_state.value.errorMuat != null) muat() else buat(paksaTerakhir)

    private suspend fun segarkanKuota() {
        val result = repository.quota()
        if (result is Resource.Success) {
            _state.update {
                it.copy(kuota = PemakaianKuota(result.data.terpakai, result.data.batas))
            }
        }
    }

    fun onPesanTampil() = _state.update { it.copy(pesan = null) }
}
