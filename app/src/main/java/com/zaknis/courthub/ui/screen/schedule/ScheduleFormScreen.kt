package com.zaknis.courthub.ui.screen.schedule

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.FormColumn
import com.zaknis.courthub.ui.component.FormTextField
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.util.formatJam
import com.zaknis.courthub.util.formatLengkap
import java.time.LocalDate
import java.time.LocalTime

private val JAM_MULAI_AWAL = LocalTime.of(16, 0)

@Composable
fun ScheduleFormScreen(
    onBack: () -> Unit,
    onSelesai: (pesan: String) -> Unit,
    onPesan: (String) -> Unit,
    viewModel: ScheduleFormViewModel = viewModel(factory = ScheduleFormViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.pesanSelesai) { state.pesanSelesai?.let(onSelesai) }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }
    // Kalau keluar saat menyimpan, tidak jelas apakah jadwalnya tersimpan.
    BackHandler(enabled = state.isSaving) {}

    Scaffold(
        topBar = {
            BackTopBar(
                title = if (state.isUbah) "Ubah Jadwal" else "Tambah Jadwal",
                onBack = { if (!state.isSaving) onBack() },
            )
        },
    ) { innerPadding ->
        val loadError = state.loadError
        val fullSize = Modifier.fillMaxSize().padding(innerPadding)
        when {
            state.isLoading -> LoadingState(fullSize)
            loadError != null -> ErrorState(loadError, viewModel::muat, fullSize)
            else -> FormColumn(innerPadding) { ScheduleFields(state, viewModel) }
        }
    }
}

@Composable
private fun ScheduleFields(state: ScheduleFormUiState, viewModel: ScheduleFormViewModel) {
    val input = state.input
    val errors = state.fieldErrors
    val enabled = !state.isSaving

    if (state.isTerkunci) {
        Text(
            "Tanggal dan jam tidak bisa diubah karena jadwal ini sudah punya sesi presensi.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    WaktuFields(state, viewModel, enabled = enabled && !state.isTerkunci)
    FormTextField(
        value = input.lokasi,
        onValueChange = viewModel::onLokasiChange,
        label = "Lokasi",
        error = errors[ScheduleField.LOKASI],
        enabled = enabled,
    )
    FormTextField(
        value = input.materi,
        onValueChange = viewModel::onMateriChange,
        label = "Materi (opsional)",
        error = errors[ScheduleField.MATERI],
        enabled = enabled,
    )
    OutlinedTextField(
        value = input.catatan,
        onValueChange = viewModel::onCatatanChange,
        label = { Text("Catatan (opsional)") },
        isError = errors[ScheduleField.CATATAN] != null,
        supportingText = errors[ScheduleField.CATATAN]?.let { { Text(it) } },
        enabled = enabled,
        minLines = 3,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth(),
    )
    if (!state.isUbah) {
        UlangiFields(input, errors[ScheduleField.ULANG], enabled, viewModel)
    }
    LoadingButton("Simpan", isLoading = state.isSaving, onClick = viewModel::simpan)
}

private enum class Pemilih { TANGGAL, JAM_MULAI, JAM_SELESAI }

@Composable
private fun WaktuFields(
    state: ScheduleFormUiState,
    viewModel: ScheduleFormViewModel,
    enabled: Boolean,
) {
    val input = state.input
    val errors = state.fieldErrors
    val focusManager = LocalFocusManager.current
    var terbuka by rememberSaveable { mutableStateOf<Pemilih?>(null) }

    fun buka(pemilih: Pemilih) {
        focusManager.clearFocus() // menutup keyboard
        terbuka = pemilih
    }

    PickerField(
        value = input.tanggal?.formatLengkap().orEmpty(),
        label = "Tanggal",
        icon = R.drawable.ic_event,
        error = errors[ScheduleField.TANGGAL],
        enabled = enabled,
        onClick = { buka(Pemilih.TANGGAL) },
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PickerField(
            value = input.jamMulai?.formatJam().orEmpty(),
            label = "Jam mulai",
            icon = R.drawable.ic_schedule,
            error = errors[ScheduleField.JAM_MULAI],
            enabled = enabled,
            onClick = { buka(Pemilih.JAM_MULAI) },
            modifier = Modifier.weight(1f),
        )
        PickerField(
            value = input.jamSelesai?.formatJam().orEmpty(),
            label = "Jam selesai",
            icon = R.drawable.ic_schedule,
            error = errors[ScheduleField.JAM_SELESAI],
            enabled = enabled,
            onClick = { buka(Pemilih.JAM_SELESAI) },
            modifier = Modifier.weight(1f),
        )
    }

    val tutup = { terbuka = null }
    when (terbuka) {
        Pemilih.TANGGAL -> TanggalDialog(
            tanggal = input.tanggal,
            minimal = LocalDate.now(),
            onDismiss = tutup,
            onPilih = {
                tutup()
                viewModel.onTanggalChange(it)
            },
        )
        Pemilih.JAM_MULAI -> JamDialog(
            judul = "Jam mulai",
            awal = input.jamMulai ?: JAM_MULAI_AWAL,
            onDismiss = tutup,
            onPilih = {
                tutup()
                viewModel.onJamMulaiChange(it)
            },
        )
        Pemilih.JAM_SELESAI -> JamDialog(
            judul = "Jam selesai",
            awal = input.jamSelesai ?: (input.jamMulai ?: JAM_MULAI_AWAL).plusHours(2),
            onDismiss = tutup,
            onPilih = {
                tutup()
                viewModel.onJamSelesaiChange(it)
            },
        )
        null -> Unit
    }
}

/** Field yang nilainya dipilih lewat dialog, bukan diketik. */
@Composable
private fun PickerField(
    value: String,
    label: String,
    @DrawableRes icon: Int,
    error: String?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(painterResource(icon), contentDescription = null) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            enabled = enabled,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false }
                .clearAndSetSemantics {},
        )
        // Text field menelan sentuhan, jadi klik ditangkap lapisan di atasnya.
        Box(
            Modifier
                .matchParentSize()
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics {
                    contentDescription =
                        listOfNotNull(label, value.ifEmpty { "belum diisi" }, error).joinToString(", ")
                }
        )
    }
}

