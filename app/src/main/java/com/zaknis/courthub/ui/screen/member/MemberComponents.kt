package com.zaknis.courthub.ui.screen.member

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.zaknis.courthub.ui.component.LinkButton

/** Hanya bisa ditutup lewat tombol, karena password tidak bisa ditampilkan lagi. */
@Composable
fun TempPasswordDialog(password: String, onClose: () -> Unit) {
    val context = LocalContext.current
    var isCopied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text("Password sementara") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    password,
                    style = MaterialTheme.typography.headlineSmall,
                    // Huruf yang mirip lebih mudah dibedakan saat password disalin manual.
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    "Password ini hanya ditampilkan sekali. Berikan ke anggota secara langsung."
                )
            }
        },
        confirmButton = { LinkButton("Selesai", onClick = onClose) },
        dismissButton = {
            LinkButton(
                if (isCopied) "Tersalin" else "Salin",
                onClick = {
                    context.copyPassword(password)
                    isCopied = true
                },
            )
        },
    )
}

/** Ditandai sensitif supaya isinya tidak terlihat di pratinjau clipboard sistem (Android 13+). */
private fun Context.copyPassword(password: String) {
    val clip = ClipData.newPlainText("Password sementara", password)
    clip.description.extras = PersistableBundle().apply {
        // Nilai ClipDescription.EXTRA_IS_SENSITIVE, konstantanya baru ada di API 33.
        putBoolean("android.content.extra.IS_SENSITIVE", true)
    }
    getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}
