package com.zaknis.courthub.ui.screen.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.RiwayatPresensi
import com.zaknis.courthub.data.model.StatusPresensi
import com.zaknis.courthub.data.repository.AttendanceRepository
import com.zaknis.courthub.data.repository.HasilSesiAktif
import com.zaknis.courthub.data.repository.RiwayatSaya
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.DaftarBerhalaman
import com.zaknis.courthub.util.DaftarState
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MIN_ALASAN_IZIN = 5

/** @return pesan error, null = valid. */
internal fun validasiAlasanIzin(alasan: String): String? =
    if (alasan.length < MIN_ALASAN_IZIN) "Alasan minimal $MIN_ALASAN_IZIN karakter" else null

data class FormIzin(
    val sessionId: Int,
    val isMengirim: Boolean = false,
    val error: String? = null,
)

data class AttendanceHomeUiState(
    /** null = belum berhasil dimuat. */
    val sesiAktif: HasilSesiAktif? = null,
    val errorSesi: String? = null,
    /** Halaman riwayat yang terakhir dimuat, sumber persentase dan periodenya. */
    val riwayat: RiwayatSaya? = null,
    /** null = form izin tertutup. */
    val izin: FormIzin? = null,
    val pesan: String? = null,
)

class AttendanceHomeViewModel(private val repository: AttendanceRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AttendanceHomeUiState())
    val uiState: StateFlow<AttendanceHomeUiState> = _uiState.asStateFlow()

    private val daftarRiwayat = DaftarBerhalaman(
        scope = viewModelScope,
        kunci = RiwayatPresensi::id,
        onGagalPerbarui = { error -> _uiState.update { it.copy(pesan = error.pesanAksi()) } },
        ambilHalaman = { page ->
            when (val result = repository.riwayatSaya(page)) {
                is Resource.Error -> result
                is Resource.Success -> {
                    _uiState.update { it.copy(riwayat = result.data) }
                    Resource.Success(result.data.halaman, result.message)
                }
            }
        },
    )
    val riwayat: StateFlow<DaftarState<RiwayatPresensi>> = daftarRiwayat.state

    private var sesiJob: Job? = null

    /** Dipanggil setiap layar tampil, termasuk saat kembali dari scan. */
    fun onTampil() = muat(Pemuatan.DIAM)

    fun segarkan() = muat(Pemuatan.SEGARKAN)

    fun muatRiwayatLagi() = daftarRiwayat.muat(Pemuatan.AWAL)

    fun muatRiwayatBerikutnya() = daftarRiwayat.muatBerikutnya()

    private fun muat(pemuatan: Pemuatan) {
        muatSesi()
        daftarRiwayat.muat(pemuatan)
    }

    fun muatSesi() {
        sesiJob?.cancel()
        _uiState.update { it.copy(errorSesi = null) }
        sesiJob = viewModelScope.launch {
            val result = repository.sesiAktif()
            _uiState.update {
                when (result) {
                    is Resource.Success -> it.copy(sesiAktif = result.data)
                    // Status lama tidak dipertahankan: tombol presensinya bisa sudah tidak berlaku.
                    is Resource.Error -> it.copy(sesiAktif = null, errorSesi = result.message)
                }
            }
        }
    }

    // --- Izin ---

    fun bukaIzin(sessionId: Int) = _uiState.update { it.copy(izin = FormIzin(sessionId)) }

    /** Permintaan yang sudah terkirim tetap berjalan, hasilnya tampil sebagai Snackbar. */
    fun tutupIzin() = _uiState.update { it.copy(izin = null) }

    fun kirimIzin(status: StatusPresensi, alasan: String?) {
        val form = _uiState.value.izin ?: return
        if (form.isMengirim) return
        _uiState.update { it.copy(izin = form.copy(isMengirim = true, error = null)) }
        viewModelScope.launch {
            val result = repository.ajukanIzin(form.sessionId, status, alasan.orEmpty())
            _uiState.update {
                if (result is Resource.Error && it.izin != null) {
                    it.copy(izin = form.copy(isMengirim = false, error = result.message))
                } else {
                    it.copy(izin = null, pesan = result.pesanAksi())
                }
            }
            if (result is Resource.Success) onTampil()
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { AttendanceHomeViewModel(appContainer.attendanceRepository) }
        }
    }
}
