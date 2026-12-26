package com.zaknis.courthub.ui.screen.stat

import androidx.compose.ui.semantics.error
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.model.BarisStat
import com.zaknis.courthub.data.model.StatPemain
import com.zaknis.courthub.data.model.TitikTren
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.StatRepository
import com.zaknis.courthub.data.repository.aksi
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TREN_PENDEK = 5

/** Baris game log yang sedang diubah lewat dialog. */
data class UbahBaris(
    val baris: BarisStat,
    val input: InputStat = InputStat.dari(baris.angka),
    val isSaving: Boolean = false,
    val error: String? = null,
)

data class PlayerStatUiState(
    /** null = belum berhasil dimuat. */
    val stat: StatPemain? = null,
    val isPengurus: Boolean = false,
    val error: String? = null,
    val isRefreshing: Boolean = false,
    val jumlahTren: Int = StatRepository.MAKS_TREN,
    val metrik: MetrikTren = MetrikTren.POIN,
    val q: String = "",
    val ubah: UbahBaris? = null,
    val pesan: String? = null,
) {
    val tren: List<TitikTren> get() = stat?.tren.orEmpty().takeLast(jumlahTren)

    val gameLog: List<BarisStat>
        get() = stat?.gameLog.orEmpty().filter { it.lawan.contains(q.trim(), ignoreCase = true) }
}

/** @param userId null = statistik milik user yang login. */
class PlayerStatViewModel(
    private val repository: StatRepository,
    authRepository: AuthRepository,
    private val userId: Int?,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PlayerStatUiState())
    val uiState: StateFlow<PlayerStatUiState> = _uiState.asStateFlow()

    private var muatJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { user ->
                _uiState.update { it.copy(isPengurus = user?.role == Role.PENGURUS) }
            }
        }
        muat()
    }

    fun muat() {
        _uiState.update { it.copy(error = null) }
        jalankanMuat()
    }

    fun segarkan() {
        _uiState.update { it.copy(isRefreshing = true) }
        jalankanMuat()
    }

    private fun jalankanMuat() {
        muatJob?.cancel()
        muatJob = viewModelScope.launch {
            val result = repository.pemain(userId)
            _uiState.update {
                val selesai = it.copy(isRefreshing = false)
                when {
                    result is Resource.Success -> selesai.copy(stat = result.data)
                    result is Resource.Error && it.stat == null ->
                        selesai.copy(error = result.message)
                    else -> selesai.copy(pesan = result.pesanAksi())
                }
            }
        }
    }

    fun pilihJumlahTren(pendek: Boolean) = _uiState.update {
        it.copy(jumlahTren = if (pendek) TREN_PENDEK else StatRepository.MAKS_TREN)
    }

    fun pilihMetrik(metrik: MetrikTren) = _uiState.update { it.copy(metrik = metrik) }

    fun cari(q: String) = _uiState.update { it.copy(q = q.take(100)) }

    fun mulaiUbah(baris: BarisStat) = _uiState.update { it.copy(ubah = UbahBaris(baris)) }

    fun batalUbah() = _uiState.update {
        if (it.ubah?.isSaving == true) it else it.copy(ubah = null)
    }

    fun onInputChange(input: InputStat) =
        _uiState.update { it.copy(ubah = it.ubah?.copy(input = input, error = null)) }

    fun simpan() {
        val ubah = _uiState.value.ubah ?: return
        if (ubah.input.errors.isEmpty()) {
            proses { repository.ubah(ubah.baris.id, ubah.input.angka) }
        }
    }

    fun hapus() {
        val ubah = _uiState.value.ubah ?: return
        proses { repository.hapus(ubah.baris.id) }
    }

    private fun proses(aksi: suspend () -> Resource<Unit>) {
        if (_uiState.value.ubah?.isSaving != false) return
        _uiState.update { it.copy(ubah = it.ubah?.copy(isSaving = true, error = null)) }
        viewModelScope.launch {
            when (val result = aksi()) {
                is Resource.Success -> {
                    _uiState.update { it.copy(ubah = null, pesan = result.message) }
                    jalankanMuat()
                }
                // Dialog tetap terbuka supaya angka yang sudah diketik tidak hilang.
                is Resource.Error -> _uiState.update {
                    it.copy(ubah = it.ubah?.copy(isSaving = false, error = result.message))
                }
            }
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                PlayerStatViewModel(
                    repository = appContainer.statRepository,
                    authRepository = appContainer.authRepository,
                    userId = handle[Route.PlayerStats.ARG_ID],
                )
            }
        }
    }
}
