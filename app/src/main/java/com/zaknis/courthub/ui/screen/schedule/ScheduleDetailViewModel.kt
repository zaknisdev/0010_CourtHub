package com.zaknis.courthub.ui.screen.schedule

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.data.repository.AttendanceRepository
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.ScheduleRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.hariIniWib
import com.zaknis.courthub.util.pesanAksi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScheduleDetailUiState(
    val jadwal: Schedule? = null,
    val isPengurus: Boolean = false,
    val error: String? = null,
    val isProcessing: Boolean = false,
    val pesan: String? = null,
    /** Terisi pesan dari server setelah jadwal dihapus dan layar boleh ditutup. */
    val pesanDihapus: String? = null,
    /** Terisi saat layar sesi presensi harus dibuka. */
    val idSesi: Int? = null,
) {
    /** Jadwal yang dibatalkan tidak bisa diubah atau dibatalkan lagi. */
    val bisaDiubah: Boolean get() = isPengurus && jadwal?.isDibatalkan == false

    /** Jadwal dengan sesi presensi harus tetap ada supaya riwayat presensinya tidak hilang. */
    val bisaDihapus: Boolean get() = isPengurus && jadwal?.punyaSesiPresensi == false

    val bisaBukaSesi: Boolean
        get() = bisaDiubah && bisaDihapus && jadwal?.tanggal == hariIniWib()

    val bisaLihatSesi: Boolean get() = isPengurus && jadwal?.punyaSesiPresensi == true
}

class ScheduleDetailViewModel(
    private val repository: ScheduleRepository,
    private val attendanceRepository: AttendanceRepository,
    authRepository: AuthRepository,
    private val id: Int,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleDetailUiState())
    val uiState: StateFlow<ScheduleDetailUiState> = _uiState.asStateFlow()

    private var muatJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { user ->
                _uiState.update { it.copy(isPengurus = user?.role == Role.PENGURUS) }
            }
        }
    }

    /** Dipanggil setiap layar tampil, termasuk saat kembali dari form. */
    fun muat() {
        muatJob?.cancel()
        _uiState.update { it.copy(error = null) }
        muatJob = viewModelScope.launch { ambil() }
    }

    private suspend fun ambil() {
        val result = repository.detail(id)
        _uiState.update {
            when (result) {
                is Resource.Success -> it.copy(jadwal = result.data)
                // 404: jadwal sudah dihapus Pengurus lain, data lama tidak boleh tampil lagi.
                is Resource.Error -> if (it.jadwal == null || result.code == 404) {
                    it.copy(jadwal = null, error = result.message)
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

    fun bukaSesi() = keSesi { attendanceRepository.bukaSesi(it.id) }

    fun lihatSesi() = keSesi { attendanceRepository.cariIdSesi(it) }

    private fun keSesi(cariId: suspend (Schedule) -> Resource<Int>) {
        val state = _uiState.value
        if (state.isProcessing || state.jadwal == null) return
        muatJob?.cancel()
        _uiState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            when (val result = cariId(state.jadwal)) {
                is Resource.Success -> _uiState.update { it.copy(idSesi = result.data) }
                is Resource.Error -> {
                    _uiState.update { it.copy(pesan = result.pesanAksi()) }
                    // Mis. sesinya sudah dibuka Pengurus lain, jadi tombolnya harus berganti.
                    if (result.code != null) ambil()
                }
            }
            _uiState.update { it.copy(isProcessing = false) }
        }
    }

    fun onSesiDibuka() = _uiState.update { it.copy(idSesi = null) }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                ScheduleDetailViewModel(
                    repository = appContainer.scheduleRepository,
                    attendanceRepository = appContainer.attendanceRepository,
                    authRepository = appContainer.authRepository,
                    id = checkNotNull(handle[Route.ScheduleDetail.ARG_ID]),
                )
            }
        }
    }
}
