package com.zaknis.courthub.ui.screen.beranda

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.zaknis.courthub.ui.component.LinkButton

/**
 * Menawarkan izin notifikasi Android 13+ satu kali. Setelah itu statusnya terlihat di layar
 * Pengaturan Notifikasi.
 */
@Composable
fun TawarkanIzinNotifikasi(onDitawarkan: () -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val izin = Manifest.permission.POST_NOTIFICATIONS
    if (ContextCompat.checkSelfPermission(LocalContext.current, izin) ==
        PackageManager.PERMISSION_GRANTED
    ) {
        return
    }
    val peminta = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onDitawarkan() }

    AlertDialog(
        onDismissRequest = onDitawarkan,
        title = { Text("Aktifkan notifikasi?") },
        text = {
            Text(
                "CourtHub AI memberi tahu jadwal baru, pertandingan, iuran, dan mengingatkan " +
                    "2 jam sebelum latihan. Pilihannya bisa diatur di Pengaturan Notifikasi."
            )
        },
        confirmButton = { LinkButton("Izinkan", onClick = { peminta.launch(izin) }) },
        dismissButton = { LinkButton("Nanti Saja", onClick = onDitawarkan) },
    )
}
