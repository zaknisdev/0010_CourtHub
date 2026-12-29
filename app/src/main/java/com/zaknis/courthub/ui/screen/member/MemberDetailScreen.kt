package com.zaknis.courthub.ui.screen.member

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.remote.dto.MemberDto
import com.zaknis.courthub.data.remote.dto.POSISI_BASKET
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.FotoEditor
import com.zaknis.courthub.ui.component.InfoRow
import com.zaknis.courthub.ui.component.KartuPutih
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.RoleBadge
import com.zaknis.courthub.ui.component.StatusBadge
import com.zaknis.courthub.ui.component.labelRole
import com.zaknis.courthub.util.formatTanggal
import com.zaknis.courthub.util.parseWaktuWib
import java.time.format.DateTimeParseException

@Composable
fun MemberDetailScreen(
    onBack: () -> Unit,
    onUbah: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: MemberDetailViewModel = viewModel(factory = MemberDetailViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val member = state.member
    var dikonfirmasi by rememberSaveable { mutableStateOf<MemberAction?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.muat() }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }
    // Keluar saat aksi berjalan bisa membuat password sementara tidak pernah terlihat.
    BackHandler(enabled = state.isProcessing) {}

    Scaffold(
        topBar = {
            BackTopBar(
                title = stringResource(R.string.anggota_detail_anggota),
                onBack = { if (!state.isProcessing) onBack() },
                actions = {
                    if (member != null) {
                        ActionMenu(
                            actions = state.actions,
                            enabled = !state.isProcessing,
                            onUbah = onUbah,
                            onAction = { dikonfirmasi = it },
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            if (state.isProcessing && !state.isFotoDiproses) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            val error = state.error
            when {
                member != null -> MemberInfo(member, state, viewModel)
                error != null -> ErrorState(error, viewModel::muat, Modifier.fillMaxSize())
                else -> LoadingState(Modifier.fillMaxSize())
            }
        }
    }

    val action = dikonfirmasi
    if (action != null && member != null) {
        ConfirmDialog(
            action = action,
            nama = member.nama,
            onDismiss = { dikonfirmasi = null },
            onConfirm = {
                dikonfirmasi = null
                viewModel.jalankan(action)
            },
        )
    }
    state.passwordSementara?.let {
        TempPasswordDialog(password = it, onClose = viewModel::onPasswordDialogDitutup)
    }
}

private val MemberAction.label: String
    @Composable get() = when (this) {
        MemberAction.NONAKTIFKAN -> stringResource(R.string.anggota_nonaktifkan)
        MemberAction.AKTIFKAN -> stringResource(R.string.anggota_aktifkan)
        MemberAction.JADIKAN_PENGURUS -> stringResource(R.string.anggota_jadikan_pengurus)
        MemberAction.JADIKAN_ANGGOTA -> stringResource(R.string.anggota_jadikan_anggota)
        MemberAction.RESET_PASSWORD -> stringResource(R.string.anggota_reset_password)
    }

@Composable
private fun MemberAction.akibat(nama: String): String = when (this) {
    MemberAction.NONAKTIFKAN ->
        stringResource(R.string.anggota_tidak_bisa_login_lagi_dan, nama)
    MemberAction.AKTIFKAN -> stringResource(
        R.string.anggota_bisa_login_kembali_dengan_password,
        nama,
    )
    MemberAction.JADIKAN_PENGURUS ->
        stringResource(R.string.anggota_mendapat_akses_penuh_sebagai_pengurus, nama)
    MemberAction.JADIKAN_ANGGOTA ->
        stringResource(R.string.anggota_kehilangan_akses_pengurus_dan_akan, nama)
    MemberAction.RESET_PASSWORD ->
        stringResource(R.string.anggota_password_lama_langsung_tidak_berlaku, nama, nama)
}

@Composable
private fun ConfirmDialog(
    action: MemberAction,
    nama: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${action.label}?") },
        text = { Text(action.akibat(nama)) },
        confirmButton = { LinkButton(action.label, onClick = onConfirm) },
        dismissButton = { LinkButton(stringResource(R.string.umum_batal), onClick = onDismiss) },
    )
}

@Composable
private fun ActionMenu(
    actions: List<MemberAction>,
    enabled: Boolean,
    onUbah: () -> Unit,
    onAction: (MemberAction) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun Item(text: String, onClick: () -> Unit) = DropdownMenuItem(
        text = { Text(text) },
        onClick = {
            expanded = false
            onClick()
        },
    )

    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
            Icon(
                painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.anggota_menu_aksi),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Item(stringResource(R.string.umum_ubah), onUbah)
            actions.forEach { action -> Item(action.label) { onAction(action) } }
        }
    }
}

@Composable
private fun MemberInfo(
    member: MemberDto,
    state: MemberDetailUiState,
    viewModel: MemberDetailViewModel,
) {
    Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FotoEditor(
                nama = member.nama,
                fotoUrl = member.fotoUrl,
                isProcessing = state.isFotoDiproses,
                enabled = !state.isProcessing,
                onPilih = viewModel::gantiFoto,
                onHapus = viewModel::hapusFoto,
            )
            Text(
                member.nama,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(member.status)
                if (member.role == Role.PENGURUS) RoleBadge(member.role)
            }
            KartuPutih(Modifier.padding(top = 12.dp)) {
                InfoRow(stringResource(R.string.umum_nim), member.nim)
                InfoRow(stringResource(R.string.umum_email), member.email)
                InfoRow(stringResource(R.string.umum_no_hp), member.noHp)
                InfoRow(stringResource(R.string.umum_angkatan), member.angkatan.toString())
                InfoRow(stringResource(R.string.umum_posisi), member.posisi?.let(::labelPosisi))
                InfoRow(
                    stringResource(R.string.umum_nomor_punggung),
                    member.nomorPunggung?.toString(),
                )
                InfoRow(
                    stringResource(R.string.anggota_tinggi),
                    member.tinggiCm?.let { stringResource(R.string.anggota_cm, it) },
                )
                InfoRow(stringResource(R.string.anggota_peran), labelRole(member.role))
                InfoRow(
                    stringResource(R.string.anggota_terdaftar),
                    member.createdAt?.let(::tanggalTerdaftar),
                )
                InfoRow(
                    stringResource(R.string.umum_password),
                    if (member.harusGantiPassword) {
                        stringResource(R.string.anggota_masih_sementara_belum_diganti)
                    } else {
                        stringResource(R.string.anggota_sudah_dibuat_sendiri)
                    },
                )
            }
        }
    }
}

/** "PG" → "PG (Point Guard)". */
internal fun labelPosisi(kode: String): String =
    POSISI_BASKET[kode]?.let { "$kode ($it)" } ?: kode

/** "2026-12-15T10:00:00.000Z" → "15 Des 2026" */
private fun tanggalTerdaftar(iso: String): String = try {
    parseWaktuWib(iso).toLocalDate().formatTanggal()
} catch (_: DateTimeParseException) {
    iso
}
