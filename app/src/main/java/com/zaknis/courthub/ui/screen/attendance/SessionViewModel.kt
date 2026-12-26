package com.zaknis.courthub.ui.screen.attendance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.DetailSesi
import com.zaknis.courthub.data.model.OrangPresensi
import com.zaknis.courthub.data.model.Presensi
import com.zaknis.courthub.data.model.RingkasanPresensi
import com.zaknis.courthub.data.model.StatusPresensi
import com.zaknis.courthub.data.repository.AttendanceRepository
import com.zaknis.courthub.data.repository.ambil
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val JEDA_PERBARUI_MS = 10_000L

/** Anggota yang statusnya sedang diubah. [presensi] null = belum presensi, dicatat manual. */
data class TargetKoreksi(
    val orang: OrangPresensi,
    val presensi: Presensi?,
    val isMengirim: Boolean = false,
    val error: String? = null,
)

data class SessionUiState(
    val detail: DetailSesi? = null,
    val error: String? = null,
    /** Data yang tampil sudah lama karena pembaruan otomatis terakhir gagal. */
    val gagalPerbarui: Boolean = false,
    val koreksi: TargetKoreksi? = null,
    val isMenutup: Boolean = false,
    /** Ringkasan dari server setelah sesi ditutup. */
    val hasilTutup: RingkasanPresensi? = null,
    val pesan: String? = null,
)

class SessionViewModel(
    private val repository: AttendanceRepository,
    private val id: Int,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SessionUiState())
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    /** Bertambah setiap ada aksi, supaya data yang diminta sebelum aksi itu dibuang. */
    private var versi = 0

    /** Memuat ulang berkala selama sesi terbuka. Dibatalkan pemanggil saat layar tidak tampil. */
    suspend fun pantau() {
        while (true) {
            ambil()
            if (_uiState.value.detail?.sesi?.isTerbuka == false) return
            delay(JEDA_PERBARUI_MS)
        }
    }

    fun cobaLagi() {
        _uiState.update { it.copy(error = null) }
        viewModelScope.launch { ambil() }
    }

    private suspend fun ambil() {
        val versiAwal = versi
        val result = repository.detailSesi(id)
        if (versi != versiAwal) return
        _uiState.update {
            when {
                result is Resource.Success ->
                    it.copy(detail = result.data, error = null, gagalPerbarui = false)
                result is Resource.Error && (it.detail == null || result.code == 404) ->
                    it.copy(detail = null, error = result.message)
                else -> it.copy(gagalPerbarui = true)
            }
        }
    }

    // --- Koreksi dan catat manual ---

    fun bukaKoreksi(orang: OrangPresensi, presensi: Presensi?) =
        _uiState.update { it.copy(koreksi = TargetKoreksi(orang, presensi)) }

    /** Permintaan yang sudah terkirim tetap berjalan, hasilnya tampil sebagai Snackbar. */
    fun tutupKoreksi() = _uiState.update { it.copy(koreksi = null) }

    fun simpanKoreksi(status: StatusPresensi, alasan: String?) {
        val target = _uiState.value.koreksi ?: return
        if (target.isMengirim) return
        val dikirim = target.copy(isMengirim = true, error = null)
        _uiState.update { it.copy(koreksi = dikirim) }
        viewModelScope.launch {
            val result = if (target.presensi == null) {
                repository.catatManual(id, target.orang.userId, status, alasan)
            } else {
                repository.koreksi(target.presensi.id, status, alasan)
            }
            versi++
            _uiState.update {
                when {
                    // Sheet sudah ditutup atau dibuka untuk anggota lain.
                    it.koreksi != dikirim -> it.copy(pesan = result.pesanAksi())
                    result is Resource.Error ->
                        it.copy(koreksi = target.copy(error = result.message))
                    else -> it.copy(koreksi = null, pesan = result.pesanAksi())
                }
            }
            ambil()
        }
    }

    // --- Tutup sesi ---

    fun tutupSesi() {
        if (_uiState.value.isMenutup) return
        _uiState.update { it.copy(isMenutup = true) }
        viewModelScope.launch {
            val result = repository.tutupSesi(id)
            versi++
            _uiState.update {
                when (result) {
                    is Resource.Success -> it.copy(hasilTutup = result.data)
                    is Resource.Error -> it.copy(pesan = result.pesanAksi())
                }
            }
            ambil()
            _uiState.update { it.copy(isMenutup = false) }
        }
    }

    fun onHasilTutupDilihat() = _uiState.update { it.copy(hasilTutup = null) }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                SessionViewModel(
                    repository = appContainer.attendanceRepository,
                    id = checkNotNull(handle[Route.AttendanceSession.ARG_ID]),
                )
            }
        }
    }
}
