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
import androidx.compose.material3.HorizontalDivider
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
import com.zaknis.courthub.ui.component.LinkButton
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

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
                title = "Detail Anggota",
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
            if (state.isProcessing) LinearProgressIndicator(Modifier.fillMaxWidth())
            val error = state.error
            when {
                member != null -> MemberInfo(member)
                error != null -> MessageContent(
                    message = error,
                    modifier = Modifier.fillMaxSize(),
                    actionLabel = "Coba Lagi",
                    onAction = viewModel::muat,
                )
                else -> LoadingContent(Modifier.fillMaxSize())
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
    get() = when (this) {
        MemberAction.NONAKTIFKAN -> "Nonaktifkan"
        MemberAction.AKTIFKAN -> "Aktifkan"
        MemberAction.JADIKAN_PENGURUS -> "Jadikan Pengurus"
        MemberAction.JADIKAN_ANGGOTA -> "Jadikan Anggota"
        MemberAction.RESET_PASSWORD -> "Reset Password"
    }

private fun MemberAction.akibat(nama: String): String = when (this) {
    MemberAction.NONAKTIFKAN ->
        "$nama tidak bisa login lagi dan sesinya langsung berakhir. Datanya tetap tersimpan, " +
            "tetapi nomor punggungnya bisa dipakai anggota lain."
    MemberAction.AKTIFKAN -> "$nama bisa login kembali dengan password yang terakhir dipakai."
    MemberAction.JADIKAN_PENGURUS ->
        "$nama mendapat akses penuh sebagai Pengurus, termasuk mengelola semua anggota, " +
            "dan akan diminta login ulang."
    MemberAction.JADIKAN_ANGGOTA ->
        "$nama kehilangan akses Pengurus dan akan diminta login ulang."
    MemberAction.RESET_PASSWORD ->
        "Password lama $nama langsung tidak berlaku. Kamu akan mendapat password sementara, " +
            "yang wajib diganti saat $nama login."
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
        dismissButton = { LinkButton("Batal", onClick = onDismiss) },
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
            Icon(painterResource(R.drawable.ic_more_vert), contentDescription = "Menu aksi")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Item("Ubah", onUbah)
            actions.forEach { action -> Item(action.label) { onAction(action) } }
        }
    }
}

@Composable
private fun MemberInfo(member: MemberDto) {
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
            MemberAvatar(member.nama, member.fotoPath, size = 96.dp)
            Text(
                member.nama,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(member.status)
                if (member.role == Role.PENGURUS) PengurusBadge()
            }
            Column(Modifier.padding(top = 12.dp)) {
                InfoRow("NIM", member.nim)
                InfoRow("Email", member.email)
                InfoRow("No HP", member.noHp)
                InfoRow("Angkatan", member.angkatan.toString())
                InfoRow("Posisi", member.posisi?.let(::labelPosisi))
                InfoRow("Nomor punggung", member.nomorPunggung?.toString())
                InfoRow("Tinggi", member.tinggiCm?.let { "$it cm" })
                InfoRow("Peran", if (member.role == Role.PENGURUS) "Pengurus" else "Anggota")
                InfoRow("Terdaftar", member.createdAt?.let(::formatTanggal))
                InfoRow(
                    "Password",
                    if (member.harusGantiPassword) {
                        "Masih sementara, belum diganti"
                    } else {
                        "Sudah dibuat sendiri"
                    },
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String?) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(2f),
            )
            Text(value ?: "Belum diisi", Modifier.weight(3f))
        }
        HorizontalDivider()
    }
}

/** "PG" → "PG (Point Guard)". */
internal fun labelPosisi(kode: String): String =
    POSISI_BASKET[kode]?.let { "$kode ($it)" } ?: kode

/** "2026-12-15T10:00:00.000Z" → "15 Desember 2026" (zona waktu perangkat). */
private fun formatTanggal(iso: String): String = try {
    DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("id-ID"))
        .withZone(ZoneId.systemDefault())
        .format(Instant.parse(iso))
} catch (_: DateTimeParseException) {
    iso
}