@Composable
private fun UlangiFields(
    input: ScheduleInput,
    error: String?,
    enabled: Boolean,
    viewModel: ScheduleFormViewModel,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = input.isBerulang,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = viewModel::onBerulangChange,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Ulangi setiap minggu", Modifier.weight(1f))
        Switch(checked = input.isBerulang, onCheckedChange = null, enabled = enabled)
    }
    if (input.isBerulang) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Jumlah minggu", Modifier.weight(1f))
            IconButton(
                onClick = { viewModel.onJumlahMingguChange(input.jumlahMinggu - 1) },
                enabled = enabled && input.jumlahMinggu > PILIHAN_MINGGU.first,
            ) { Icon(painterResource(R.drawable.ic_remove), contentDescription = "Kurangi minggu") }
            Text(input.jumlahMinggu.toString(), style = MaterialTheme.typography.titleMedium)
            IconButton(
                onClick = { viewModel.onJumlahMingguChange(input.jumlahMinggu + 1) },
                enabled = enabled && input.jumlahMinggu < PILIHAN_MINGGU.last,
            ) { Icon(painterResource(R.drawable.ic_add), contentDescription = "Tambah minggu") }
        }
        Pratinjau(input.tanggalBerulang)
    }
    if (error != null) {
        Text(
            error,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun Pratinjau(tanggal: List<LocalDate>) {
    if (tanggal.isEmpty()) {
        Text(
            "Pilih tanggal untuk melihat jadwal yang akan dibuat.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "${tanggal.size} jadwal akan dibuat:",
            style = MaterialTheme.typography.titleSmall,
        )
        tanggal.forEach { Text(it.formatLengkap(), style = MaterialTheme.typography.bodyMedium) }
    }
}
