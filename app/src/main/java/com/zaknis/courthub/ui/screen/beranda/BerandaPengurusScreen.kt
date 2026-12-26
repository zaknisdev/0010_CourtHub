package com.zaknis.courthub.ui.screen.beranda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R

@Composable
fun BerandaPengurusScreen(
    onAnggota: () -> Unit,
    onSegeraHadir: (judul: String) -> Unit,
    onGantiPassword: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: BerandaViewModel = viewModel(factory = BerandaViewModel.Factory),
) {
    fun segera(judul: String, icon: Int) = MenuBeranda(judul, icon) { onSegeraHadir(judul) }

    BerandaContent(
        viewModel = viewModel,
        labelRole = "Pengurus",
        menu = listOf(
            MenuBeranda("Anggota", R.drawable.ic_group, onAnggota),
            segera("Jadwal", R.drawable.ic_event),
            segera("Presensi", R.drawable.ic_check_circle),
            segera("Pertandingan", R.drawable.ic_basketball),
            segera("Statistik", R.drawable.ic_bar_chart),
            segera("Iuran", R.drawable.ic_credit_card),
            segera("Analisis AI", R.drawable.ic_sparkle),
            segera("Laporan", R.drawable.ic_description),
        ),
        onGantiPassword = onGantiPassword,
        onLoggedOut = onLoggedOut,
        ringkasan = { KartuRingkasan() },
    )
}

// TODO(H13): isi dengan data ringkasan dari backend.
@Composable
private fun KartuRingkasan() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Ringkasan tim", style = MaterialTheme.typography.titleMedium)
            Text(
                "Ringkasan anggota, jadwal, dan iuran akan tampil di sini.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
