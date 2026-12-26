package com.zaknis.courthub.ui.screen.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.ui.component.LinkButton
import kotlinx.coroutines.launch

private class Halaman(@DrawableRes val icon: Int, val judul: String, val isi: String)

private val halaman = listOf(
    Halaman(
        R.drawable.ic_group,
        "Kelola tim",
        "Data anggota, jadwal latihan, pertandingan, dan iuran UKM Basket di satu tempat.",
    ),
    Halaman(
        R.drawable.ic_bar_chart,
        "Presensi & statistik",
        "Catat kehadiran latihan dan pantau perkembangan statistik setiap pemain.",
    ),
    Halaman(
        R.drawable.ic_sparkle,
        "Analisis AI",
        "Dapatkan evaluasi pemain dan saran latihan yang disusun dari data tim.",
    ),
)

@Composable
fun OnboardingScreen(
    onSelesai: () -> Unit,
    viewModel: OnboardingViewModel = viewModel(factory = OnboardingViewModel.Factory),
) {
    val isSelesai by viewModel.isSelesai.collectAsStateWithLifecycle()
    LaunchedEffect(isSelesai) { if (isSelesai) onSelesai() }

    val pagerState = rememberPagerState { halaman.size }
    val scope = rememberCoroutineScope()
    val isTerakhir = pagerState.currentPage == halaman.lastIndex

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), Alignment.CenterEnd) {
                if (!isTerakhir) LinkButton("Lewati", onClick = viewModel::selesai)
            }

            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { index ->
                IsiHalaman(halaman[index])
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(halaman.size) { index ->
                    val warna = if (index == pagerState.currentPage) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                    Box(Modifier.size(10.dp).clip(CircleShape).background(warna))
                }
            }

            Button(
                onClick = {
                    if (isTerakhir) {
                        viewModel.selesai()
                    } else {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(if (isTerakhir) "Mulai" else "Lanjut") }
        }
    }
}

@Composable
private fun IsiHalaman(halaman: Halaman) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Icon(
            painterResource(halaman.icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(120.dp),
        )
        Text(
            halaman.judul,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            halaman.isi,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
