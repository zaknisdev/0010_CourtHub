package com.zaknis.courthub.ui.screen.attendance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.HasilScan
import com.zaknis.courthub.data.repository.AttendanceRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KirimKodeUiState(
    val isMengirim: Boolean = false,
    val error: String? = null,
    val hasil: HasilScan? = null,
)

/** Mengirim kode presensi, baik dari QR maupun yang diketik. */
class KirimKodeViewModel(private val repository: AttendanceRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(KirimKodeUiState())
    val uiState: StateFlow<KirimKodeUiState> = _uiState.asStateFlow()

    /** Diabaikan kalau masih ada yang dikirim, karena kamera membaca QR yang sama berkali-kali. */
    fun kirim(kode: String) {
        if (_uiState.value.isMengirim) return
        _uiState.value = KirimKodeUiState(isMengirim = true)
        viewModelScope.launch {
            _uiState.value = when (val result = repository.scan(kode)) {
                is Resource.Success -> KirimKodeUiState(hasil = result.data)
                is Resource.Error -> KirimKodeUiState(error = result.message)
            }
        }
    }

    /** Dipanggil setelah hasil atau error dilihat. */
    fun reset() = _uiState.update { if (it.isMengirim) it else KirimKodeUiState() }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { KirimKodeViewModel(appContainer.attendanceRepository) }
        }
    }
}
