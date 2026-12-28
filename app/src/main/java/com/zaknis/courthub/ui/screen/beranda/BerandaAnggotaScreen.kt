package com.zaknis.courthub.ui.screen.beranda

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.local.Role

@Composable
fun BerandaAnggotaScreen(
    onJadwal: () -> Unit,
    onPresensi: () -> Unit,
    onPertandingan: () -> Unit,
    onStatistik: () -> Unit,
    onLeaderboard: () -> Unit,
    onIuran: () -> Unit,
    onEvaluasiAi: (userId: Int) -> Unit,
    onNotifikasi: () -> Unit,
    onPengaturanNotifikasi: () -> Unit,
    onProfil: () -> Unit,
    onGantiPassword: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: BerandaViewModel = viewModel(factory = BerandaViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BerandaContent(
        viewModel = viewModel,
        role = Role.ANGGOTA,
        menu = listOf(
            MenuBeranda("Profil", R.drawable.ic_person, onProfil),
            MenuBeranda("Jadwal", R.drawable.ic_event, onJadwal),
            MenuBeranda("Presensi", R.drawable.ic_check_circle, onPresensi),
            MenuBeranda("Pertandingan", R.drawable.ic_basketball, onPertandingan),
            MenuBeranda("Statistik Saya", R.drawable.ic_bar_chart, onStatistik),
            MenuBeranda("Leaderboard Tim", R.drawable.ic_leaderboard, onLeaderboard),
            MenuBeranda("Iuran Saya", R.drawable.ic_credit_card, onIuran),
            MenuBeranda("Evaluasi AI", R.drawable.ic_sparkle) { state.userId?.let(onEvaluasiAi) },
        ),
        onNotifikasi = onNotifikasi,
        onPengaturanNotifikasi = onPengaturanNotifikasi,
        onProfil = onProfil,
        onGantiPassword = onGantiPassword,
        onLoggedOut = onLoggedOut,
    )
}
