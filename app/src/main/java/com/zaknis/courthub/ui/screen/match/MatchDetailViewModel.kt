package com.zaknis.courthub.ui.screen.match

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.model.Match
import com.zaknis.courthub.data.model.MatchDetail
import com.zaknis.courthub.data.model.StatusMatch
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.MatchRepository
import com.zaknis.courthub.data.repository.aksi
import com.zaknis.courthub.data.repository.ambil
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

data class MatchDetailUiState(
    val detail: MatchDetail? = null,
    val isPengurus: Boolean = false,
    val error: String? = null,
    val isProcessing: Boolean = false,
    val pesan: String? = null,
    /** Terisi pesan dari server setelah pertandingan dihapus dan layar boleh ditutup. */
    val pesanDihapus: String? = null,
) {
    private val match: Match? get() = detail?.match

    /** Data, roster, dan skor pertandingan yang dibatalkan tidak bisa diubah lagi. */
    val bisaDiubah: Boolean get() = isPengurus && match?.isDibatalkan == false

    val bisaDibatalkan: Boolean get() = isPengurus && match?.status == StatusMatch.TERJADWAL

    val bisaInputStatistik: Boolean get() = isPengurus && match?.status == StatusMatch.SELESAI

    val bisaSaranStarter: Boolean
        get() = isPengurus && match?.status == StatusMatch.TERJADWAL &&
            detail?.roster.orEmpty().size >= JUMLAH_STARTER

    val bisaDihapus: Boolean get() = isPengurus && match?.punyaStatistik == false
}

private const val JUMLAH_STARTER = 5

class MatchDetailViewModel(
    private val repository: MatchRepository,
    authRepository: AuthRepository,
    private val id: Int,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MatchDetailUiState())
    val uiState: StateFlow<MatchDetailUiState> = _uiState.asStateFlow()

    private var muatJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { user ->
                _uiState.update { it.copy(isPengurus = user?.role == Role.PENGURUS) }
            }
        }
    }

    /** Dipanggil setiap layar tampil, termasuk saat kembali dari form, roster, atau skor. */
    fun muat() {
        muatJob?.cancel()
        _uiState.update { it.copy(error = null) }
        muatJob = viewModelScope.launch { ambil() }
    }

    private suspend fun ambil() {
        val result = repository.detail(id)
        _uiState.update {
            when (result) {
                is Resource.Success -> it.copy(detail = result.data)
                // 404: sudah dihapus Pengurus lain, data lama tidak boleh tampil lagi.
                is Resource.Error -> if (it.detail == null || result.code == 404) {
                    it.copy(detail = null, error = result.message)
                } else {
                    it.copy(pesan = result.pesanAksi())
                }
            }
        }
    }

    fun batalkan(alasan: String) = proses { repository.cancel(id, alasan) }

    fun hapus() = proses(isHapus = true) { repository.delete(id) }

    private fun proses(isHapus: Boolean = false, aksi: suspend () -> Resource<Unit>) {
        if (_uiState.value.isProcessing) return
        muatJob?.cancel()
        _uiState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            val result = aksi()
            if (isHapus && result is Resource.Success) {
                // isProcessing dibiarkan supaya tombol tetap mati sampai layar tertutup.
                _uiState.update { it.copy(pesanDihapus = result.message) }
                return@launch
            }
            _uiState.update { it.copy(pesan = result.pesanAksi()) }
            // Dilewati kalau jaringan putus, supaya pesan error yang sama tidak muncul dua kali.
            if (result !is Resource.Error || result.code != null) ambil()
            _uiState.update { it.copy(isProcessing = false) }
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                MatchDetailViewModel(
                    repository = appContainer.matchRepository,
                    authRepository = appContainer.authRepository,
                    id = checkNotNull(handle[Route.MatchDetail.ARG_ID]),
                )
            }
        }
    }
}
