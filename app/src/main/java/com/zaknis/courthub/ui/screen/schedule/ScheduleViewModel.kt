package com.zaknis.courthub.ui.screen.schedule

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.R
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.ScheduleRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val DEBOUNCE_CARI_MS = 400L

enum class ScheduleMode(@StringRes val label: Int) {
    DAFTAR(R.string.jadwal_daftar),
    KALENDER(R.string.jadwal_kalender),
}

data class ScheduleFilter(
    val q: String = "",
    /** null = semua status. */
    val status: String? = null,
    val dari: LocalDate? = null,
    val sampai: LocalDate? = null,
) {
    val isAktif: Boolean get() = q.isNotBlank() || status != null || dari != null || sampai != null
}

data class KalenderUiState(
    val bulan: YearMonth = YearMonth.now(),
    val tanggal: LocalDate = LocalDate.now(),
    /** Semua jadwal di [bulan], null = belum berhasil dimuat. */
    val items: List<Schedule>? = null,
    val pemuatan: Pemuatan? = Pemuatan.AWAL,
    val error: String? = null,
)

data class ScheduleUiState(
    val mode: ScheduleMode = ScheduleMode.DAFTAR,
    val isPengurus: Boolean = false,
    val filter: ScheduleFilter = ScheduleFilter(),
    val items: List<Schedule> = emptyList(),
    /** null = tidak sedang memuat. */
    val pemuatan: Pemuatan? = Pemuatan.AWAL,
    val adaHalamanBerikutnya: Boolean = false,
    val error: String? = null,
    val errorHalamanBerikutnya: String? = null,
    val kalender: KalenderUiState = KalenderUiState(),
    val pesan: String? = null,
)

