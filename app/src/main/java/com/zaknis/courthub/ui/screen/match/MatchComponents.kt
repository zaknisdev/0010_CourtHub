package com.zaknis.courthub.ui.screen.match

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.HasilMatch
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.Match
import com.zaknis.courthub.data.model.Skor
import com.zaknis.courthub.data.model.StatusMatch
import com.zaknis.courthub.data.remote.dto.POSISI_BASKET
import com.zaknis.courthub.ui.component.AvatarImage
import com.zaknis.courthub.ui.component.IkonKotak
import com.zaknis.courthub.ui.component.LabelBadge
import com.zaknis.courthub.ui.component.Nada
import com.zaknis.courthub.ui.component.inisial
import com.zaknis.courthub.ui.theme.GreenDeep
import com.zaknis.courthub.ui.theme.GreenPale
import com.zaknis.courthub.ui.theme.RedDeep
import com.zaknis.courthub.ui.theme.RedPale
import kotlinx.coroutines.flow.map

const val NAMA_TIM = "CourtHub"

@Composable
fun judulMatch(lawan: String): String = stringResource(R.string.umum_vs_2, NAMA_TIM, lawan)

@Composable
fun HasilBadge(hasil: HasilMatch) {
    val dark = isSystemInDarkTheme()
    val (pale, deep) = when (hasil) {
        HasilMatch.MENANG -> GreenPale to GreenDeep
        HasilMatch.KALAH -> RedPale to RedDeep
    }
    LabelBadge(hasil.label.uppercase(), if (dark) deep else pale, if (dark) pale else deep)
}

@Composable
fun JenisBadge(jenis: JenisMatch) = LabelBadge(
    jenis.label,
    MaterialTheme.colorScheme.primaryContainer,
    MaterialTheme.colorScheme.onPrimaryContainer,
)

@Composable
fun StatusMatchBadge(status: StatusMatch) = when (status) {
    StatusMatch.DIBATALKAN -> LabelBadge(
        status.label,
        MaterialTheme.colorScheme.errorContainer,
        MaterialTheme.colorScheme.onErrorContainer,
    )
    else -> LabelBadge(
        status.label,
        MaterialTheme.colorScheme.surfaceVariant,
        MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Skor besar "78 – 70" dengan badge hasilnya. */
@Composable
fun SkorAkhir(skor: Skor, hasil: HasilMatch?, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${skor.tim} – ${skor.lawan}",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        if (hasil != null) HasilBadge(hasil)
    }
}

/** Papan skor: tim di kiri, lawan di kanan, skor atau [tengah] (mis. jam mulai) di antaranya. */
@Composable
fun PapanSkor(lawan: String, skor: Skor?, tengah: String, coretan: TextDecoration? = null) {
    @Composable
    fun Tim(nama: String, modifier: Modifier, lambang: @Composable () -> Unit) = Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        lambang()
        Text(
            nama,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            textDecoration = coretan,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tim(NAMA_TIM, Modifier.weight(1f)) {
            IkonKotak(R.drawable.ic_basketball, Nada.ORANYE, ukuran = 48.dp)
        }
        Text(
            skor?.let { "${it.tim} – ${it.lawan}" } ?: tengah,
            style = if (skor == null) {
                MaterialTheme.typography.headlineSmall
            } else {
                MaterialTheme.typography.headlineLarge
            },
            textDecoration = coretan,
        )
        Tim(lawan, Modifier.weight(1f)) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(48.dp).clearAndSetSemantics {},
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(inisial(lawan), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/** Skor per babak. Bisa digeser ke samping kalau babak OT-nya banyak. */
@Composable
fun TabelSkor(match: Match) {
    val babak = BABAK_WAJIB + match.skorBabak.map { it.babak }.filter { it !in BABAK_WAJIB }
    val skor = match.skorBabak.associateBy { it.babak }

    @Composable
    fun Baris(nama: String, isi: List<String>, tebal: Boolean = false) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                nama,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (tebal) FontWeight.SemiBold else null,
                modifier = Modifier.width(96.dp),
            )
            isi.forEachIndexed { index, teks ->
                Text(
                    teks,
                    textAlign = TextAlign.Center,
                    fontWeight = if (tebal || index == isi.lastIndex) FontWeight.Bold else null,
                    modifier = Modifier.width(if (index == isi.lastIndex) 44.dp else 36.dp),
                )
            }
        }
    }

    Column(Modifier.horizontalScroll(rememberScrollState()).width(IntrinsicSize.Max)) {
        Baris(
            stringResource(R.string.pertandingan_babak),
            babak + stringResource(R.string.pertandingan_total),
            tebal = true,
        )
        HorizontalDivider()
        Baris(
            NAMA_TIM,
            babak.map { skor[it]?.tim?.toString() ?: "-" } + (match.skor?.tim?.toString() ?: "-"),
        )
        HorizontalDivider()
        Baris(
            match.lawan,
            babak.map { skor[it]?.lawan?.toString() ?: "-" } +
                (match.skor?.lawan?.toString() ?: "-"),
        )
    }
}

/** @param kanan mis. checkbox atau ikon. */
@Composable
fun PemainRow(
    nama: String,
    fotoUrl: String?,
    nomorPunggung: Int?,
    posisi: String?,
    modifier: Modifier = Modifier,
    keterangan: String? = null,
    kanan: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarImage(nama, fotoUrl, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(
                nama,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val info = listOfNotNull(
                nomorPunggung?.let { "#$it" },
                posisi?.let { POSISI_BASKET[it] ?: it },
            )
            Text(
                info.joinToString(" · ").ifEmpty {
                    stringResource(R.string.pertandingan_posisi_belum_diisi)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (keterangan != null) {
                Text(
                    keterangan,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
        kanan()
    }
}
