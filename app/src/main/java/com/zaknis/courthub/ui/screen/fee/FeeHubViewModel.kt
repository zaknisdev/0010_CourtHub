package com.zaknis.courthub.ui.screen.fee

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.RekapKas
import com.zaknis.courthub.data.model.Tagihan
import com.zaknis.courthub.data.repository.FeeRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.DaftarBerhalaman
import com.zaknis.courthub.util.DaftarState
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TabIuran(@StringRes val label: Int) {
    TAGIHAN(R.string.iuran_tab_tagihan),
    REKAP(R.string.iuran_rekap_kas),
}

data class FeeHubUiState(
    val tab: TabIuran = TabIuran.TAGIHAN,
    val q: String = "",
    /** Rentang rekap, null = semua tanggal. */
    val dari: LocalDate? = null,
    val sampai: LocalDate? = null,
    /** null = belum berhasil dimuat. */
    val rekap: RekapKas? = null,
    val pemuatanRekap: Pemuatan? = Pemuatan.AWAL,
    val errorRekap: String? = null,
    val isMengirimPengingat: Boolean = false,
    val pesan: String? = null,
)

class FeeHubViewModel(private val repository: FeeRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(FeeHubUiState())
    val uiState: StateFlow<FeeHubUiState> = _uiState.asStateFlow()

    private val daftar = DaftarBerhalaman(
        scope = viewModelScope,
        kunci = Tagihan::id,
        onGagalPerbarui = { error -> _uiState.update { it.copy(pesan = error.pesanAksi()) } },
        ambilHalaman = { page -> repository.daftar(page, _uiState.value.q) },
    )
    val tagihan: StateFlow<DaftarState<Tagihan>> = daftar.state

    private var cariJob: Job? = null
    private var rekapJob: Job? = null

    /** Dipanggil setiap layar tampil, termasuk saat kembali dari detail atau form. */
    fun onTampil() = muatTab(Pemuatan.DIAM)

    fun segarkan() = muatTab(Pemuatan.SEGARKAN)

    fun cobaLagi() = muatTab(Pemuatan.AWAL)

    fun pilihTab(tab: TabIuran) {
        if (tab == _uiState.value.tab) return
        _uiState.update { it.copy(tab = tab) }
        muatTab(Pemuatan.DIAM)
    }

    fun cari(q: String) {
        _uiState.update { it.copy(q = q.take(MAKS_KATA_KUNCI)) }
        cariJob?.cancel()
        cariJob = viewModelScope.launch {
            delay(DEBOUNCE_CARI_MS)
            daftar.muat(Pemuatan.AWAL)
        }
    }

    fun muatBerikutnya() {
        // Selama debounce, kata kunci di state belum sama dengan milik daftar yang tampil.
        if (cariJob?.isActive != true) daftar.muatBerikutnya()
    }

    /** null = semua tanggal. */
    fun pilihRentang(dari: LocalDate?, sampai: LocalDate?) {
        _uiState.update { it.copy(dari = dari, sampai = sampai) }
        muatRekap(Pemuatan.AWAL)
    }

    private fun muatTab(pemuatan: Pemuatan) = when (_uiState.value.tab) {
        TabIuran.TAGIHAN -> {
            // Kata kunci yang belum sempat dicari membuat daftar lama tidak berlaku lagi.
            val menunggu = cariJob?.isActive == true
            cariJob?.cancel()
            daftar.muat(if (menunggu) Pemuatan.AWAL else pemuatan)
        }
        TabIuran.REKAP -> muatRekap(pemuatan)
    }

    private fun muatRekap(pemuatan: Pemuatan) {
        rekapJob?.cancel()
        _uiState.update {
            val awal = pemuatan == Pemuatan.AWAL || it.rekap == null
            it.copy(
                rekap = if (awal) null else it.rekap,
                pemuatanRekap = if (awal) Pemuatan.AWAL else pemuatan,
                errorRekap = null,
            )
        }
        rekapJob = viewModelScope.launch {
            val state = _uiState.value
            val result = repository.rekap(state.dari, state.sampai)
            _uiState.update {
                when (result) {
                    is Resource.Success -> it.copy(rekap = result.data, pemuatanRekap = null)
                    is Resource.Error -> if (it.rekap == null) {
                        it.copy(errorRekap = result.message, pemuatanRekap = null)
                    } else {
                        it.copy(pesan = result.pesanAksi(), pemuatanRekap = null)
                    }
                }
            }
        }
    }

    fun kirimPengingat() {
        if (_uiState.value.isMengirimPengingat) return
        _uiState.update { it.copy(isMengirimPengingat = true) }
        viewModelScope.launch {
            val result = repository.kirimPengingat()
            _uiState.update { it.copy(isMengirimPengingat = false, pesan = result.pesanAksi()) }
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { FeeHubViewModel(appContainer.feeRepository) }
        }
    }
}