class ScheduleViewModel(
    private val repository: ScheduleRepository,
    authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    private var muatJob: Job? = null
    private var cariJob: Job? = null
    private var kalenderJob: Job? = null

    /** Halaman terakhir yang sudah dimuat, 0 = belum ada. */
    private var halaman = 0

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { user ->
                _uiState.update { it.copy(isPengurus = user?.role == Role.PENGURUS) }
            }
        }
    }

    /** Dipanggil setiap layar tampil, termasuk saat kembali dari detail atau form. */
    fun onTampil() = muatMode(Pemuatan.DIAM)

    fun segarkan() = muatMode(Pemuatan.SEGARKAN)

    fun cobaLagi() = muatMode(Pemuatan.AWAL)

    /** Isi mode yang dibuka selalu diperbarui, karena bisa sudah usang selama tidak tampil. */
    fun pilihMode(mode: ScheduleMode) {
        if (mode == _uiState.value.mode) return
        _uiState.update { it.copy(mode = mode) }
        muatMode(Pemuatan.DIAM)
    }

    private fun muatMode(pemuatan: Pemuatan) = when (_uiState.value.mode) {
        ScheduleMode.DAFTAR -> muat(pemuatan)
        ScheduleMode.KALENDER -> muatKalender(pemuatan)
    }

    // --- Daftar ---

    fun cari(q: String) {
        _uiState.update { it.copy(filter = it.filter.copy(q = q.take(100))) }
        cariJob?.cancel()
        cariJob = viewModelScope.launch {
            delay(DEBOUNCE_CARI_MS)
            muat(Pemuatan.AWAL)
        }
    }

    fun pilihStatus(status: String?) = ubahFilter { it.copy(status = status) }

    fun pilihRentang(dari: LocalDate, sampai: LocalDate) =
        ubahFilter { it.copy(dari = dari, sampai = sampai) }

    fun resetFilter() = ubahFilter { ScheduleFilter() }

    private fun ubahFilter(change: (ScheduleFilter) -> ScheduleFilter) {
        _uiState.update { it.copy(filter = change(it.filter)) }
        muat(Pemuatan.AWAL)
    }

    fun muatHalamanBerikutnya() {
        val state = _uiState.value
        // Selama debounce, filter di state belum sama dengan filter milik daftar yang tampil.
        if (state.pemuatan != null || !state.adaHalamanBerikutnya || cariJob?.isActive == true) return
        muat(Pemuatan.HALAMAN_BERIKUTNYA)
    }

    private fun muat(diminta: Pemuatan) {
        val pemuatan = if (halaman == 0) Pemuatan.AWAL else diminta
        cariJob?.cancel()
        muatJob?.cancel()
        if (pemuatan == Pemuatan.AWAL) halaman = 0
        _uiState.update {
            it.copy(
                pemuatan = pemuatan,
                items = if (pemuatan == Pemuatan.AWAL) emptyList() else it.items,
                error = null,
                errorHalamanBerikutnya = null,
            )
        }
        muatJob = viewModelScope.launch {
            when (pemuatan) {
                Pemuatan.AWAL, Pemuatan.SEGARKAN -> ambil(1..1, pemuatan)
                Pemuatan.DIAM -> ambil(1..halaman, pemuatan)
                Pemuatan.HALAMAN_BERIKUTNYA -> ambil(halaman + 1..halaman + 1, pemuatan)
            }
        }
    }

    private suspend fun ambil(pages: IntRange, pemuatan: Pemuatan) {
        val (filter, sebelumnya) = _uiState.value.let { it.filter to it.items }
        val berikutnya = pemuatan == Pemuatan.HALAMAN_BERIKUTNYA
        var items = if (berikutnya) sebelumnya else emptyList()
        var terakhir = pages.first
        var totalPages = 1
        for (page in pages) {
            val result =
                repository.list(page, filter.q, filter.status, filter.dari, filter.sampai)
            when (result) {
                is Resource.Success -> {
                    // Jadwal bisa muncul dua kali kalau urutannya bergeser di antara dua halaman.
                    items = (items + result.data.items).distinctBy { it.id }
                    terakhir = page
                    totalPages = result.data.totalPages
                }
                is Resource.Error -> return gagal(result, berikutnya)
            }
            if (page >= totalPages) break
        }
        halaman = terakhir
        _uiState.update {
            it.copy(
                pemuatan = null,
                items = items,
                adaHalamanBerikutnya = terakhir < totalPages,
            )
        }
    }

    private fun gagal(result: Resource.Error, berikutnya: Boolean) = _uiState.update {
        when {
            berikutnya -> it.copy(pemuatan = null, errorHalamanBerikutnya = result.message)
            // Data lama tetap ditampilkan, cukup beri tahu kalau gagal diperbarui.
            halaman > 0 -> it.copy(pemuatan = null, pesan = result.pesanAksi())
            else -> it.copy(pemuatan = null, error = result.message)
        }
    }

    // --- Kalender ---

    fun pilihTanggal(tanggal: LocalDate) = ubahKalender { it.copy(tanggal = tanggal) }

    fun bulanSebelumnya() = pilihBulan(_uiState.value.kalender.bulan.minusMonths(1))

    fun bulanBerikutnya() = pilihBulan(_uiState.value.kalender.bulan.plusMonths(1))

    private fun pilihBulan(bulan: YearMonth) {
        val hariIni = LocalDate.now()
        ubahKalender {
            KalenderUiState(
                bulan = bulan,
                tanggal = if (YearMonth.from(hariIni) == bulan) hariIni else bulan.atDay(1),
            )
        }
        muatKalender(Pemuatan.AWAL)
    }

    private fun muatKalender(diminta: Pemuatan) {
        kalenderJob?.cancel()
        ubahKalender {
            it.copy(pemuatan = if (it.items == null) Pemuatan.AWAL else diminta, error = null)
        }
        val bulan = _uiState.value.kalender.bulan
        kalenderJob = viewModelScope.launch {
            val result = repository.bulan(bulan)
            _uiState.update { state ->
                val kalender = state.kalender.copy(pemuatan = null)
                when (result) {
                    is Resource.Success -> state.copy(kalender = kalender.copy(items = result.data))
                    is Resource.Error -> if (kalender.items == null) {
                        state.copy(kalender = kalender.copy(error = result.message))
                    } else {
                        state.copy(kalender = kalender, pesan = result.pesanAksi())
                    }
                }
            }
        }
    }

    private fun ubahKalender(change: (KalenderUiState) -> KalenderUiState) =
        _uiState.update { it.copy(kalender = change(it.kalender)) }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ScheduleViewModel(appContainer.scheduleRepository, appContainer.authRepository)
            }
        }
    }
}
