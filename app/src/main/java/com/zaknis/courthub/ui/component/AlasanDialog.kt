package com.zaknis.courthub.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.data.repository.aksi

/** Konfirmasi dengan alasan yang boleh dikosongkan. */
@Composable
fun AlasanDialog(
    judul: String,
    penjelasan: String,
    aksi: String,
    onDismiss: () -> Unit,
    onAksi: (alasan: String) -> Unit,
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
                    label = { Text("Alasan (opsional)") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { LinkButton(aksi, onClick = { onAksi(alasan) }) },
        dismissButton = { LinkButton("Kembali", onClick = onDismiss) },
    )
}
