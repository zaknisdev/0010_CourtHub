package com.zaknis.courthub.ui.screen.match

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.MIN_ROSTER_SKOR
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.FormColumn
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.warnaIsian

@Composable
fun ScoreInputScreen(
    onBack: () -> Unit,
    onRoster: () -> Unit,
    onSelesai: (pesan: String) -> Unit,
    onPesan: (String) -> Unit,
    viewModel: ScoreInputViewModel = viewModel(factory = ScoreInputViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.muat() }
    LaunchedEffect(state.pesanSelesai) { state.pesanSelesai?.let(onSelesai) }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }
    // Kalau keluar saat menyimpan, tidak jelas apakah skornya tersimpan.
    BackHandler(enabled = state.isSaving) {}

    Scaffold(
        topBar = {
            BackTopBar(
                title = stringResource(
                    if (state.isKoreksi) {
                        R.string.pertandingan_koreksi_skor
                    } else {
                        R.string.pertandingan_isi_skor
                    },
                ),
                onBack = { if (!state.isSaving) onBack() },
            )
        },
    ) { innerPadding ->
        val fullSize = Modifier.fillMaxSize().padding(innerPadding)
        val lawan = state.lawan
        val error = state.error
        when {
            error != null -> ErrorState(error, viewModel::muat, fullSize)
            lawan == null -> LoadingState(fullSize)
            !state.isRosterCukup -> EmptyState(
                message = stringResource(
                    R.string.pertandingan_roster_baru_pemain_skor_bisa,
                    state.jumlahRoster,
                    MIN_ROSTER_SKOR,
                ),
                modifier = fullSize,
                actionLabel = stringResource(R.string.pertandingan_atur_roster),
                onAction = onRoster,
            )
            else -> FormColumn(innerPadding) {
                Text(judulMatch(lawan), style = MaterialTheme.typography.titleLarge)
                GridSkor(lawan, state.input, enabled = !state.isSaving, viewModel)
                TombolOt(state, viewModel)
                Pratinjau(state.input)
                LoadingButton(
                    text = stringResource(R.string.umum_simpan),
                    isLoading = state.isSaving,
                    onClick = viewModel::simpan,
                    enabled = state.input.hasil != null,
                )
            }
        }
    }
}

@Composable
private fun GridSkor(
    lawan: String,
    input: SkorInput,
    enabled: Boolean,
    viewModel: ScoreInputViewModel,
) {
    BarisSkor(stringResource(R.string.pertandingan_babak)) {
        listOf(NAMA_TIM, lawan).forEach {
            Text(
                it,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
    input.babak.forEachIndexed { index, isi ->
        val isTerakhir = index == input.babak.lastIndex
        BarisSkor(isi.babak) {
            SkorField(
                value = isi.tim,
                onValueChange = { viewModel.onTimChange(index, it) },
                label = stringResource(R.string.pertandingan_skor, NAMA_TIM, isi.babak),
                enabled = enabled,
            )
            SkorField(
                value = isi.lawan,
                onValueChange = { viewModel.onLawanChange(index, it) },
                label = stringResource(R.string.pertandingan_skor, lawan, isi.babak),
                enabled = enabled,
                imeAction = if (isTerakhir) ImeAction.Done else ImeAction.Next,
            )
        }
    }
    HorizontalDivider()
    BarisSkor(stringResource(R.string.pertandingan_total)) {
        listOf(input.total.tim, input.total.lawan).forEach {
            Text(
                it.toString(),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BarisSkor(label: String, isi: @Composable RowScope.() -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.width(56.dp), style = MaterialTheme.typography.titleSmall)
        isi()
    }
}

@Composable
private fun RowScope.SkorField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    imeAction: ImeAction = ImeAction.Next,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        isError = isMelebihiBatas(value),
        enabled = enabled,
        singleLine = true,
        colors = warnaIsian(),
        textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = imeAction,
        ),
        modifier = Modifier.weight(1f).semantics { contentDescription = label },
    )
}

@Composable
private fun TombolOt(state: ScoreInputUiState, viewModel: ScoreInputViewModel) {
    val ukuran = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    if (state.input.bisaTambahOt) {
        OutlinedButton(
            viewModel::tambahOt,
            ukuran,
            !state.isSaving,
        ) { Text(stringResource(R.string.pertandingan_tambah_ot)) }
    }
    if (state.input.punyaOt) {
        LinkButton(
            stringResource(R.string.pertandingan_hapus, state.input.babak.last().babak),
            onClick = viewModel::hapusOt,
            modifier = ukuran,
            enabled = !state.isSaving,
        )
    }
}

@Composable
private fun Pratinjau(input: SkorInput) {
    val hasil = input.hasil
    if (hasil != null) {
        SkorAkhir(input.total, hasil)
        return
    }
    Text(
        when {
            input.isMelebihiBatas -> stringResource(
                R.string.pertandingan_skor_per_babak_maksimal,
                MAKS_SKOR_BABAK,
            )
            !input.isOtSah ->
                stringResource(R.string.pertandingan_babak_ot_hanya_ada_kalau)
            !input.isLengkap -> stringResource(R.string.pertandingan_isi_skor_semua_babak_untuk)
            else -> stringResource(R.string.pertandingan_skor_masih_seri_tambahkan_babak)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
