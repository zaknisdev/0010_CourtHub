package com.zaknis.courthub.ui.screen.attendance

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.HasilScan
import com.zaknis.courthub.data.model.PANJANG_KODE
import com.zaknis.courthub.data.model.normalkanKode
import com.zaknis.courthub.ui.component.ErrorBanner
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.util.formatJam

/** Input kode dengan enam kotak. Hasil suksesnya ditampilkan pemanggil lewat [HasilDialog]. */
@Composable
fun KodeDialog(
    state: KirimKodeUiState,
    onKirim: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var kode by rememberSaveable { mutableStateOf("") }
    val lengkap = kode.length == PANJANG_KODE
    val focus = remember { FocusRequester() }
    val keterangan = stringResource(R.string.presensi_kode_presensi)
    LaunchedEffect(Unit) { focus.requestFocus() }

    AlertDialog(
        onDismissRequest = { if (!state.isMengirim) onDismiss() },
        title = { Text(stringResource(R.string.presensi_masukkan_kode)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.presensi_ketik_6_karakter_kode_presensi))
                BasicTextField(
                    value = kode,
                    onValueChange = { kode = normalkanKode(it) },
                    enabled = !state.isMengirim,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        // Papan ketik tipe ini tidak menampilkan saran kata yang mengganggu input.
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { if (lengkap) onKirim(kode) }),
                    decorationBox = { KotakKode(kode) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus)
                        .semantics { contentDescription = keterangan },
                )
                state.error?.let { ErrorBanner(it) }
                if (state.isMengirim) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            LinkButton(
                stringResource(R.string.umum_kirim),
                { onKirim(kode) },
                enabled = lengkap && !state.isMengirim,
            )
        },
        dismissButton = {
            LinkButton(stringResource(R.string.umum_batal), onDismiss, enabled = !state.isMengirim)
        },
    )
}

@Composable
private fun KotakKode(kode: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(PANJANG_KODE) { i ->
            val isBerikutnya = i == kode.length
            Box(
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .border(
                        width = if (isBerikutnya) 2.dp else 1.dp,
                        color = if (isBerikutnya) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                        shape = MaterialTheme.shapes.small,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    kode.getOrNull(i)?.toString().orEmpty(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** Presensi berhasil tercatat. */
@Composable
fun HasilDialog(hasil: HasilScan, onSelesai: () -> Unit) {
    AlertDialog(
        onDismissRequest = onSelesai,
        icon = { Icon(painterResource(R.drawable.ic_check_circle), contentDescription = null) },
        title = { Text(stringResource(R.string.presensi_berhasil)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPresensiBadge(hasil.status)
                    Text(
                        stringResource(
                            R.string.presensi_pukul,
                            hasil.waktu.toLocalTime().formatJam(),
                        ),
                    )
                }
                JadwalSesiInfo(hasil.jadwal)
            }
        },
        confirmButton = { LinkButton(stringResource(R.string.umum_selesai), onSelesai) },
    )
}
