package com.zaknis.courthub.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.data.repository.aksi

/** @param minKarakter panjang minimal alasan, 0 = boleh dikosongkan. */
@Composable
fun AlasanDialog(
    judul: String,
    penjelasan: String,
    aksi: String,
    onDismiss: () -> Unit,
    onAksi: (alasan: String) -> Unit,
    minKarakter: Int = 0,
) {
    var alasan by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(judul) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(penjelasan)
                OutlinedTextField(
                    value = alasan,
                    onValueChange = { alasan = it.take(255) },
                    label = {
                        Text(
                            stringResource(
                                if (minKarakter > 0) {
                                    R.string.umum_alasan
                                } else {
                                    R.string.umum_alasan_opsional
                                },
                            ),
                        )
                    },
                    supportingText = if (minKarakter > 1) {
                        { Text(stringResource(R.string.umum_minimal_karakter, minKarakter)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            LinkButton(
                aksi,
                onClick = { onAksi(alasan) },
                enabled = alasan.trim().length >= minKarakter,
            )
        },
        dismissButton = { LinkButton(stringResource(R.string.umum_kembali), onClick = onDismiss) },
    )
}
