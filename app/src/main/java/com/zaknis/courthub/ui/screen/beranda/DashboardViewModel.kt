package com.zaknis.courthub.ui.screen.beranda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.DashboardAnggota
import com.zaknis.courthub.data.model.DashboardPengurus
import com.zaknis.courthub.data.repository.AttendanceRepository
import com.zaknis.courthub.data.repository.DashboardRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BukaSesiUiState(
    val isMembuka: Boolean = false,
    /** Terisi saat layar sesi presensi harus dibuka. */
    val idSesi: Int? = null,
    val pesan: String? = null,
)

class DashboardPengurusViewModel(
    repository: DashboardRepository,
    private val attendanceRepository: AttendanceRepository,
) : ViewModel() {

    private val pemuat = PemuatDashboard(viewModelScope, repository::pengurus)
    val dashboard: StateFlow<DashboardState<DashboardPengurus>> = pemuat.state

    private val _bukaSesi = MutableStateFlow(BukaSesiUiState())
    val bukaSesi: StateFlow<BukaSesiUiState> = _bukaSesi.asStateFlow()

    fun muat(pemuatan: Pemuatan) = pemuat.muat(pemuatan)

    fun bukaSesi(scheduleId: Int) {
        if (_bukaSesi.value.isMembuka) return
        _bukaSesi.update { it.copy(isMembuka = true) }
        viewModelScope.launch {
            when (val result = attendanceRepository.bukaSesi(scheduleId)) {
                is Resource.Success -> _bukaSesi.update { it.copy(idSesi = result.data) }
                is Resource.Error -> {
                    _bukaSesi.update { it.copy(pesan = result.pesanAksi()) }
                    // Mis. sesinya sudah dibuka Pengurus lain, jadi kartunya harus diperbarui.
                    if (result.code != null) muat(Pemuatan.DIAM)
                }
            }
            _bukaSesi.update { it.copy(isMembuka = false) }
        }
    }

    fun onSesiDibuka() = _bukaSesi.update { it.copy(idSesi = null) }

    fun onPesanTampil() = _bukaSesi.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DashboardPengurusViewModel(
                    appContainer.dashboardRepository,
                    appContainer.attendanceRepository,
                )
            }
        }
    }
}

class DashboardAnggotaViewModel(repository: DashboardRepository) : ViewModel() {

    private val pemuat = PemuatDashboard(viewModelScope, repository::anggota)
    val dashboard: StateFlow<DashboardState<DashboardAnggota>> = pemuat.state

    fun muat(pemuatan: Pemuatan) = pemuat.muat(pemuatan)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { DashboardAnggotaViewModel(appContainer.dashboardRepository) }
        }
    }
}
