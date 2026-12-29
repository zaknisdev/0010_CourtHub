package com.zaknis.courthub.ui.component

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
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
            LabelBadge(stringResource(R.string.umum_aktif), GreenDeep, GreenPale)
        } else {
            LabelBadge(stringResource(R.string.umum_aktif), GreenPale, GreenDeep)
        }
        MemberStatus.MENUNGGU -> if (dark) {
            LabelBadge(stringResource(R.string.umum_menunggu), YellowDeep, YellowPale)
        } else {
            LabelBadge(stringResource(R.string.umum_menunggu), YellowPale, YellowDeep)
        }
        else -> LabelBadge(
            stringResource(R.string.umum_nonaktif),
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

@Composable
fun labelRole(role: String): String = stringResource(
    if (role == Role.PENGURUS) R.string.umum_pengurus else R.string.umum_anggota
)

@Composable
fun LabelBadge(text: String, container: Color, content: Color) {
    Surface(color = container, contentColor = content, shape = CircleShape) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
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
            Text(value ?: stringResource(R.string.umum_belum_diisi_2), Modifier.weight(3f))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
