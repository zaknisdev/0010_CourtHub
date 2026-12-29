package com.zaknis.courthub.ui.screen.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.local.LocalReportStore
import com.zaknis.courthub.data.model.NamaLaporan
import com.zaknis.courthub.data.model.TabelLaporan
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ReportViewerUiState(
    val namaFile: String,
    val judul: String,
    val tabel: TabelLaporan? = null,
    val error: String? = null,
)

/** Hanya membaca file di perangkat, tanpa jaringan sama sekali. */
class ReportViewerViewModel(
    private val store: LocalReportStore,
    private val namaFile: String,
) : ViewModel() {

    private val awal = ReportViewerUiState(
        namaFile = namaFile,
        judul = NamaLaporan.baca(namaFile)?.jenis?.label ?: "Laporan",
    )
    private val _uiState = MutableStateFlow(awal)
    val uiState: StateFlow<ReportViewerUiState> = _uiState.asStateFlow()

    init {
        muat()
    }

    fun muat() {
        _uiState.value = awal
        viewModelScope.launch {
            _uiState.value = when (val result = store.baca(namaFile)) {
                is Resource.Success -> awal.copy(tabel = result.data)
                is Resource.Error -> awal.copy(error = result.message)
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ReportViewerViewModel(
                    store = appContainer.localReportStore,
                    namaFile = checkNotNull(createSavedStateHandle()[Route.ReportViewer.ARG_NAMA]),
                )
            }
        }
    }
}
