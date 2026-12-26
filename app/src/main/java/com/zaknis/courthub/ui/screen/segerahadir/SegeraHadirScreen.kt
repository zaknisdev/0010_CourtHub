package com.zaknis.courthub.ui.screen.segerahadir

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.zaknis.courthub.ui.component.BackTopBar

/** Pengganti sementara untuk fitur yang belum dibuat. */
@Composable
fun SegeraHadirScreen(judul: String, tahap: String?, onBack: () -> Unit) {
    Scaffold(topBar = { BackTopBar(judul, onBack) }) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding), Alignment.Center) {
            Text(
                if (tahap == null) "Segera hadir" else "Segera hadir ($tahap)",
                style = MaterialTheme.typography.headlineSmall,
            )
        }
    }
}
