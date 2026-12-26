package com.zaknis.courthub.ui.component

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.remote.dto.MemberStatus
import com.zaknis.courthub.ui.theme.GreenDeep
import com.zaknis.courthub.ui.theme.GreenPale
import com.zaknis.courthub.ui.theme.YellowDeep
import com.zaknis.courthub.ui.theme.YellowPale

@Composable
fun StatusBadge(status: String) {
    val dark = isSystemInDarkTheme()
    when (status) {
        MemberStatus.AKTIF -> if (dark) {
            LabelBadge("Aktif", GreenDeep, GreenPale)
        } else {
            LabelBadge("Aktif", GreenPale, GreenDeep)
        }
        MemberStatus.MENUNGGU -> if (dark) {
            LabelBadge("Menunggu", YellowDeep, YellowPale)
        } else {
            LabelBadge("Menunggu", YellowPale, YellowDeep)
        }
        else -> LabelBadge(
            "Nonaktif",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun RoleBadge(role: String) = LabelBadge(
    labelRole(role),
    MaterialTheme.colorScheme.primaryContainer,
    MaterialTheme.colorScheme.onPrimaryContainer,
)

fun labelRole(role: String): String = if (role == Role.PENGURUS) "Pengurus" else "Anggota"

@Composable
fun LabelBadge(text: String, container: Color, content: Color) {
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.small) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

/** Satu baris data hanya-baca. */
@Composable
fun InfoRow(label: String, value: String?) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(2f),
            )
            Text(value ?: "Belum diisi", Modifier.weight(3f))
        }
        HorizontalDivider()
    }
}
