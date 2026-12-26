package com.zaknis.courthub.ui.screen.match

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.model.HasilMatch
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.Match
import com.zaknis.courthub.data.model.Rekor
import com.zaknis.courthub.data.model.StatusMatch
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.MatchRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.DaftarBerhalaman
import com.zaknis.courthub.util.DaftarState
import com.zaknis.courthub.util.Halaman
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val DEBOUNCE_CARI_MS = 400L

data class MatchFilter(
    val q: String = "",
    val jenis: JenisMatch? = null,
    val status: StatusMatch? = null,
    val hasil: HasilMatch? = null,
) {
    val isAktif: Boolean get() = this != MatchFilter()
}

data class MatchListUiState(
    val filter: MatchFilter = MatchFilter(),
    /** null = belum dimuat untuk filter jenis yang dipilih. */
    val rekor: Rekor? = null,
    val isPengurus: Boolean = false,
    val pesan: String? = null,
)

class MatchListViewModel(
    private val repository: MatchRepository,
    authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MatchListUiState())
    val uiState: StateFlow<MatchListUiState> = _uiState.asStateFlow()

    private val daftar = DaftarBerhalaman(
        scope = viewModelScope,
        kunci = Match::id,
        onGagalPerbarui = { error -> _uiState.update { it.copy(pesan = error.pesanAksi()) } },
        ambilHalaman = ::ambilHalaman,
    )
    val pertandingan: StateFlow<DaftarState<Match>> = daftar.state

    private var cariJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { user ->
                _uiState.update { it.copy(isPengurus = user?.role == Role.PENGURUS) }
            }
        }
    }

    private suspend fun ambilHalaman(page: Int): Resource<Halaman<Match>> {
        val filter = _uiState.value.filter
        val result = repository.list(page, filter.q, filter.jenis, filter.status, filter.hasil)
        return when (result) {
            is Resource.Success -> {
                _uiState.update { it.copy(rekor = result.data.rekor) }
                Resource.Success(result.data.halaman, result.message)
            }
            is Resource.Error -> result
        }
    }

    /** Dipanggil setiap layar tampil, termasuk saat kembali dari detail atau form. */
    fun onTampil() = muat(Pemuatan.DIAM)

    fun segarkan() = muat(Pemuatan.SEGARKAN)

    fun cobaLagi() = muat(Pemuatan.AWAL)

    fun muatBerikutnya() {
        // Selama debounce, kata kunci di state belum sama dengan milik daftar yang tampil.
        if (cariJob?.isActive != true) daftar.muatBerikutnya()
    }

    fun cari(q: String) {
        _uiState.update { it.copy(filter = it.filter.copy(q = q.take(100))) }
        cariJob?.cancel()
        cariJob = viewModelScope.launch {
            delay(DEBOUNCE_CARI_MS)
            daftar.muat(Pemuatan.AWAL)
        }
    }

    fun pilihJenis(jenis: JenisMatch?) = ubahFilter { it.copy(jenis = jenis) }

    fun pilihStatus(status: StatusMatch?) = ubahFilter { it.copy(status = status) }

    fun pilihHasil(hasil: HasilMatch?) = ubahFilter { it.copy(hasil = hasil) }

    fun resetFilter() = ubahFilter { MatchFilter() }

    private fun ubahFilter(change: (MatchFilter) -> MatchFilter) {
        _uiState.update {
            val filter = change(it.filter)
            // Rekor dihitung per jenis, jadi rekor jenis sebelumnya tidak boleh tersisa.
            val isJenisSama = filter.jenis == it.filter.jenis
            it.copy(filter = filter, rekor = if (isJenisSama) it.rekor else null)
        }
        muat(Pemuatan.AWAL)
    }

    private fun muat(pemuatan: Pemuatan) {
        cariJob?.cancel()
        daftar.muat(pemuatan)
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MatchListViewModel(appContainer.matchRepository, appContainer.authRepository)
            }
        }
    }
}
