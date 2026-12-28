package com.zaknis.courthub.ui.screen.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.ScopeAnalisis
import com.zaknis.courthub.ui.component.PickerField
import com.zaknis.courthub.ui.component.SelectChip

@Composable
fun TrainingScreen(
    onBack: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: TrainingViewModel = viewModel(factory = TrainingViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val analisis by viewModel.pemuat.state.collectAsStateWithLifecycle()
    var showPemain by rememberSaveable { mutableStateOf(false) }

    LayarAnalisis(
        judul = "Rekomendasi Latihan",
        nama = "Program",
        pesanKosong = if (state.siap) {
            "Belum ada program. AI akan menyusunnya dari statistik dan kehadiran."
        } else {
            "Pilih pemain untuk melihat atau membuat program latihannya."
        },
        pemuat = viewModel.pemuat,
        onBack = onBack,
        onPesan = onPesan,
        bisaDibuat = state.siap,
        atas = {
            if (state.isPengurus) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ScopeAnalisis.TIM, ScopeAnalisis.PEMAIN).forEach {
                        SelectChip(it.label, it == state.scope) { viewModel.pilihScope(it) }
                    }
                }
                if (state.scope == ScopeAnalisis.PEMAIN) {
                    PickerField(
                        // Pemain yang sudah nonaktif tidak ada di daftar pilihan.
                        value = state.terpilih?.nama ?: analisis.hasil?.target?.nama.orEmpty(),
                        label = "Pemain",
                        icon = R.drawable.ic_arrow_drop_down,
                        error = null,
                        enabled = !analisis.isMembuat,
                        onClick = { showPemain = true },
                    )
                }
            }
        },
    )

    if (showPemain) {
        PilihPemainDialog(
            pilihan = state.pemain,
            onCobaLagi = viewModel::muatPemain,
            onPilih = {
                showPemain = false
                viewModel.pilihPemain(it)
            },
            onDismiss = { showPemain = false },
        )
    }
}
