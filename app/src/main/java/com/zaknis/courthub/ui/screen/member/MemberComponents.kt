package com.zaknis.courthub.ui.screen.member

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.zaknis.courthub.data.remote.dto.MemberStatus
import com.zaknis.courthub.data.remote.uploadUrl
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.theme.GreenDeep
import com.zaknis.courthub.ui.theme.GreenPale
import com.zaknis.courthub.ui.theme.YellowDeep
import com.zaknis.courthub.ui.theme.YellowPale

/** Foto anggota. Inisial tetap terlihat kalau belum ada foto atau fotonya gagal dimuat. */
@Composable
fun MemberAvatar(nama: String, fotoPath: String?, size: Dp) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = CircleShape,
        modifier = Modifier.size(size),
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
            if (!fotoPath.isNullOrBlank()) {
                AsyncImage(
                    model = uploadUrl(fotoPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
            }
        }
    }
}

/** "Budi Santoso Putra" → "BS". */
internal fun inisial(nama: String): String =
    nama.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }

@Composable
fun StatusBadge(status: String) {
    val dark = isSystemInDarkTheme()
    when (status) {
        MemberStatus.AKTIF -> if (dark) {
            Badge("Aktif", GreenDeep, GreenPale)
        } else {
            Badge("Aktif", GreenPale, GreenDeep)
        }
        MemberStatus.MENUNGGU -> if (dark) {
            Badge("Menunggu", YellowDeep, YellowPale)
        } else {
            Badge("Menunggu", YellowPale, YellowDeep)
        }
        else -> Badge(
            "Nonaktif",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun PengurusBadge() = Badge(
    "Pengurus",
    MaterialTheme.colorScheme.primaryContainer,
    MaterialTheme.colorScheme.onPrimaryContainer,
)

@Composable
private fun Badge(text: String, container: Color, content: Color) {
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.small) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun LoadingContent(modifier: Modifier = Modifier) {
    Box(modifier, Alignment.Center) { CircularProgressIndicator() }
}

/** Pesan di tengah layar, dengan satu tombol opsional. */
@Composable
fun MessageContent(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, textAlign = TextAlign.Center)
        if (actionLabel != null) OutlinedButton(onClick = onAction) { Text(actionLabel) }
    }
}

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
