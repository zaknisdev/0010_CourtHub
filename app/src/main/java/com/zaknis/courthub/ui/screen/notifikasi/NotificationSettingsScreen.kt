package com.zaknis.courthub.ui.screen.notifikasi

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.BuildConfig
import com.zaknis.courthub.R
import com.zaknis.courthub.data.local.NotificationSettingsStore
import com.zaknis.courthub.data.local.PengaturanNotifikasi
import com.zaknis.courthub.data.model.TipeNotifikasi
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.notifikasi.NotificationWork
import com.zaknis.courthub.notifikasi.SystemNotifier
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorBanner
import com.zaknis.courthub.ui.component.FormColumn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificationSettingsUiState(
    /** null = belum terbaca. */
    val pengaturan: PengaturanNotifikasi? = null,
    /** Izin notifikasi dari sistem Android. */
    val isDiizinkan: Boolean = true,
    val pesan: String? = null,
)

class NotificationSettingsViewModel(
    private val store: NotificationSettingsStore,
    private val notifier: SystemNotifier,
    private val work: NotificationWork,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationSettingsUiState())
    val uiState: StateFlow<NotificationSettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            store.pengaturan.collect { baru -> _uiState.update { it.copy(pengaturan = baru) } }
        }
    }

    /** Izin bisa diubah di pengaturan sistem selagi aplikasi terbuka. */
    fun periksaIzin() = _uiState.update { it.copy(isDiizinkan = notifier.isDiizinkan) }

    fun setTipe(tipe: TipeNotifikasi, aktif: Boolean) {
        viewModelScope.launch { store.setTipe(tipe, aktif) }
    }

    fun setPengingatLatihan(aktif: Boolean) {
        viewModelScope.launch { store.setPengingatLatihan(aktif) }
    }

    fun tes() {
        periksaIzin()
        if (_uiState.value.isDiizinkan) {
            notifier.tampilkanContoh()
        } else {
            _uiState.update { it.copy(pesan = "Izinkan notifikasi dulu di pengaturan aplikasi") }
        }
    }

    fun sinkronSekarang() {
        work.sinkronSekarang()
        _uiState.update { it.copy(pesan = "Sinkronisasi dijalankan") }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                NotificationSettingsViewModel(
                    store = appContainer.notificationSettingsStore,
                    notifier = appContainer.systemNotifier,
                    work = appContainer.notificationWork,
                )
            }
        }
    }
}

@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: NotificationSettingsViewModel =
        viewModel(factory = NotificationSettingsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.periksaIzin() }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }

    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.umum_pengaturan_notifikasi), onBack) },
    ) { innerPadding ->
        FormColumn(innerPadding) {
            if (state.isDiizinkan) {
                Keterangan(stringResource(R.string.notifikasi_izin_notifikasi_sistem_aktif))
            } else {
                ErrorBanner(
                    stringResource(R.string.notifikasi_courthub_ai_dimatikan_di)
                )
            }
            OutlinedButton(
                onClick = { context.bukaPengaturanNotifikasi() },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.notifikasi_buka_pengaturan_aplikasi)) }

            state.pengaturan?.let { pengaturan ->
                Judul(stringResource(R.string.notifikasi_tampilkan_notifikasi))
                TipeNotifikasi.entries.forEach { tipe ->
                    Saklar(tipe.label, null, tipe in pengaturan.tipeAktif) {
                        viewModel.setTipe(tipe, it)
                    }
                }
                HorizontalDivider()
                Saklar(
                    stringResource(R.string.notifikasi_pengingat_latihan),
                    stringResource(R.string.notifikasi_2_jam_sebelum_latihan_dimulai),
                    pengaturan.pengingatLatihan,
                    viewModel::setPengingatLatihan,
                )
            }
            Keterangan(
                stringResource(R.string.notifikasi_baru_diperiksa_sekitar_setiap)
            )
            OutlinedButton(onClick = viewModel::tes, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.notifikasi_tes_notifikasi))
            }
            if (BuildConfig.DEBUG) {
                OutlinedButton(
                    onClick = viewModel::sinkronSekarang,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.notifikasi_sinkron_sekarang_debug)) }
            }
        }
    }
}

private fun Context.bukaPengaturanNotifikasi() {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}

@Composable
private fun Judul(teks: String) = Text(
    teks,
    style = MaterialTheme.typography.titleMedium,
    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
)

@Composable
private fun Keterangan(teks: String) = Text(
    teks,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun Saklar(
    label: String,
    keterangan: String?,
    aktif: Boolean,
    onUbah: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = aktif, role = Role.Switch, onValueChange = onUbah)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (keterangan != null) Keterangan(keterangan)
        }
        Switch(checked = aktif, onCheckedChange = null)
    }
}
