package com.zaknis.courthub.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.zaknis.courthub.util.buildFotoUrl

/** Alamat server dan waktu foto terakhir diubah, bahan [buildFotoUrl]. */
data class SumberFoto(val serverUrl: String, val versi: Long)

/** Diisi MainActivity. null = pengaturan belum terbaca, avatar menampilkan inisial dulu. */
val LocalSumberFoto = staticCompositionLocalOf<SumberFoto?> { null }

/**
 * Foto bulat. Inisial tetap terlihat kalau belum ada foto atau fotonya gagal dimuat.
 * Diabaikan pembaca layar karena namanya selalu tertulis di dekatnya.
 *
 * @param fotoUrl path relatif dari backend.
 */
@Composable
fun AvatarImage(nama: String, fotoUrl: String?, size: Dp, modifier: Modifier = Modifier) {
    val url = LocalSumberFoto.current?.let { buildFotoUrl(it.serverUrl, fotoUrl, it.versi) }
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = CircleShape,
        modifier = modifier.size(size).clearAndSetSemantics {},
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                inisial(nama),
                style = if (size > 64.dp) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.titleMedium
                },
            )
            if (url != null) {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

/** "Budi Santoso Putra" → "BS". */
internal fun inisial(nama: String): String =
    nama.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }
