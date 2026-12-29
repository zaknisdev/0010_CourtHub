package com.zaknis.courthub.ui.screen.report

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.R
import com.zaknis.courthub.data.local.LocalReportStore
import com.zaknis.courthub.data.model.FileLaporan
import com.zaknis.courthub.data.model.JenisLaporan
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.Laporan
import com.zaknis.courthub.data.model.MAKS_HARI_LAPORAN
import com.zaknis.courthub.data.repository.ReportRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.hariIniWib
import com.zaknis.courthub.util.pesanAksi
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

enum class TabLaporan(@StringRes val label: Int) {
    BUAT(R.string.laporan_buat_laporan),
    FILE(R.string.laporan_file_laporan),
}

data class Rentang(val dari: LocalDate, val sampai: LocalDate) {
    val jumlahHari: Long get() = ChronoUnit.DAYS.between(dari, sampai) + 1
}

/** Pilihan cepat, selalu berupa bulan penuh. */
enum class PeriodeCepat(@StringRes val label: Int) {
    BULAN_INI(R.string.umum_bulan_ini),
    BULAN_LALU(R.string.laporan_bulan_lalu),
    TIGA_BULAN(R.string.laporan_3_bulan_terakhir);

    fun rentang(hariIni: LocalDate): Rentang {
        val bulanIni = YearMonth.from(hariIni)
        val (awal, akhir) = when (this) {
            BULAN_INI -> bulanIni to bulanIni
            BULAN_LALU -> bulanIni.minusMonths(1) to bulanIni.minusMonths(1)
            TIGA_BULAN -> bulanIni.minusMonths(2) to bulanIni
        }
        return Rentang(awal.atDay(1), akhir.atEndOfMonth())
    }
}

/** @property fileBaru terisi kalau Snackbar perlu tombol untuk membuka file itu. */
data class PesanLaporan(val teks: String, val fileBaru: String? = null)

data class ReportUiState(
    val tab: TabLaporan = TabLaporan.BUAT,
    val jenis: JenisLaporan = JenisLaporan.PRESENSI,
    /** null = memakai [kustom]. */
    val periode: PeriodeCepat? = PeriodeCepat.BULAN_INI,
    val kustom: Rentang? = null,
    /** Hanya untuk laporan statistik, null = semua jenis. */
    val jenisMatch: JenisMatch? = null,
    /** null = sedang dimuat atau gagal. Isinya yang nanti ditulis ke file. */
    val laporan: Laporan? = null,
    val error: String? = null,
    val isMengekspor: Boolean = false,
    /** null = belum dimuat. */
    val files: List<FileLaporan>? = null,
    val errorFile: String? = null,
    val pesan: PesanLaporan? = null,
)

class ReportViewModel(
    private val repository: ReportRepository,
    private val store: LocalReportStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    private var laporanJob: Job? = null

    init {
        muatLaporan()
    }

    /** Daftar file ikut dimuat ulang karena bisa berubah selama layar tidak tampil. */
    fun onTampil() = muatUlangFile()

    fun pilihTab(tab: TabLaporan) = _uiState.update { it.copy(tab = tab) }

    fun pilihJenis(jenis: JenisLaporan) = ubahPilihan { it.copy(jenis = jenis) }

    fun pilihPeriode(periode: PeriodeCepat) = ubahPilihan { it.copy(periode = periode) }

    fun pilihRentang(dari: LocalDate, sampai: LocalDate) =
        ubahPilihan { it.copy(periode = null, kustom = Rentang(dari, sampai)) }

    fun pilihJenisMatch(jenis: JenisMatch?) = ubahPilihan { it.copy(jenisMatch = jenis) }

    private fun ubahPilihan(ubah: (ReportUiState) -> ReportUiState) {
        _uiState.update(ubah)
        muatLaporan()
    }

    fun muatLaporan() {
        laporanJob?.cancel()
        val state = _uiState.updateAndGet { it.copy(laporan = null, error = null) }
        val rentang = state.periode?.rentang(hariIniWib()) ?: state.kustom ?: return
        if (rentang.jumlahHari > MAKS_HARI_LAPORAN) {
            _uiState.update { it.copy(error = MSG_TERLALU_PANJANG) }
            return
        }
        laporanJob = viewModelScope.launch {
            val result =
                repository.ambil(state.jenis, rentang.dari, rentang.sampai, state.jenisMatch)
            _uiState.update {
                when (result) {
                    is Resource.Success -> it.copy(laporan = result.data)
                    is Resource.Error -> it.copy(error = result.message)
                }
            }
        }
    }

    fun ekspor() {
        val laporan = _uiState.value.laporan ?: return
        if (_uiState.value.isMengekspor) return
        _uiState.update { it.copy(isMengekspor = true) }
        viewModelScope.launch {
            val pesan = when (val result = store.simpan(laporan)) {
                is Resource.Success ->
                    PesanLaporan("Laporan disimpan: ${result.data.nama}", result.data.nama)
                is Resource.Error -> PesanLaporan(result.message)
            }
            _uiState.update { it.copy(isMengekspor = false, pesan = pesan) }
            muatFile()
        }
    }

    fun hapus(nama: String) {
        viewModelScope.launch {
            val result = store.hapus(nama)
            val teks = if (result is Resource.Success) {
                "File laporan dihapus"
            } else {
                result.pesanAksi()
            }
            _uiState.update { it.copy(pesan = teks?.let(::PesanLaporan)) }
            muatFile()
        }
    }

    fun muatUlangFile() {
        viewModelScope.launch { muatFile() }
    }

    private suspend fun muatFile() {
        val result = store.daftar()
        _uiState.update {
            when (result) {
                is Resource.Success -> it.copy(files = result.data, errorFile = null)
                is Resource.Error -> it.copy(files = null, errorFile = result.message)
            }
        }
    }

    fun onGagalBagikan() =
        _uiState.update { it.copy(pesan = PesanLaporan("File laporan tidak bisa dibagikan")) }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        const val MSG_TERLALU_PANJANG = "Rentang tanggal maksimal $MAKS_HARI_LAPORAN hari"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ReportViewModel(appContainer.reportRepository, appContainer.localReportStore)
            }
        }
    }
}
