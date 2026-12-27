package com.zaknis.courthub.ui.screen.fee

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.RingkasanSaya
import com.zaknis.courthub.data.model.StatusBayar
import com.zaknis.courthub.data.model.TagihanSaya
import com.zaknis.courthub.data.repository.FeeRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.FotoProcessor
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

/** Bukti yang sudah dipilih dari galeri tetapi belum selesai dikirim. */
data class Unggahan(
    val paymentId: Int,
    /** null = foto masih disiapkan. */
    val jpeg: ByteArray? = null,
    /** 0–1, null = belum dikirim. */
    val progres: Float? = null,
    val error: String? = null,
) {
    val isMengirim: Boolean get() = progres != null
}

data class MyFeesUiState(
    val q: String = "",
    /** null = semua status. */
    val status: StatusBayar? = null,
    /** null = belum berhasil dimuat. */
    val tagihan: List<TagihanSaya>? = null,
    val ringkasan: RingkasanSaya? = null,
    /** null = tidak sedang memuat. */
    val pemuatan: Pemuatan? = Pemuatan.AWAL,
    val error: String? = null,
    val unggahan: Unggahan? = null,
    val pesan: String? = null,
) {
    val isFilterAktif: Boolean get() = q.isNotBlank() || status != null
}

class MyFeesViewModel(
    private val repository: FeeRepository,
    private val fotoProcessor: FotoProcessor,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MyFeesUiState())
    val uiState: StateFlow<MyFeesUiState> = _uiState.asStateFlow()

    private var muatJob: Job? = null
    private var siapkanJob: Job? = null

    /** Dipanggil setiap layar tampil, supaya hasil verifikasi Pengurus langsung terlihat. */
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
            _uiState.update {
                val awal = pemuatan == Pemuatan.AWAL || it.tagihan == null
                it.copy(
                    tagihan = if (awal) null else it.tagihan,
                    pemuatan = if (awal) Pemuatan.AWAL else pemuatan,
                    error = null,
                )
            }
            val state = _uiState.value
            val result = repository.iuranSaya(state.q, state.status)
            _uiState.update {
                when (result) {
                    is Resource.Success -> it.copy(
                        tagihan = result.data.tagihan,
                        ringkasan = result.data.ringkasan,
                        pemuatan = null,
                    )
                    is Resource.Error -> if (it.tagihan == null) {
                        it.copy(error = result.message, pemuatan = null)
                    } else {
                        it.copy(pesan = result.pesanAksi(), pemuatan = null)
                    }
                }
            }
        }
    }

    /** Menyiapkan foto dari galeri untuk dipratinjau, belum dikirim. */
    fun pilihBukti(paymentId: Int, uri: Uri) {
        if (_uiState.value.unggahan?.isMengirim == true) return
        siapkanJob?.cancel()
        _uiState.update { it.copy(unggahan = Unggahan(paymentId)) }
        siapkanJob = viewModelScope.launch {
            val jpeg = fotoProcessor.siapkan(uri, FotoProcessor.SISI_BUKTI)
            _uiState.update {
                if (jpeg == null) {
                    it.copy(unggahan = null, pesan = FotoProcessor.MSG_GAGAL_DIBACA)
                } else {
                    it.copy(unggahan = Unggahan(paymentId, jpeg))
                }
            }
        }
    }

    fun batalUnggah() {
        if (_uiState.value.unggahan?.isMengirim == true) return
        siapkanJob?.cancel()
        _uiState.update { it.copy(unggahan = null) }
    }

    fun kirimBukti() {
        val unggahan = _uiState.value.unggahan ?: return
        val jpeg = unggahan.jpeg ?: return
        if (unggahan.isMengirim) return

        ubahUnggahan { it.copy(progres = 0f, error = null) }
        viewModelScope.launch {
            val result = repository.unggahBukti(unggahan.paymentId, jpeg) { progres ->
                ubahUnggahan { it.copy(progres = progres) }
            }
            when (result) {
                is Resource.Success ->
                    _uiState.update { it.copy(unggahan = null, pesan = result.pesanAksi()) }
                // Pratinjau tetap terbuka supaya bisa langsung dicoba lagi.
                is Resource.Error ->
                    ubahUnggahan { it.copy(progres = null, error = result.message) }
            }
            // Dilewati kalau jaringan putus. Selain itu statusnya bisa sudah diubah Pengurus.
            if (result !is Resource.Error || result.code != null) muat(Pemuatan.DIAM)
        }
    }

    private fun ubahUnggahan(ubah: (Unggahan) -> Unggahan) =
        _uiState.update { it.copy(unggahan = it.unggahan?.let(ubah)) }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { MyFeesViewModel(appContainer.feeRepository, appContainer.fotoProcessor) }
        }
    }
}
