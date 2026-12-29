package com.zaknis.courthub.ui.screen.stat

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.KategoriStat
import com.zaknis.courthub.data.model.StatField
import com.zaknis.courthub.data.model.poin
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.util.formatAngka
import com.zaknis.courthub.util.formatLengkap
import com.zaknis.courthub.util.formatPersen
import java.time.LocalDate

/** Dua kolom isian dengan tombol −/+. Poin hanya ditampilkan karena dihitung otomatis. */
@Composable
fun StatFields(input: InputStat, enabled: Boolean, onChange: (InputStat) -> Unit) {
    val errors = input.errors
    val onChangeTerbaru by rememberUpdatedState(onChange)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.statistik_poin_dihitung_otomatis, input.angka.poin),
            style = MaterialTheme.typography.titleSmall,
        )
        StatField.entries.chunked(2).forEach { baris ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                baris.forEach { field ->
                    Stepper(
                        field = field,
                        input = input,
                        error = errors[field],
                        enabled = enabled,
                        isTerakhir = field == StatField.entries.last(),
                        onChange = { onChangeTerbaru(it) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun Stepper(
    field: StatField,
    input: InputStat,
    error: String?,
    enabled: Boolean,
    isTerakhir: Boolean,
    onChange: (InputStat) -> Unit,
    modifier: Modifier,
) {
    val warna = MaterialTheme.colorScheme
    // Supaya tombol "Berikutnya" di keyboard pindah ke isian berikutnya, bukan ke tombol −/+.
    val tanpaFokus = Modifier.focusProperties { canFocus = false }

    // 0 tampil sebagai placeholder. Kalau jadi teks, mengetik 3 bisa menghasilkan 30.
    val teks = input.isi[field].takeIf { it != "0" }.orEmpty()
    var seleksi by remember { mutableStateOf(TextRange.Zero) }
    val interaksi = remember { MutableInteractionSource() }
    val isFokus by interaksi.collectIsFocusedAsState()
    // Angka lama langsung terpilih, jadi mengetik menggantinya dan bukan menyambungnya.
    LaunchedEffect(isFokus) { if (isFokus) seleksi = TextRange(0, teks.length) }

    Column(modifier) {
        Text(
            field.label,
            style = MaterialTheme.typography.labelLarge,
            // Label lengkapnya dibacakan lewat isian di bawahnya.
            modifier = Modifier.clearAndSetSemantics {},
        )
        Row(
            Modifier.border(
                width = if (error == null) 1.dp else 2.dp,
                color = if (error == null) warna.outline else warna.error,
                shape = MaterialTheme.shapes.small,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { onChange(input.tambah(field, -1)) },
                enabled = enabled && input.bisaDikurangi(field),
                modifier = tanpaFokus,
            ) {
                Icon(
                    painterResource(R.drawable.ic_remove),
                    stringResource(R.string.statistik_kurangi, field.nama),
                )
            }
            BasicTextField(
                value = TextFieldValue(teks, seleksi),
                onValueChange = {
                    seleksi = it.selection
                    if (it.text != teks) onChange(input.ubah(field, it.text))
                },
                interactionSource = interaksi,
                enabled = enabled,
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    color = warna.onSurface,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(warna.primary),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = if (isTerakhir) ImeAction.Done else ImeAction.Next,
                ),
                decorationBox = { isian ->
                    Box(contentAlignment = Alignment.Center) {
                        if (input.angka[field] == 0) {
                            Text("0", color = warna.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                        isian()
                    }
                },
                modifier = Modifier.weight(1f).semantics {
                    contentDescription = "${field.label}, ${field.nama}"
                    if (error != null) error(error)
                },
            )
            IconButton(
                onClick = { onChange(input.tambah(field, 1)) },
                enabled = enabled && input.bisaDitambah(field),
                modifier = tanpaFokus,
            ) {
                Icon(
                    painterResource(R.drawable.ic_add),
                    stringResource(R.string.statistik_tambah, field.nama),
                )
            }
        }
        if (error != null) {
            Text(
                error,
                style = MaterialTheme.typography.bodySmall,
                color = warna.error,
            )
        }
    }
}

@Composable
fun HapusStatDialog(nama: String, lawan: String, onDismiss: () -> Unit, onHapus: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.statistik_hapus_statistik_tanya)) },
        text = {
            Text(
                stringResource(R.string.statistik_saat_melawan_dihapus_permanen, nama, lawan),
            )
        },
        confirmButton = { LinkButton(stringResource(R.string.umum_hapus), onClick = onHapus) },
        dismissButton = { LinkButton(stringResource(R.string.umum_batal), onClick = onDismiss) },
    )
}

fun formatNilai(kategori: KategoriStat, nilai: Double): String =
    if (kategori.isPersen) formatPersen(nilai) else formatAngka(nilai)

@Composable
fun ringkasAngka(poin: Int, rebound: Int, assist: Int): String =
    stringResource(R.string.statistik_pts_reb_ast, poin, rebound, assist)

/** Satu statistik pertandingan. @param onClick null = hanya dibaca. */
@Composable
fun BarisStatRow(judul: String, tanggal: LocalDate, angka: String, onClick: (() -> Unit)?) {
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            judul,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            tanggal.formatLengkap(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(angka, style = MaterialTheme.typography.bodyMedium)
    }
}
