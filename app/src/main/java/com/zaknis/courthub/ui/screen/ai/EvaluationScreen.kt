package com.zaknis.courthub.ui.screen.ai

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.ScopeAnalisis
import com.zaknis.courthub.data.model.TipeAnalisis
import com.zaknis.courthub.data.repository.AiRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route

class EvaluationViewModel(repository: AiRepository, userId: Int) : ViewModel() {

    val pemuat = PemuatAnalisis(
        scope = viewModelScope,
        repository = repository,
        ambilTerakhir = {
            repository.terakhir(TipeAnalisis.EVALUASI, ScopeAnalisis.PEMAIN, userId = userId)
        },
        buat = { paksa -> repository.evaluate(userId, paksa) },
    )

    init {
        pemuat.muat()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                EvaluationViewModel(
                    repository = appContainer.aiRepository,
                    userId = checkNotNull(handle[Route.AiEvaluation.ARG_USER_ID]),
                )
            }
        }
    }
}

/** @param isSaya evaluasi milik user yang login. */
@Composable
fun EvaluationScreen(
    isSaya: Boolean,
    onLatihan: () -> Unit,
    onBack: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: EvaluationViewModel = viewModel(factory = EvaluationViewModel.Factory),
) = LayarAnalisis(
    judul = if (isSaya) "Evaluasi AI Saya" else "Evaluasi Pemain",
    nama = "Evaluasi",
    pesanKosong = "Belum ada evaluasi. AI akan menilai performa dari maksimal 10 pertandingan " +
        "terakhir.",
    pemuat = viewModel.pemuat,
    onBack = onBack,
    onPesan = onPesan,
    bawah = {
        OutlinedButton(onClick = onLatihan, modifier = Modifier.fillMaxWidth()) {
            Text(if (isSaya) "Rekomendasi Latihan Saya" else "Rekomendasi Latihan Pemain")
        }
    },
)
