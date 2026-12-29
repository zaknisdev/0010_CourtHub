package com.zaknis.courthub.ui.screen.match

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.MAKS_ROSTER
import com.zaknis.courthub.data.remote.dto.POSISI_BASKET
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ChipRow
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.SearchField
import com.zaknis.courthub.ui.component.SelectChip

@Composable
fun RosterPickerScreen(
    onBack: () -> Unit,
    onSelesai: (pesan: String) -> Unit,
    onPesan: (String) -> Unit,
    viewModel: RosterPickerViewModel = viewModel(factory = RosterPickerViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.pesanSelesai) { state.pesanSelesai?.let(onSelesai) }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }
    // Kalau keluar saat menyimpan, tidak jelas apakah rosternya tersimpan.
    BackHandler(enabled = state.isSaving) {}

    Scaffold(
        topBar = {
            BackTopBar(
                stringResource(R.string.pertandingan_atur_roster),
                onBack = { if (!state.isSaving) onBack() },
            ) {
                if (state.calon != null) {
                    val keterangan = stringResource(
                        R.string.pertandingan_dari_pemain_terpilih,
                        state.terpilih.size,
                        MAKS_ROSTER,
                    )
                    Text(
                        "${state.terpilih.size}/$MAKS_ROSTER",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .semantics {
                                contentDescription = keterangan
                                liveRegion = LiveRegionMode.Polite
                            },
                    )
                }
            }
        },
        bottomBar = {
            if (state.calon != null) {
                Box(
                    Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    LoadingButton(
                        stringResource(R.string.umum_simpan),
                        state.isSaving,
                        viewModel::simpan,
                    )
                }
            }
        },
    ) { innerPadding ->
        val error = state.error
        val isi = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .imePadding()
        when {
            error != null -> ErrorState(error, viewModel::muat, isi)
            state.calon == null -> LoadingState(isi)
            else -> Column(isi) { DaftarCalon(state, viewModel) }
        }
    }
}

@Composable
private fun DaftarCalon(state: RosterPickerUiState, viewModel: RosterPickerViewModel) {
    SearchField(state.q, viewModel::cari, stringResource(R.string.umum_cari_nama_pemain))
    ChipRow {
        POSISI_BASKET.keys.forEach { posisi ->
            SelectChip(posisi, state.posisi == posisi) { viewModel.pilihPosisi(posisi) }
        }
    }
    // Selalu tampil satu baris, supaya daftar tidak bergeser saat pemain ke-12 dicentang.
    Text(
        if (state.isPenuh) {
            stringResource(R.string.pertandingan_roster_sudah_penuh)
        } else {
            stringResource(R.string.pertandingan_pilih_maksimal_pemain, MAKS_ROSTER)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
    )
    val tampil = state.tampil
    LazyColumn(Modifier.fillMaxSize()) {
        if (tampil.isEmpty()) {
            item {
                EmptyState(
                    stringResource(R.string.pertandingan_tidak_ada_pemain_yang_cocok),
                    Modifier.fillParentMaxSize(),
                )
            }
        }
        items(tampil, key = { it.id }) { pemain ->
            CalonRow(
                pemain = pemain,
                isTerpilih = pemain.id in state.terpilih,
                enabled = state.bisaDiubah(pemain),
                onUbah = { viewModel.ubahPilihan(pemain) },
            )
        }
    }
}

@Composable
private fun CalonRow(
    pemain: CalonPemain,
    isTerpilih: Boolean,
    enabled: Boolean,
    onUbah: () -> Unit,
) {
    PemainRow(
        nama = pemain.nama,
        fotoUrl = pemain.fotoUrl,
        nomorPunggung = pemain.nomorPunggung,
        posisi = pemain.posisi,
        keterangan = when {
            pemain.isTerkunci -> stringResource(
                R.string.pertandingan_sudah_punya_statistik_tidak_bisa,
            )
            !pemain.isAktif -> stringResource(
                R.string.pertandingan_sudah_nonaktif_dikeluarkan_dari_roster,
            )
            else -> null
        },
        modifier = Modifier
            .toggleable(
                value = isTerpilih,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { onUbah() },
            )
            // Yang terkunci tetap terang karena pemainnya memang ikut bermain.
            .alpha(if (enabled || isTerpilih) 1f else 0.5f)
            .padding(horizontal = 16.dp),
    ) {
        if (pemain.isTerkunci) {
            Icon(
                painterResource(R.drawable.ic_lock),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Checkbox(checked = isTerpilih, onCheckedChange = null, enabled = enabled)
    }
}
