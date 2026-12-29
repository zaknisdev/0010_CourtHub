package com.zaknis.courthub.ui.screen.beranda

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role as PeranTombol
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zaknis.courthub.R
import com.zaknis.courthub.ui.component.AvatarImage
import com.zaknis.courthub.ui.component.IkonKotak
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.Nada
import com.zaknis.courthub.ui.component.RoleBadge
import com.zaknis.courthub.ui.component.ServerSettingsDialog
import com.zaknis.courthub.util.Pemuatan

class MenuBeranda(
    val judul: String,
    @DrawableRes val icon: Int,
    val nada: Nada,
    val onClick: () -> Unit,
)

/** Lebar minimal satu kolom menu, cukup untuk "Pertandingan" dalam satu baris. */
private const val LEBAR_MENU = 78

/**
 * Kerangka beranda yang sama untuk kedua peran: top bar, kartu utama, menu, dan ringkasan.
 *
 * @param utama latihan berikutnya, di atas menu.
 * @param ringkasan kartu lain dari [dashboard]. Menu tetap tampil walaupun keduanya gagal dimuat.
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
    utama: @Composable () -> Unit,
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
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    dashboard.error?.let { GagalMemuat(it) { onMuat(Pemuatan.SEGARKAN) } }
                    utama()
                    GridMenu(menu, enabled = !state.isLoggingOut)
                    ringkasan()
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
            stringResource(R.string.beranda_halo, nama.trim().substringBefore(' ')),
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
private fun GridMenu(menu: List<MenuBeranda>, enabled: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(R.string.beranda_menu),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 8.dp).semantics { heading() },
        )
        BoxWithConstraints {
            // Teks yang diperbesar butuh kolom lebih lebar.
            val muat = (maxWidth / (LEBAR_MENU * LocalDensity.current.fontScale).dp).toInt()
            val kolom = when {
                muat >= menu.size -> menu.size
                muat >= 4 -> 4
                else -> muat.coerceAtLeast(2)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                menu.chunked(kolom).forEach { baris ->
                    Row {
                        baris.forEach { TombolMenu(it, enabled, Modifier.weight(1f)) }
                        repeat(kolom - baris.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TombolMenu(menu: MenuBeranda, enabled: Boolean, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, role = PeranTombol.Button, onClick = menu.onClick)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IkonKotak(menu.icon, menu.nada, ukuran = 56.dp)
        Text(
            menu.judul,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
        )
    }
}
