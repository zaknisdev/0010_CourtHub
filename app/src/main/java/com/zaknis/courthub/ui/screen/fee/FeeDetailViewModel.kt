package com.zaknis.courthub.ui.screen.fee

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.AksiBayar
import com.zaknis.courthub.data.model.Pembayaran
import com.zaknis.courthub.data.model.StatusBayar
import com.zaknis.courthub.data.model.Tagihan
import com.zaknis.courthub.data.repository.FeeRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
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

data class FeeDetailUiState(
    val tagihan: Tagihan? = null,
    val q: String = "",
    /** null = semua status. */
    val status: StatusBayar? = null,
    /** null = belum dimuat untuk pencarian dan filter yang dipilih. */
    val pembayaran: List<Pembayaran>? = null,
    /** null = tidak sedang memuat. */
    val pemuatan: Pemuatan? = Pemuatan.AWAL,
    val error: String? = null,
    /** Pembayaran yang sedang dibuka di bottom sheet. */
    val dibuka: Pembayaran? = null,
    val isProcessing: Boolean = false,
    val pesan: String? = null,
    /** Terisi pesan dari server setelah tagihan dihapus dan layar boleh ditutup. */
    val pesanDihapus: String? = null,
) {
    val isFilterAktif: Boolean get() = q.isNotBlank() || status != null
}

class FeeDetailViewModel(
    private val repository: FeeRepository,
    private val id: Int,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeeDetailUiState())
    val uiState: StateFlow<FeeDetailUiState> = _uiState.asStateFlow()

    private var muatJob: Job? = null

    /** Dipanggil setiap layar tampil, termasuk saat kembali dari form. */
    fun onTampil() = muat(Pemuatan.DIAM)

    fun segarkan() = muat(Pemuatan.SEGARKAN)

    fun cobaLagi() = muat(Pemuatan.AWAL)

    fun cari(q: String) {
        _uiState.update { it.copy(q = q.take(MAKS_KATA_KUNCI)) }
        muat(Pemuatan.AWAL, jeda = DEBOUNCE_CARI_MS)
    }

    fun pilihStatus(status: StatusBayar?) {
        _uiState.update { it.copy(status = status) }
        muat(Pemuatan.AWAL)
    }

    private fun muat(diminta: Pemuatan, jeda: Long = 0) {
        // Pencarian yang belum sempat jalan membuat daftar lama tidak berlaku lagi.
        val pemuatan = if (muatJob?.isActive == true) Pemuatan.AWAL else diminta
        muatJob?.cancel()
        muatJob = viewModelScope.launch {
            delay(jeda)
            ambil(pemuatan)
        }
    }

    private suspend fun ambil(pemuatan: Pemuatan) {
        _uiState.update {
            val awal = pemuatan == Pemuatan.AWAL || it.pembayaran == null
            it.copy(
                pembayaran = if (awal) null else it.pembayaran,
                pemuatan = if (awal) Pemuatan.AWAL else pemuatan,
                error = null,
            )
        }
        val state = _uiState.value
        val result = repository.detail(id, state.q, state.status)
        _uiState.update {
            when (result) {
                is Resource.Success -> it.copy(
                    tagihan = result.data.tagihan,
                    pembayaran = result.data.pembayaran,
                    // Status di bottom sheet ikut diperbarui; tetap dibuka kalau tersaring filter.
                    dibuka = it.dibuka?.let { lama ->
                        result.data.pembayaran.find { baru -> baru.id == lama.id } ?: lama
                    },
                    pemuatan = null,
                )
                is Resource.Error -> when {
                    // Sudah dihapus Pengurus lain, data lama tidak boleh tampil lagi.
                    result.code == 404 -> it.copy(
                        tagihan = null,
                        pembayaran = null,
                        dibuka = null,
                        error = result.message,
                        pemuatan = null,
                    )
                    it.pembayaran == null -> it.copy(error = result.message, pemuatan = null)
                    else -> it.copy(pesan = result.pesanAksi(), pemuatan = null)
                }
            }
        }
    }

    fun buka(pembayaran: Pembayaran) = _uiState.update { it.copy(dibuka = pembayaran) }

    fun tutup() = _uiState.update { it.copy(dibuka = null) }

    /** @param alasan hanya dipakai saat menolak bukti atau membatalkan pelunasan. */
    fun jalankan(aksi: AksiBayar, alasan: String = "") {
        val paymentId = _uiState.value.dibuka?.id ?: return
        // Ditutup sekarang juga: Snackbar tidak terlihat di belakang bottom sheet.
        tutup()
        proses {
            when (aksi) {
                AksiBayar.VERIFIKASI -> repository.verifikasi(paymentId)
                AksiBayar.TOLAK -> repository.tolak(paymentId, alasan)
                AksiBayar.CATAT_TUNAI -> repository.catatTunai(paymentId)
                AksiBayar.BATALKAN_PELUNASAN -> repository.batalkanPelunasan(paymentId, alasan)
            }
        }
    }

    fun sinkronkan() = proses { repository.sinkronkan(id) }

    fun hapus() = proses(isHapus = true) { repository.hapus(id) }

    private fun proses(isHapus: Boolean = false, aksi: suspend () -> Resource<Unit>) {
        if (_uiState.value.isProcessing) return
        _uiState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            val result = aksi()
            if (isHapus && result is Resource.Success) {
                // isProcessing dibiarkan supaya tombol tetap mati sampai layar tertutup.
                muatJob?.cancel()
                _uiState.update { it.copy(pesanDihapus = result.message) }
                return@launch
            }
            _uiState.update { it.copy(isProcessing = false, pesan = result.pesanAksi()) }
            // Dilewati kalau jaringan putus, supaya pesan error yang sama tidak muncul dua kali.
            if (result !is Resource.Error || result.code != null) muat(Pemuatan.DIAM)
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                FeeDetailViewModel(
                    repository = appContainer.feeRepository,
                    id = checkNotNull(handle[Route.FeeDetail.ARG_ID]),
                )
            }
        }
    }
}
