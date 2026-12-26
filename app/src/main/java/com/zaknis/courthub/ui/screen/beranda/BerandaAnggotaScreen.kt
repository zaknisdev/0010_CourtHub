package com.zaknis.courthub.ui.screen.beranda

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R

@Composable
fun BerandaAnggotaScreen(
    onSegeraHadir: (judul: String) -> Unit,
    onGantiPassword: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: BerandaViewModel = viewModel(factory = BerandaViewModel.Factory),
) {
    fun segera(judul: String, icon: Int) = MenuBeranda(judul, icon) { onSegeraHadir(judul) }

    BerandaContent(
        viewModel = viewModel,
        labelRole = "Anggota",
        menu = listOf(
            segera("Profil", R.drawable.ic_person),
            segera("Jadwal", R.drawable.ic_event),
            segera("Presensi", R.drawable.ic_check_circle),
            segera("Statistik Saya", R.drawable.ic_bar_chart),
            segera("Iuran Saya", R.drawable.ic_credit_card),
            segera("Evaluasi AI", R.drawable.ic_sparkle),
        ),
        onGantiPassword = onGantiPassword,
        onLoggedOut = onLoggedOut,
    )
}
