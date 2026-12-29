package com.zaknis.courthub.ui.screen.ai

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.Pemain
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.SearchField
import com.zaknis.courthub.ui.screen.match.PemainRow

/** @property items null = belum berhasil dimuat. */
data class Pilihan<T>(val items: List<T>? = null, val error: String? = null)

/** Memilih satu item dari daftar yang bisa dicari. @param nama teks yang dicocokkan. */
@Composable
fun <T> PilihDialog(
    judul: String,
    pilihan: Pilihan<T>,
    placeholder: String,
    pesanKosong: String,
    kunci: (T) -> Any,
    nama: (T) -> String,
    onCobaLagi: () -> Unit,
    onPilih: (T) -> Unit,
    onDismiss: () -> Unit,
    isi: @Composable (T) -> Unit,
) {
    var q by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(judul) },
        text = {
            Column {
                val lebar = Modifier.fillMaxWidth()
                when {
                    pilihan.error != null -> ErrorState(pilihan.error, onCobaLagi, lebar)
                    pilihan.items == null -> LoadingState(lebar)
                    pilihan.items.isEmpty() -> EmptyState(pesanKosong, lebar)
                    else -> {
                        SearchField(q, { q = it }, placeholder)
                        val tampil =
                            pilihan.items.filter { nama(it).contains(q.trim(), ignoreCase = true) }
                        if (tampil.isEmpty()) EmptyState(
                            stringResource(R.string.ai_tidak_ditemukan),
                            lebar,
                        )
                        LazyColumn(Modifier.heightIn(max = 360.dp)) {
                            items(tampil, key = kunci) {
                                Box(lebar.clickable { onPilih(it) }) { isi(it) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { LinkButton(stringResource(R.string.umum_batal), onClick = onDismiss) },
    )
}

@Composable
fun PilihPemainDialog(
    pilihan: Pilihan<Pemain>,
    onCobaLagi: () -> Unit,
    onPilih: (Pemain) -> Unit,
    onDismiss: () -> Unit,
) = PilihDialog(
    judul = stringResource(R.string.ai_pilih_pemain),
    pilihan = pilihan,
    placeholder = stringResource(R.string.ai_cari_nama),
    pesanKosong = stringResource(R.string.ai_belum_ada_pemain_aktif),
    kunci = { it.id },
    nama = { it.nama },
    onCobaLagi = onCobaLagi,
    onPilih = onPilih,
    onDismiss = onDismiss,
) { PemainRow(it.nama, it.fotoUrl, it.nomorPunggung, it.posisi) }
