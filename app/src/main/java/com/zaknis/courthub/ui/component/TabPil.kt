package com.zaknis.courthub.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Pengganti tab bergaris bawah. @param jumlah angka di sebelah label, 0 = tidak ditampilkan. */
@Composable
fun TabPil(
    label: List<String>,
    dipilih: Int,
    onPilih: (Int) -> Unit,
    modifier: Modifier = Modifier,
    jumlah: (Int) -> Int = { 0 },
) {
    val warna = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(warna.surfaceVariant)
            .padding(4.dp)
            .height(IntrinsicSize.Min)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        label.forEachIndexed { index, teks ->
            val aktif = index == dipilih
            val latar by animateColorAsState(
                if (aktif) warna.inverseSurface else warna.surfaceVariant,
                label = "latarTab",
            )
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(latar)
                    .selectable(aktif, role = Role.Tab, onClick = { onPilih(index) })
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    teks,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (aktif) warna.inverseOnSurface else warna.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (jumlah(index) > 0) {
                    Badge(containerColor = warna.primary, contentColor = warna.onPrimary) {
                        Text("${jumlah(index)}")
                    }
                }
            }
        }
    }
}
