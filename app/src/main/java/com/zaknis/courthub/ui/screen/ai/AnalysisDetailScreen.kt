package com.zaknis.courthub.ui.screen.ai

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.Analysis
import com.zaknis.courthub.data.model.TipeAnalisis
import com.zaknis.courthub.data.repository.AiRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.ai.AiLabelBanner
import com.zaknis.courthub.ui.component.ai.AiMetaRow
import com.zaknis.courthub.ui.component.ai.HasilView
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AnalysisDetailUiState(val analisis: Analysis? = null, val error: String? = null)

class AnalysisDetailViewModel(
    private val repository: AiRepository,
    private val id: Int,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalysisDetailUiState())
    val uiState: StateFlow<AnalysisDetailUiState> = _uiState.asStateFlow()

    init {
        muat()
    }

    fun muat() {
        _uiState.value = AnalysisDetailUiState()
        viewModelScope.launch {
            _uiState.value = when (val result = repository.detail(id)) {
                is Resource.Success -> AnalysisDetailUiState(result.data)
                is Resource.Error -> AnalysisDetailUiState(error = result.message)
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                AnalysisDetailViewModel(
                    repository = appContainer.aiRepository,
                    id = checkNotNull(handle[Route.AiAnalysis.ARG_ID]),
                )
            }
        }
    }
}

/** Satu hasil dari riwayat, hanya untuk dibaca. */
@Composable
fun AnalysisDetailScreen(
    onBack: () -> Unit,
    viewModel: AnalysisDetailViewModel = viewModel(factory = AnalysisDetailViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val analisis = state.analisis
    val error = state.error
    Scaffold(
        topBar = {
            BackTopBar(
                when (analisis?.tipe) {
                    TipeAnalisis.EVALUASI -> stringResource(R.string.ai_evaluasi_pemain)
                    TipeAnalisis.LATIHAN -> stringResource(R.string.ai_rekomendasi_latihan)
                    TipeAnalisis.STARTING5 -> stringResource(R.string.ai_saran_starting_five)
                    null -> stringResource(R.string.ai_hasil_analisis)
                },
                onBack,
            )
        },
    ) { innerPadding ->
        val isi = Modifier.fillMaxSize().padding(innerPadding)
        when {
            analisis != null -> Column(isi) {
                AiLabelBanner(analisis.label)
                KolomAnalisis {
                    AiMetaRow(analisis, kuota = null)
                    HasilView(analisis)
                }
            }
            error != null -> ErrorState(error, viewModel::muat, isi)
            else -> LoadingState(isi)
        }
    }
}
