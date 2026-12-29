package com.zaknis.courthub.ui.screen.beranda

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zaknis.courthub.R
import com.zaknis.courthub.ui.component.AvatarImage
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.RoleBadge
import com.zaknis.courthub.ui.component.ServerSettingsDialog
import com.zaknis.courthub.util.Pemuatan

class MenuBeranda(val judul: String, @DrawableRes val icon: Int, val onClick: () -> Unit)

/**
 * Kerangka beranda yang sama untuk kedua peran: top bar, menu akun, ringkasan, dan grid menu.
 *
 * @param ringkasan kartu-kartu dari [dashboard]. Menu di bawahnya tetap tampil walaupun gagal dimuat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BerandaContent(
    viewModel: BerandaViewModel,
    role: String,
    menu: List<MenuBeranda>,
    dashboard: DashboardState<*>,
    onMuat: (Pemuatan) -> Unit,
    onNotifikasi: () -> Unit,
    onPengaturanNotifikasi: () -> Unit,
    onProfil: () -> Unit,
    onGantiPassword: () -> Unit,
    onLoggedOut: () -> Unit,
    ringkasan: @Composable () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showServerSettings by rememberSaveable { mutableStateOf(false) }
    var showKonfirmasiKeluar by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.isLoggedOut) { if (state.isLoggedOut) onLoggedOut() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Salam(state.nama, role) },
                navigationIcon = {
                    val keterangan = stringResource(R.string.umum_profil)
                    IconButton(
                        onClick = onProfil,
                        enabled = !state.isLoggingOut,
                        modifier = Modifier.semantics { contentDescription = keterangan },
                    ) { AvatarImage(state.nama, state.fotoUrl, size = 40.dp) }
                },
                actions = {
                    Lonceng(state.belumDibaca, enabled = !state.isLoggingOut, onNotifikasi)
                    MenuAkun(
                        enabled = !state.isLoggingOut,
                        onGantiPassword = onGantiPassword,
                        onPengaturanNotifikasi = onPengaturanNotifikasi,
                        onPengaturanServer = { showServerSettings = true },
                        onKeluar = { showKonfirmasiKeluar = true },
                    )
                },
                expandedHeight = 72.dp,
            )
        },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            if (state.isLoggingOut) LinearProgressIndicator(Modifier.fillMaxWidth())
            PullToRefreshBox(
                isRefreshing = dashboard.pemuatan == Pemuatan.SEGARKAN,
                onRefresh = { onMuat(Pemuatan.SEGARKAN) },
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 150.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            dashboard.error?.let { GagalMemuat(it) { onMuat(Pemuatan.SEGARKAN) } }
                            ringkasan()
                            Text(
                                stringResource(R.string.beranda_menu),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                            )
                        }
                    }
                    items(menu) { KartuMenu(it, enabled = !state.isLoggingOut) }
                }
            }
        }
    }

    if (state.tawarkanIzinNotifikasi) TawarkanIzinNotifikasi(viewModel::onIzinDitawarkan)
    if (showServerSettings) {
        ServerSettingsDialog(onDismiss = { showServerSettings = false })
    }
    if (showKonfirmasiKeluar) {
        AlertDialog(
            onDismissRequest = { showKonfirmasiKeluar = false },
            title = { Text(stringResource(R.string.beranda_keluar_dari_akun_tanya)) },
            text = { Text(stringResource(R.string.beranda_kamu_perlu_login_lagi_untuk)) },
            confirmButton = {
                LinkButton(stringResource(R.string.umum_keluar), onClick = {
                    showKonfirmasiKeluar = false
                    viewModel.logout()
                })
            },
            dismissButton = {
                LinkButton(
                    stringResource(R.string.umum_batal),
                    onClick = { showKonfirmasiKeluar = false },
                )
            },
        )
    }
}

@Composable
private fun Salam(nama: String, role: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.beranda_halo, nama),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        RoleBadge(role)
    }
}

@Composable
private fun Lonceng(belumDibaca: Int, enabled: Boolean, onClick: () -> Unit) {
    val keterangan =
        if (belumDibaca == 0) {
            stringResource(R.string.umum_notifikasi)
        } else {
            stringResource(R.string.beranda_notifikasi_belum_dibaca, belumDibaca)
        }
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = keterangan },
    ) {
        BadgedBox(
            badge = {
                if (belumDibaca > 0) Badge { Text(if (belumDibaca > 99) "99+" else "$belumDibaca") }
            },
        ) { Icon(painterResource(R.drawable.ic_notifications), contentDescription = null) }
    }
}

@Composable
private fun MenuAkun(
    enabled: Boolean,
    onGantiPassword: () -> Unit,
    onPengaturanNotifikasi: () -> Unit,
    onPengaturanServer: () -> Unit,
    onKeluar: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun Item(text: String, onClick: () -> Unit) {
        DropdownMenuItem(
            text = { Text(text) },
            onClick = {
                expanded = false
                onClick()
            },
        )
    }

    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
            Icon(
                painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.umum_menu_lainnya),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Item(stringResource(R.string.umum_ganti_password), onGantiPassword)
            Item(stringResource(R.string.umum_pengaturan_notifikasi), onPengaturanNotifikasi)
            Item(stringResource(R.string.beranda_pengaturan_server), onPengaturanServer)
            Item(stringResource(R.string.umum_keluar), onKeluar)
        }
    }
}

@Composable
private fun KartuMenu(menu: MenuBeranda, enabled: Boolean) {
    Card(
        onClick = menu.onClick,
        enabled = enabled,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Icon(
                painterResource(menu.icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Text(menu.judul, style = MaterialTheme.typography.titleMedium)
        }
    }
}
