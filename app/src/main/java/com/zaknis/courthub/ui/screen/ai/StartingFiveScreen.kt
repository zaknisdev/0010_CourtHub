package com.zaknis.courthub.ui.screen.ai

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.ScopeAnalisis
import com.zaknis.courthub.data.model.TipeAnalisis
import com.zaknis.courthub.data.repository.AiRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route

class StartingFiveViewModel(repository: AiRepository, matchId: Int) : ViewModel() {

    val pemuat = PemuatAnalisis(
        scope = viewModelScope,
        repository = repository,
        ambilTerakhir = {
            repository.terakhir(TipeAnalisis.STARTING5, ScopeAnalisis.TIM, matchId = matchId)
        },
        buat = { paksa -> repository.startingFive(matchId, paksa) },
    )

    init {
        pemuat.muat()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                StartingFiveViewModel(
                    repository = appContainer.aiRepository,
                    matchId = checkNotNull(handle[Route.AiStartingFive.ARG_MATCH_ID]),
                )
            }
        }
    }
}

@Composable
fun StartingFiveScreen(
    onBack: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: StartingFiveViewModel = viewModel(factory = StartingFiveViewModel.Factory),
) = LayarAnalisis(
    judul = stringResource(R.string.ai_saran_starting_five),
    nama = stringResource(R.string.ai_saran),
    pesanKosong = stringResource(R.string.ai_belum_ada_saran_ai_akan),
    pemuat = viewModel.pemuat,
    onBack = onBack,
    onPesan = onPesan,
)
