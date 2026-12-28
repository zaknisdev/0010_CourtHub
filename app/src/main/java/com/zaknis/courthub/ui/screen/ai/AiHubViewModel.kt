package com.zaknis.courthub.ui.screen.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.Analysis
import com.zaknis.courthub.data.model.KuotaAi
import com.zaknis.courthub.data.model.Match
import com.zaknis.courthub.data.model.Pemain
import com.zaknis.courthub.data.model.TipeAnalisis
import com.zaknis.courthub.data.model.toPemain
import com.zaknis.courthub.data.repository.AiRepository
import com.zaknis.courthub.data.repository.MatchRepository
import com.zaknis.courthub.data.repository.MemberRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.DaftarBerhalaman
import com.zaknis.courthub.util.DaftarState
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiHubUiState(
    val kuota: KuotaAi? = null,
    /** null = semua tipe. */
    val tipe: TipeAnalisis? = null,
    val pemain: Pilihan<Pemain> = Pilihan(),
    val pertandingan: Pilihan<Match> = Pilihan(),
    val pesan: String? = null,
)

class AiHubViewModel(
    private val repository: AiRepository,
    private val memberRepository: MemberRepository,
    private val matchRepository: MatchRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiHubUiState())
    val uiState: StateFlow<AiHubUiState> = _uiState.asStateFlow()

    private val daftar = DaftarBerhalaman<Analysis>(
        scope = viewModelScope,
        kunci = { it.id },
        onGagalPerbarui = { error -> _uiState.update { it.copy(pesan = error.pesanAksi()) } },
        ambilHalaman = { page -> repository.history(page, _uiState.value.tipe) },
    )
    val riwayat: StateFlow<DaftarState<Analysis>> = daftar.state

    /** Dipanggil setiap layar tampil, supaya analisis yang baru dibuat langsung terlihat. */
    fun onTampil() = muat(Pemuatan.DIAM)

    fun segarkan() = muat(Pemuatan.SEGARKAN)

    fun cobaLagi() = muat(Pemuatan.AWAL)

    private fun muat(pemuatan: Pemuatan) {
        daftar.muat(pemuatan)
        viewModelScope.launch {
            val result = repository.quota()
            if (result is Resource.Success) _uiState.update { it.copy(kuota = result.data) }
        }
    }

    fun muatBerikutnya() = daftar.muatBerikutnya()

    fun pilihTipe(tipe: TipeAnalisis?) {
        _uiState.update { it.copy(tipe = tipe) }
        daftar.muat(Pemuatan.AWAL)
    }

    /** Dimuat saat dialognya dibuka, jadi selalu terbaru. */
    fun muatPemain() {
        _uiState.update { it.copy(pemain = Pilihan()) }
        viewModelScope.launch {
            val pemain = when (val result = memberRepository.semuaAktif()) {
                is Resource.Success -> Pilihan(result.data.map { it.toPemain() })
                is Resource.Error -> Pilihan(error = result.message)
            }
            _uiState.update { it.copy(pemain = pemain) }
        }
    }

    fun muatPertandingan() {
        _uiState.update { it.copy(pertandingan = Pilihan()) }
        viewModelScope.launch {
            val pertandingan = when (val result = matchRepository.mendatang()) {
                is Resource.Success -> Pilihan(result.data)
                is Resource.Error -> Pilihan(error = result.message)
            }
            _uiState.update { it.copy(pertandingan = pertandingan) }
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AiHubViewModel(
                    repository = appContainer.aiRepository,
                    memberRepository = appContainer.memberRepository,
                    matchRepository = appContainer.matchRepository,
                )
            }
        }
    }
}
