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
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.zaknis.courthub.R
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
        title = { Text(stringResource(R.string.beranda_aktifkan_notifikasi_tanya)) },
        text = {
            Text(
                stringResource(R.string.beranda_courthub_ai_memberi_tahu_jadwal)
            )
        },
        confirmButton = {
            LinkButton(stringResource(R.string.beranda_izinkan), onClick = { peminta.launch(izin) })
        },
        dismissButton = {
            LinkButton(stringResource(R.string.beranda_nanti_saja), onClick = onDitawarkan)
        },
    )
}
