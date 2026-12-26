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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.data.remote.dto.POSISI_BASKET
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorBanner
import com.zaknis.courthub.ui.component.FormColumn
import com.zaknis.courthub.ui.component.FormTextField
import com.zaknis.courthub.ui.component.LoadingButton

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
                title = if (state.isUbah) "Ubah Anggota" else "Tambah Anggota",
                onBack = { if (!state.isSaving) onBack() },
            )
        },
    ) { innerPadding ->
        val loadError = state.loadError
        val fullSize = Modifier.fillMaxSize().padding(innerPadding)
        when {
            state.isLoading -> LoadingContent(fullSize)
            loadError != null -> MessageContent(
                message = loadError,
                modifier = fullSize,
                actionLabel = "Coba Lagi",
                onAction = viewModel::muat,
            )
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
        label = "Nama",
        error = errors[MemberField.NAMA],
        enabled = enabled,
    )
    FormTextField(
        value = input.nim,
        onValueChange = viewModel::onNimChange,
        label = "NIM",
        error = errors[MemberField.NIM],
        enabled = enabled,
        keyboardType = KeyboardType.Number,
    )
    FormTextField(
        value = input.email,
        onValueChange = viewModel::onEmailChange,
        label = "Email",
        error = errors[MemberField.EMAIL],
        enabled = enabled,
        keyboardType = KeyboardType.Email,
    )
    FormTextField(
        value = input.noHp,
        onValueChange = viewModel::onNoHpChange,
        label = "No HP",
        error = errors[MemberField.NO_HP],
        enabled = enabled,
        keyboardType = KeyboardType.Phone,
    )
    FormTextField(
        value = input.angkatan,
        onValueChange = viewModel::onAngkatanChange,
        label = "Angkatan",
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
        label = "Nomor punggung (opsional)",
        error = errors[MemberField.NOMOR_PUNGGUNG],
        enabled = enabled,
        keyboardType = KeyboardType.Number,
    )
    FormTextField(
        value = input.tinggi,
        onValueChange = viewModel::onTinggiChange,
        label = "Tinggi dalam cm (opsional)",
        error = errors[MemberField.TINGGI],
        enabled = enabled,
        keyboardType = KeyboardType.Number,
        imeAction = ImeAction.Done,
    )
    LoadingButton("Simpan", isLoading = state.isSaving, onClick = viewModel::simpan)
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
            label = { Text("Posisi (opsional)") },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            enabled = enabled,
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (listOf("") + POSISI_BASKET.keys).forEach { posisi ->
                DropdownMenuItem(
                    text = { Text(if (posisi.isEmpty()) "Belum ditentukan" else labelPosisi(posisi)) },
                    onClick = {
                        expanded = false
                        onSelect(posisi)
                    },
                )
            }
        }
    }
}
