package com.zaknis.courthub.ui.screen.member

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.remote.dto.POSISI_BASKET
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorBanner
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.FormColumn
import com.zaknis.courthub.ui.component.FormTextField
import com.zaknis.courthub.ui.component.LabelIsian
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.warnaIsian

@Composable
fun MemberFormScreen(
    onBack: () -> Unit,
    onSelesai: (pesan: String) -> Unit,
    viewModel: MemberFormViewModel = viewModel(factory = MemberFormViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.pesanSelesai) { state.pesanSelesai?.let(onSelesai) }
    // Keluar saat menyimpan bisa membuat password sementara anggota baru tidak pernah terlihat.
    BackHandler(enabled = state.isSaving) {}

    Scaffold(
        topBar = {
            BackTopBar(
                title = stringResource(
                    if (state.isUbah) {
                        R.string.anggota_ubah_anggota
                    } else {
                        R.string.anggota_tambah_anggota
                    },
                ),
                onBack = { if (!state.isSaving) onBack() },
            )
        },
    ) { innerPadding ->
        val loadError = state.loadError
        val fullSize = Modifier.fillMaxSize().padding(innerPadding)
        when {
            state.isLoading -> LoadingState(fullSize)
            loadError != null -> ErrorState(loadError, viewModel::muat, fullSize)
            else -> FormColumn(innerPadding) { MemberFields(state, viewModel) }
        }
    }

    state.passwordSementara?.let {
        TempPasswordDialog(password = it, onClose = viewModel::onPasswordDialogDitutup)
    }
}

@Composable
private fun MemberFields(state: MemberFormUiState, viewModel: MemberFormViewModel) {
    val input = state.input
    val errors = state.fieldErrors
    val enabled = !state.isSaving

    state.error?.let { ErrorBanner(it) }
    FormTextField(
        value = input.nama,
        onValueChange = viewModel::onNamaChange,
        label = stringResource(R.string.umum_nama),
        capitalization = KeyboardCapitalization.Words,
        error = errors[MemberField.NAMA],
        enabled = enabled,
    )
    FormTextField(
        value = input.nim,
        onValueChange = viewModel::onNimChange,
        label = stringResource(R.string.umum_nim),
        error = errors[MemberField.NIM],
        enabled = enabled,
        keyboardType = KeyboardType.Number,
    )
    FormTextField(
        value = input.email,
        onValueChange = viewModel::onEmailChange,
        label = stringResource(R.string.umum_email),
        error = errors[MemberField.EMAIL],
        enabled = enabled,
        keyboardType = KeyboardType.Email,
    )
    FormTextField(
        value = input.noHp,
        onValueChange = viewModel::onNoHpChange,
        label = stringResource(R.string.umum_no_hp),
        error = errors[MemberField.NO_HP],
        enabled = enabled,
        keyboardType = KeyboardType.Phone,
    )
    FormTextField(
        value = input.angkatan,
        onValueChange = viewModel::onAngkatanChange,
        label = stringResource(R.string.umum_angkatan),
        error = errors[MemberField.ANGKATAN],
        enabled = enabled,
        keyboardType = KeyboardType.Number,
    )
    PosisiDropdown(
        value = input.posisi,
        onSelect = viewModel::onPosisiChange,
        error = errors[MemberField.POSISI],
        enabled = enabled,
    )
    FormTextField(
        value = input.nomorPunggung,
        onValueChange = viewModel::onNomorPunggungChange,
        label = stringResource(R.string.anggota_nomor_punggung_opsional),
        error = errors[MemberField.NOMOR_PUNGGUNG],
        enabled = enabled,
        keyboardType = KeyboardType.Number,
    )
    FormTextField(
        value = input.tinggi,
        onValueChange = viewModel::onTinggiChange,
        label = stringResource(R.string.anggota_tinggi_dalam_cm_opsional),
        error = errors[MemberField.TINGGI],
        enabled = enabled,
        keyboardType = KeyboardType.Number,
        imeAction = ImeAction.Done,
    )
    LoadingButton(
        stringResource(R.string.umum_simpan),
        isLoading = state.isSaving,
        onClick = viewModel::simpan,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PosisiDropdown(
    value: String,
    onSelect: (String) -> Unit,
    error: String?,
    enabled: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it },
    ) {
        OutlinedTextField(
            value = if (value.isEmpty()) "" else labelPosisi(value),
            onValueChange = {},
            readOnly = true,
            label = { LabelIsian(stringResource(R.string.anggota_posisi_opsional)) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            enabled = enabled,
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = warnaIsian(),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (listOf("") + POSISI_BASKET.keys).forEach { posisi ->
                DropdownMenuItem(
                    text = {
                        Text(
                            if (posisi.isEmpty()) {
                                stringResource(R.string.anggota_belum_ditentukan)
                            } else {
                                labelPosisi(posisi)
                            },
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(posisi)
                    },
                )
            }
        }
    }
}
