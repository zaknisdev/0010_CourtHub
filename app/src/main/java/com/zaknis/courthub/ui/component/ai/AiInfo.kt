package com.zaknis.courthub.ui.component.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.AiError
import com.zaknis.courthub.data.model.Analysis
import com.zaknis.courthub.data.model.PemakaianKuota
import com.zaknis.courthub.ui.component.LabelBadge
import com.zaknis.courthub.util.formatJam
import com.zaknis.courthub.util.formatTanggal
import com.zaknis.courthub.util.formatWaktu
import kotlinx.coroutines.delay

/** Wajib tampil di atas setiap hasil AI. @param label teks dari server. */
@Composable
fun AiLabelBanner(label: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_sparkle), null, Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** @param kuota null = belum diketahui atau tidak perlu ditampilkan. */
@Composable
fun AiMetaRow(hasil: Analysis?, kuota: PemakaianKuota?) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasil != null) {
            Text(
                stringResource(R.string.ai_dibuat, hasil.dibuatPada.formatWaktu()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (hasil.dariCache) Label(stringResource(R.string.ai_dari_cache))
        }
        if (kuota != null) Label(stringResource(R.string.ai_hari_ini, kuota.terpakai, kuota.batas))
    }
}

@Composable
private fun Label(teks: String) = LabelBadge(
    teks,
    MaterialTheme.colorScheme.surfaceVariant,
    MaterialTheme.colorScheme.onSurfaceVariant,
)

private val PESAN_MENUNGGU = listOf(
    R.string.ai_mengumpulkan_statistik,
    R.string.ai_sedang_menganalisis,
    R.string.ai_menyusun_hasil,
)
private const val JEDA_PESAN_MS = 4_000L

@Composable
fun AiLoading() {
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (index < PESAN_MENUNGGU.lastIndex) {
            delay(JEDA_PESAN_MS)
            index++
        }
    }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CircularProgressIndicator()
        Text(
            stringResource(PESAN_MENUNGGU[index]),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            stringResource(R.string.ai_bisa_memakan_waktu_sampai_1),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** @param adaHasil hasil lama masih tampil di bawah pesan ini. */
@Composable
fun AiErrorView(error: AiError, adaHasil: Boolean, onCobaLagi: () -> Unit) {
    val pesan = when (error) {
        AiError.DataBelumCukup ->
            stringResource(R.string.ai_data_statistik_belum_cukup_untuk)
        is AiError.KuotaHabis -> stringResource(R.string.ai_batas_10_analisis_per_hari)
        is AiError.LayananSibuk -> stringResource(R.string.ai_layanan_ai_sedang_sibuk_coba)
        AiError.ResponsTidakValid -> stringResource(R.string.ai_jawaban_ai_tidak_bisa_dibaca)
        is AiError.Umum -> error.pesan
    }
    val keterangan = when {
        error is AiError.KuotaHabis -> with(error.resetPada) {
            stringResource(
                R.string.ai_kuota_kembali_pada_pukul_wib,
                toLocalDate().formatTanggal(),
                toLocalTime().formatJam(),
            )
        }
        adaHasil && error is AiError.LayananSibuk -> stringResource(
            R.string.ai_menampilkan_hasil_terakhir_yang_tersimpan,
        )
        else -> null
    }
    val icon = when (error) {
        AiError.DataBelumCukup -> R.drawable.ic_bar_chart
        is AiError.KuotaHabis -> R.drawable.ic_schedule
        else -> R.drawable.ic_warning
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(if (adaHasil) 32.dp else 72.dp),
            )
            Text(pesan, textAlign = TextAlign.Center)
            if (keterangan != null) {
                Text(
                    keterangan,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // Mencoba lagi tidak ada gunanya sebelum datanya bertambah atau kuotanya kembali.
            if (error != AiError.DataBelumCukup && error !is AiError.KuotaHabis) {
                OutlinedButton(onClick = onCobaLagi) {
                    Text(stringResource(R.string.umum_coba_lagi))
                }
            }
        }
    }
}
