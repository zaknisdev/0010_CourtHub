package com.zaknis.courthub.ui.screen.attendance

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.RekapAnggota
import com.zaknis.courthub.data.model.SesiPresensi
import com.zaknis.courthub.data.repository.AttendanceRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.DaftarBerhalaman
import com.zaknis.courthub.util.DaftarState
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.hariIniWib
import com.zaknis.courthub.util.pesanAksi
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val DEBOUNCE_CARI_MS = 400L
private const val RENTANG_AWAL_HARI = 30L

enum class TabRekap(@StringRes val label: Int) {
    REKAP(R.string.presensi_rekap),
    RIWAYAT(R.string.presensi_riwayat_sesi),
}

data class AttendanceRecapUiState(
    val tab: TabRekap = TabRekap.REKAP,
    val dari: LocalDate = hariIniWib().minusDays(RENTANG_AWAL_HARI - 1),
    val sampai: LocalDate = hariIniWib(),
    val q: String = "",
    /** null = belum berhasil dimuat. */
    val rekap: List<RekapAnggota>? = null,
    /** null = tidak sedang memuat. */
    val pemuatan: Pemuatan? = Pemuatan.AWAL,
    val error: String? = null,
    /** null = semua sesi. */
    val statusSesi: String? = null,
    val pesan: String? = null,
)

class AttendanceRecapViewModel(private val repository: AttendanceRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AttendanceRecapUiState())
    val uiState: StateFlow<AttendanceRecapUiState> = _uiState.asStateFlow()

    private val daftarSesi = DaftarBerhalaman(
        scope = viewModelScope,
        kunci = SesiPresensi::id,
        onGagalPerbarui = { error -> _uiState.update { it.copy(pesan = error.pesanAksi()) } },
        ambilHalaman = { page ->
            val state = _uiState.value
            repository.daftarSesi(page, state.statusSesi, state.dari, state.sampai)
        },
    )
    val sesi: StateFlow<DaftarState<SesiPresensi>> = daftarSesi.state

    private var rekapJob: Job? = null

    /** Dipanggil setiap layar tampil, termasuk saat kembali dari sesi. */
    fun onTampil() = muatTab(Pemuatan.DIAM)

    fun segarkan() = muatTab(Pemuatan.SEGARKAN)

    fun cobaLagi() = muatTab(Pemuatan.AWAL)

    fun muatSesiBerikutnya() = daftarSesi.muatBerikutnya()

    fun pilihTab(tab: TabRekap) {
        if (tab == _uiState.value.tab) return
        _uiState.update { it.copy(tab = tab) }
        muatTab(Pemuatan.DIAM)
    }

    /** Tab yang tidak tampil ikut dikosongkan supaya tidak sempat menampilkan rentang lama. */
    fun pilihRentang(dari: LocalDate, sampai: LocalDate) {
        _uiState.update { it.copy(dari = dari, sampai = sampai) }
        muatRekap(Pemuatan.AWAL)
        daftarSesi.muat(Pemuatan.AWAL)
    }

    fun pilihStatusSesi(status: String?) {
        _uiState.update { it.copy(statusSesi = status) }
        daftarSesi.muat(Pemuatan.AWAL)
    }

    fun cari(q: String) {
        _uiState.update { it.copy(q = q.take(100)) }
        muatRekap(Pemuatan.AWAL, jeda = DEBOUNCE_CARI_MS)
    }

    private fun muatTab(pemuatan: Pemuatan) = when (_uiState.value.tab) {
        TabRekap.REKAP -> muatRekap(pemuatan)
        TabRekap.RIWAYAT -> daftarSesi.muat(pemuatan)
    }

    private fun muatRekap(diminta: Pemuatan, jeda: Long = 0) {
        rekapJob?.cancel()
        rekapJob = viewModelScope.launch {
            delay(jeda)
            _uiState.update {
                val awal = diminta == Pemuatan.AWAL || it.rekap == null
                it.copy(
                    rekap = if (awal) null else it.rekap,
                    pemuatan = if (awal) Pemuatan.AWAL else diminta,
                    error = null,
                )
            }
            val state = _uiState.value
            val result = repository.rekap(state.dari, state.sampai, state.q)
            _uiState.update {
                when {
                    result is Resource.Success -> it.copy(rekap = result.data, pemuatan = null)
                    result is Resource.Error && it.rekap == null ->
                        it.copy(error = result.message, pemuatan = null)
                    else -> it.copy(pesan = result.pesanAksi(), pemuatan = null)
                }
            }
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { AttendanceRecapViewModel(appContainer.attendanceRepository) }
        }
    }
}
