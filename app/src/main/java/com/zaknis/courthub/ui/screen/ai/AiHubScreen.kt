package com.zaknis.courthub.ui.screen.ai

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.Analysis
import com.zaknis.courthub.data.model.KuotaAi
import com.zaknis.courthub.data.model.TipeAnalisis
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ChipRow
import com.zaknis.courthub.ui.component.MuatSaatDekatBawah
import com.zaknis.courthub.ui.component.SelectChip
import com.zaknis.courthub.ui.component.isiDaftar
import com.zaknis.courthub.ui.screen.match.judulMatch
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.formatJam
import com.zaknis.courthub.util.formatLengkap
import com.zaknis.courthub.util.formatWaktu

private enum class DialogHub { PEMAIN, PERTANDINGAN }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiHubScreen(
    onBack: () -> Unit,
    onLatihanTim: () -> Unit,
    onEvaluasi: (userId: Int) -> Unit,
    onStartingFive: (matchId: Int) -> Unit,
    onHasil: (id: Int) -> Unit,
    onPesan: (String) -> Unit,
    viewModel: AiHubViewModel = viewModel(factory = AiHubViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val riwayat by viewModel.riwayat.collectAsStateWithLifecycle()
    var dialog by rememberSaveable { mutableStateOf<DialogHub?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onTampil() }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }
    LaunchedEffect(dialog) {
        when (dialog) {
            DialogHub.PEMAIN -> viewModel.muatPemain()
            DialogHub.PERTANDINGAN -> viewModel.muatPertandingan()
            null -> Unit
        }
    }

    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.umum_analisis_ai), onBack) },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = riwayat.pemuatan == Pemuatan.SEGARKAN,
            onRefresh = viewModel::segarkan,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            val listState = rememberLazyListState()
            MuatSaatDekatBawah(
                listState = listState,
                pemuatan = riwayat.pemuatan,
                isGagal = riwayat.errorBerikutnya != null,
                onMuat = viewModel::muatBerikutnya,
            )
            val pesanKosong = stringResource(R.string.ai_belum_ada_analisis)
            LazyColumn(
                Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(vertical = 16.dp),
            ) {
                item(key = "atas") {
                    Column(
                        Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        state.kuota?.let { KuotaCard(it) }
                        TombolCepat(
                            stringResource(R.string.ai_rekomendasi_latihan_tim),
                            stringResource(R.string.ai_program_latihan_dari_statistik_tim),
                            R.drawable.ic_group,
                            onLatihanTim,
                        )
                        TombolCepat(
                            stringResource(R.string.ai_evaluasi_pemain),
                            stringResource(R.string.ai_pilih_pemain_yang_akan_dinilai),
                            R.drawable.ic_person,
                        ) { dialog = DialogHub.PEMAIN }
                        TombolCepat(
                            stringResource(R.string.ai_saran_starting_five),
                            stringResource(R.string.ai_pilih_pertandingan_mendatang),
                            R.drawable.ic_basketball,
                        ) { dialog = DialogHub.PERTANDINGAN }
                        Text(
                            stringResource(R.string.ai_riwayat_analisis),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 12.dp).semantics { heading() },
                        )
                    }
                }
                item(key = "filter") {
                    ChipRow {
                        SelectChip(
                            stringResource(R.string.umum_semua),
                            state.tipe == null,
                        ) { viewModel.pilihTipe(null) }
                        TipeAnalisis.entries.forEach {
                            SelectChip(it.label, it == state.tipe) { viewModel.pilihTipe(it) }
                        }
                    }
                }
                isiDaftar(
                    state = riwayat,
                    kunci = { it.id },
                    pesanKosong = pesanKosong,
                    onCobaLagi = viewModel::cobaLagi,
                    onMuatBerikutnya = viewModel::muatBerikutnya,
                ) {
                    RiwayatRow(it, onClick = { onHasil(it.id) })
                    HorizontalDivider()
                }
            }
        }
    }

    when (dialog) {
        DialogHub.PEMAIN -> PilihPemainDialog(
            pilihan = state.pemain,
            onCobaLagi = viewModel::muatPemain,
            onPilih = {
                dialog = null
                onEvaluasi(it.id)
            },
            onDismiss = { dialog = null },
        )
        DialogHub.PERTANDINGAN -> PilihDialog(
            judul = stringResource(R.string.ai_pilih_pertandingan),
            pilihan = state.pertandingan,
            placeholder = stringResource(R.string.umum_cari_nama_lawan),
            pesanKosong = stringResource(R.string.ai_tidak_ada_pertandingan_mendatang),
            kunci = { it.id },
            nama = { it.lawan },
            onCobaLagi = viewModel::muatPertandingan,
            onPilih = {
                dialog = null
                onStartingFive(it.id)
            },
            onDismiss = { dialog = null },
        ) {
            Column(Modifier.padding(vertical = 8.dp)) {
                Text(judulMatch(it.lawan), style = MaterialTheme.typography.titleSmall)
                Text(
                    "${it.tanggal.formatLengkap()} · ${it.jam.formatJam()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        null -> Unit
    }
}

@Composable
private fun KuotaCard(kuota: KuotaAi) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.ai_kuota_hari_ini_terpakai, kuota.terpakai, kuota.batas),
                style = MaterialTheme.typography.titleMedium,
            )
            LinearProgressIndicator(
                progress = { kuota.terpakai.toFloat() / kuota.batas.coerceAtLeast(1) },
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                drawStopIndicator = {},
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                stringResource(
                    R.string.ai_sisa_kembali_penuh_pukul_wib,
                    kuota.sisa,
                    kuota.resetPada.toLocalTime().formatJam(),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun TombolCepat(
    judul: String,
    keterangan: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(judul, style = MaterialTheme.typography.titleSmall)
                Text(
                    keterangan,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
        }
    }
}

@Composable
private fun RiwayatRow(analisis: Analysis, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val objek = analisis.target?.nama
            ?: analisis.match?.let { stringResource(R.string.umum_vs, it.lawan) }
            ?: analisis.scope.label
        Text(
            "${analisis.tipe.label} · $objek",
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            analisis.dibuatPada.formatWaktu(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
