package com.zaknis.courthub.ui.screen.profil

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.remote.dto.UserDto
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.FormColumn
import com.zaknis.courthub.ui.component.FormTextField
import com.zaknis.courthub.ui.component.FotoEditor
import com.zaknis.courthub.ui.component.InfoRow
import com.zaknis.courthub.ui.component.KartuPutih
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.RoleBadge
import com.zaknis.courthub.ui.component.StatusBadge
import com.zaknis.courthub.ui.screen.member.labelPosisi

@Composable
fun ProfilScreen(
    onBack: () -> Unit,
    onGantiPassword: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: ProfilViewModel = viewModel(factory = ProfilViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }
    // Keluar di tengah proses membuat data di Beranda tidak ikut diperbarui.
    BackHandler(enabled = state.isSibuk) {}

    Scaffold(
        topBar = {
            BackTopBar(
                stringResource(R.string.umum_profil),
                onBack = { if (!state.isSibuk) onBack() },
            )
        },
    ) { innerPadding ->
        val user = state.user
        val loadError = state.loadError
        val fullSize = Modifier.fillMaxSize().padding(innerPadding)
        when {
            user != null -> FormColumn(innerPadding) {
                Header(user, state, viewModel)
                DataDariPengurus(user)
                DataKontak(state, viewModel)
                OutlinedButton(
                    onClick = onGantiPassword,
                    enabled = !state.isSibuk,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.umum_ganti_password)) }
            }
            loadError != null -> ErrorState(loadError, viewModel::muat, fullSize)
            else -> LoadingState(fullSize)
        }
    }
}

@Composable
private fun Header(user: UserDto, state: ProfilUiState, viewModel: ProfilViewModel) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FotoEditor(
            nama = user.nama,
            fotoUrl = user.fotoUrl,
            isProcessing = state.isFotoDiproses,
            enabled = !state.isSaving,
            onPilih = viewModel::gantiFoto,
            onHapus = viewModel::hapusFoto,
        )
        Text(
            user.nama,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        user.nim?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoleBadge(user.role)
            StatusBadge(user.status)
        }
    }
}

@Composable
private fun DataDariPengurus(user: UserDto) {
    Column {
        KartuPutih {
            InfoRow(stringResource(R.string.umum_email), user.email)
            InfoRow(stringResource(R.string.umum_angkatan), user.angkatan?.toString())
            InfoRow(stringResource(R.string.umum_posisi), user.posisi?.let(::labelPosisi))
            InfoRow(stringResource(R.string.umum_nomor_punggung), user.nomorPunggung?.toString())
        }
        Text(
            stringResource(R.string.profil_data_di_atas_diatur_pengurus),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun DataKontak(state: ProfilUiState, viewModel: ProfilViewModel) {
    val errors = state.fieldErrors
    FormTextField(
        value = state.noHp,
        onValueChange = viewModel::onNoHpChange,
        label = stringResource(R.string.umum_no_hp),
        error = errors[ProfilField.NO_HP],
        enabled = !state.isSaving,
        keyboardType = KeyboardType.Phone,
    )
    FormTextField(
        value = state.tinggi,
        onValueChange = viewModel::onTinggiChange,
        label = stringResource(R.string.profil_tinggi_badan_cm),
        error = errors[ProfilField.TINGGI],
        enabled = !state.isSaving,
        keyboardType = KeyboardType.Number,
        imeAction = ImeAction.Done,
    )
    LoadingButton(
        stringResource(R.string.umum_simpan),
        isLoading = state.isSaving,
        enabled = state.bisaSimpan,
        onClick = viewModel::simpan,
    )
}
