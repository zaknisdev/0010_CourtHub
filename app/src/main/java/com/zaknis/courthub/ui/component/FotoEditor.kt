package com.zaknis.courthub.ui.component

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R

private val UKURAN_AVATAR = 120.dp

/**
 * Avatar besar dengan tombol kamera untuk mengganti atau menghapus foto.
 *
 * @param isProcessing foto sedang dikirim atau dihapus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FotoEditor(
    nama: String,
    fotoUrl: String?,
    isProcessing: Boolean,
    enabled: Boolean,
    onPilih: (Uri) -> Unit,
    onHapus: () -> Unit,
) {
    var showPilihan by rememberSaveable { mutableStateOf(false) }
    // Photo Picker tidak butuh izin penyimpanan.
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) onPilih(uri)
    }

    Box(contentAlignment = Alignment.Center) {
        AvatarImage(nama, fotoUrl, size = UKURAN_AVATAR)
        if (isProcessing) {
            val keterangan = stringResource(R.string.umum_memproses_foto)
            Box(
                Modifier
                    .size(UKURAN_AVATAR)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    .semantics { contentDescription = keterangan },
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(color = Color.White) }
        }
        FilledIconButton(
            onClick = { showPilihan = true },
            enabled = enabled && !isProcessing,
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            Icon(
                painterResource(R.drawable.ic_camera),
                contentDescription = stringResource(R.string.umum_ganti_foto),
                modifier = Modifier.size(20.dp),
            )
        }
    }

    if (showPilihan) {
        ModalBottomSheet(onDismissRequest = { showPilihan = false }) {
            Column(Modifier.padding(bottom = 16.dp)) {
                Pilihan(stringResource(R.string.umum_pilih_dari_galeri), R.drawable.ic_image) {
                    showPilihan = false
                    picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                }
                if (!fotoUrl.isNullOrBlank()) {
                    Pilihan(stringResource(R.string.umum_hapus_foto), R.drawable.ic_delete) {
                        showPilihan = false
                        onHapus()
                    }
                }
            }
        }
    }
}

@Composable
private fun Pilihan(text: String, @DrawableRes icon: Int, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(text) },
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}
