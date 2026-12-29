package com.zaknis.courthub.ui.screen.stat

import androidx.compose.ui.semantics.error
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.BoxScore
import com.zaknis.courthub.data.model.Pemain
import com.zaknis.courthub.data.model.StatRoster
import com.zaknis.courthub.data.model.poin
import com.zaknis.courthub.data.repository.StatRepository
import com.zaknis.courthub.data.repository.aksi
import com.zaknis.courthub.data.repository.ambil
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class IsianPemain(
    val pemain: Pemain,
    /** null = belum pernah disimpan. */
    val statId: Int?,
    /** Isian yang tersimpan di server. */
    val awal: InputStat,
    val input: InputStat,
) {
    val isTersimpan: Boolean get() = statId != null

    /** Yang tersimpan tetap dianggap terisi walau semua angkanya dikosongkan, artinya nol. */
    val isTerisi: Boolean get() = isTersimpan || !input.isKosong

    val isBerubah: Boolean get() = input != awal
}

/** Menyusun isian dari data server. Isian lama yang belum disimpan tidak ditimpa. */
fun susunIsian(roster: List<StatRoster>, lama: List<IsianPemain>): List<IsianPemain> =
    susunIsian(roster, lama.belumDisimpan())

/** Isian yang berbeda dari server, per id pemain. */
private fun List<IsianPemain>.belumDisimpan(): Map<Int, InputStat> =
    filter { it.isBerubah }.associate { it.pemain.id to it.input }

private fun susunIsian(roster: List<StatRoster>, berubah: Map<Int, InputStat>): List<IsianPemain> {
    return roster.map {
        val awal = it.angka?.let(InputStat::dari) ?: InputStat()
        IsianPemain(it.pemain, it.statId, awal, berubah[it.pemain.id] ?: awal)
    }
}

data class StatInputUiState(
    val lawan: String = "",
    val skorTim: Int = 0,
    /** null = belum berhasil dimuat. */
    val isian: List<IsianPemain>? = null,
    val error: String? = null,
    val isProcessing: Boolean = false,
    val pesan: String? = null,
    /** Peringatan dari server setelah data tersimpan. */
    val peringatan: String? = null,
) {
    private val terisi: List<IsianPemain> get() = isian.orEmpty().filter { it.isTerisi }

    val totalPoin: Int get() = terisi.sumOf { it.input.angka.poin }

    val adaPerubahan: Boolean get() = isian.orEmpty().any { it.isBerubah }

    val bisaDisimpan: Boolean
        get() = !isProcessing && terisi.isNotEmpty() && terisi.all { it.input.errors.isEmpty() }

    fun untukDikirim(): Map<Int, BoxScore> = terisi.associate { it.pemain.id to it.input.angka }
}

class StatInputViewModel(
    private val repository: StatRepository,
    private val matchId: Int,
    private val tersimpan: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatInputUiState())
    val uiState: StateFlow<StatInputUiState> = _uiState.asStateFlow()

    init {
        muat()
    }

    fun muat() {
        _uiState.update { it.copy(error = null) }
        viewModelScope.launch { ambil() }
    }

    private suspend fun ambil() {
        val result = repository.pertandingan(matchId)
        _uiState.update {
            when {
                result is Resource.Success -> it.copy(
                    lawan = result.data.lawan,
                    skorTim = result.data.skorTim,
                    isian = susunIsian(
                        result.data.roster,
                        it.isian?.belumDisimpan() ?: tersimpan[KEY_ISIAN] ?: emptyMap(),
                    ),
                )
                result is Resource.Error && it.isian == null -> it.copy(error = result.message)
                else -> it.copy(pesan = result.pesanAksi())
            }
        }
        simpanSementara()
    }

    private fun simpanSementara() {
        val isian = _uiState.value.isian ?: return
        tersimpan[KEY_ISIAN] = HashMap(isian.belumDisimpan())
    }

    fun ubah(userId: Int, input: InputStat) {
        _uiState.update { state ->
            state.copy(
                isian = state.isian?.map {
                    if (it.pemain.id == userId) it.copy(input = input) else it
                },
            )
        }
        simpanSementara()
    }

    fun simpan() {
        val state = _uiState.value
        if (!state.bisaDisimpan) return
        proses {
            val result = repository.simpan(matchId, state.untukDikirim())
            if (result is Resource.Success) {
                // Isian sudah sama dengan server, jadi boleh ditimpa saat dimuat ulang.
                _uiState.update {
                    it.copy(
                        isian = it.isian?.map { isian -> isian.copy(awal = isian.input) },
                        peringatan = result.data.peringatan,
                    )
                }
            }
            result
        }
    }

    fun hapus(isian: IsianPemain) {
        val statId = isian.statId ?: return
        proses {
            val result = repository.hapus(statId)
            if (result is Resource.Success) ubah(isian.pemain.id, isian.awal)
            result
        }
    }

    private fun proses(aksi: suspend () -> Resource<*>) {
        if (_uiState.value.isProcessing) return
        _uiState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            val result = aksi()
            _uiState.update { it.copy(pesan = result.pesanAksi()) }
            // Dilewati kalau jaringan putus, supaya pesan error yang sama tidak muncul dua kali.
            if (result !is Resource.Error || result.code != null) ambil()
            _uiState.update { it.copy(isProcessing = false) }
        }
    }

    fun onPeringatanDitutup() = _uiState.update { it.copy(peringatan = null) }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        private const val KEY_ISIAN = "isian"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                StatInputViewModel(
                    repository = appContainer.statRepository,
                    matchId = checkNotNull(handle[Route.MatchStats.ARG_ID]),
                    tersimpan = handle,
                )
            }
        }
    }
}
