package com.zaknis.courthub.ui.screen.report

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.ItemRingkasan
import com.zaknis.courthub.data.model.TabelLaporan
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.screen.fee.BarisNominal

private val JARAK_SEL = 12.dp
private val LEBAR_SEL_MAKS = 240.dp

/** Lebar kolom cukup diukur dari beberapa isi terpanjang, supaya laporan besar tetap ringan. */
private const val JUMLAH_DIUKUR = 5

@Composable
fun ReportViewerScreen(
    onBack: () -> Unit,
    viewModel: ReportViewerViewModel = viewModel(factory = ReportViewerViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(topBar = { BackTopBar(state.judul, onBack) }) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                Text(state.namaFile, style = MaterialTheme.typography.bodyMedium)
                state.tabel?.let {
                    Text(
                        stringResource(R.string.laporan_baris_data, it.baris.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val tabel = state.tabel
            val error = state.error
            when {
                tabel != null -> Tabel(tabel)
                error != null -> ErrorState(error, viewModel::muat, Modifier.fillMaxSize())
                else -> LoadingState(Modifier.fillMaxSize())
            }
        }
    }
}

private class Kolom(val lebar: Dp, val isAngka: Boolean)

@Composable
private fun rememberKolom(
    tabel: TabelLaporan,
    gayaHeader: TextStyle,
    gayaSel: TextStyle,
): List<Kolom> {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(tabel, density, gayaHeader, gayaSel) {
        tabel.kolom.mapIndexed { i, judul ->
            val isi = tabel.baris.mapNotNull { it.getOrNull(i) }
            val terlebar = maxOf(
                measurer.measure(judul, gayaHeader).size.width,
                isi.distinct().sortedByDescending { it.length }.take(JUMLAH_DIUKUR)
                    .maxOfOrNull { measurer.measure(it, gayaSel).size.width } ?: 0,
            )
            // Dilebihkan sedikit karena pembulatan, supaya isi terlebar tidak turun baris.
            val lebar = with(density) { terlebar.toDp() } + 4.dp
            Kolom(minOf(lebar, LEBAR_SEL_MAKS) + JARAK_SEL * 2, isKolomAngka(isi))
        }
    }
}

/** Sel kosong diabaikan, mis. persentase pemain yang belum pernah menembak. */
internal fun isKolomAngka(isi: List<String>): Boolean {
    val terisi = isi.filter { it.isNotBlank() }
    return terisi.isNotEmpty() && terisi.all { ANGKA.matches(it) }
}

private val ANGKA = Regex("""-?\d+(\.\d+)?""")

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Tabel(tabel: TabelLaporan) {
    val warna = MaterialTheme.colorScheme
    val gayaSel = MaterialTheme.typography.bodyMedium
    val gayaHeader = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
    val kolom = rememberKolom(tabel, gayaHeader, gayaSel)
    val geser = rememberScrollState()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val lebarLayar = maxWidth
        val lebarTabel = maxOf(lebarLayar, kolom.fold(0.dp) { total, k -> total + k.lebar })
        // Header dan baris berada dalam satu area geser, jadi kolomnya selalu sejajar.
        LazyColumn(Modifier.horizontalScroll(geser).width(lebarTabel).fillMaxHeight()) {
            stickyHeader {
                Baris(tabel.kolom, kolom, gayaHeader, warna.surfaceContainerHighest)
                HorizontalDivider(color = warna.outline)
            }
            itemsIndexed(tabel.baris) { i, baris ->
                Baris(
                    baris,
                    kolom,
                    gayaSel,
                    if (i % 2 == 0) warna.surface else warna.surfaceContainer,
                )
            }
            if (tabel.baris.isEmpty()) {
                item {
                    TetapDiLayar(geser, lebarLayar) {
                        Text(
                            stringResource(R.string.laporan_tidak_ada_data_pada_periode),
                            Modifier.padding(16.dp),
                        )
                    }
                }
            }
            if (tabel.ringkasan.isNotEmpty()) {
                item { TetapDiLayar(geser, lebarLayar) { Ringkasan(tabel.ringkasan) } }
            }
        }
    }
}

@Composable
private fun Baris(isi: List<String>, kolom: List<Kolom>, gaya: TextStyle, latar: Color) {
    Row(Modifier.fillMaxWidth().background(latar)) {
        kolom.forEachIndexed { i, k ->
            Text(
                isi.getOrElse(i) { "" },
                style = gaya,
                textAlign = if (k.isAngka) TextAlign.End else TextAlign.Start,
                modifier = Modifier.width(k.lebar).padding(
                    horizontal = JARAK_SEL,
                    vertical = 10.dp,
                ),
            )
        }
    }
}

/** Isi di dalam area geser yang tidak ikut bergerak ke samping. */
@Composable
private fun TetapDiLayar(geser: ScrollState, lebar: Dp, isi: @Composable () -> Unit) {
    Column(Modifier.offset { IntOffset(geser.value, 0) }.width(lebar)) { isi() }
}

@Composable
private fun Ringkasan(items: List<ItemRingkasan>) {
    HorizontalDivider()
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.umum_ringkasan),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        items.forEach { BarisNominal(it.namaTampil, it.nilaiTampil) }
    }
}
