package com.zaknis.courthub.ui.screen.attendance

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.AWALAN_QR
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.LinkButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val LAMA_PESAN_MS = 3_000L

private enum class IzinKamera { DIIZINKAN, BELUM, DITOLAK, DITOLAK_PERMANEN }

@Composable
fun ScanQrScreen(
    onBack: () -> Unit,
    onSelesai: () -> Unit,
    viewModel: KirimKodeViewModel = viewModel(factory = KirimKodeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showKode by rememberSaveable { mutableStateOf(false) }

    fun bukaKode() {
        viewModel.reset()
        showKode = true
    }

    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.presensi_scan_qr), onBack) },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            Kamera(
                isAktif = !showKode && state == KirimKodeUiState(),
                onKode = viewModel::kirim,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
            if (state.isMengirim) LinearProgressIndicator(Modifier.fillMaxWidth())
            OutlinedButton(
                onClick = ::bukaKode,
                enabled = !state.isMengirim,
                modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.presensi_masukkan_kode)) }
        }
    }

    val hasil = state.hasil
    val error = state.error
    when {
        hasil != null -> HasilDialog(hasil, onSelesai)
        showKode -> KodeDialog(
            state = state,
            onKirim = viewModel::kirim,
            onDismiss = {
                showKode = false
                viewModel.reset()
            },
        )
        error != null -> AlertDialog(
            onDismissRequest = viewModel::reset,
            title = { Text(stringResource(R.string.presensi_gagal)) },
            text = { Text(error) },
            confirmButton = {
                LinkButton(stringResource(R.string.presensi_scan_ulang), viewModel::reset)
            },
            dismissButton = { LinkButton(stringResource(R.string.umum_kembali), onBack) },
        )
    }
}

/** Preview kamera, atau penjelasan kalau kameranya tidak bisa dipakai. */
@Composable
private fun Kamera(isAktif: Boolean, onKode: (String) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val adaKamera = remember {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }
    var isGagal by remember { mutableStateOf(false) }
    var izin by rememberSaveable { mutableStateOf(IzinKamera.BELUM) }
    fun isDiizinkan() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

    val launcher = rememberLauncherForActivityResult(RequestPermission()) { diizinkan ->
        izin = when {
            diizinkan -> IzinKamera.DIIZINKAN
            // false setelah ditolak berarti dialog izinnya tidak akan ditampilkan sistem lagi.
            activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
            } == false -> IzinKamera.DITOLAK_PERMANEN
            else -> IzinKamera.DITOLAK
        }
    }
    // Izin bisa berubah saat pengguna kembali dari pengaturan aplikasi.
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (isDiizinkan()) {
            izin = IzinKamera.DIIZINKAN
        } else if (izin == IzinKamera.DIIZINKAN) {
            izin = IzinKamera.DITOLAK
        }
    }
    LaunchedEffect(Unit) {
        if (adaKamera && izin == IzinKamera.BELUM && !isDiizinkan()) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    when {
        !adaKamera || isGagal -> EmptyState(
            stringResource(R.string.presensi_kamera_tidak_bisa_dipakai_di),
            modifier,
        )
        izin == IzinKamera.DIIZINKAN -> Pemindaian(isAktif, onKode, { isGagal = true }, modifier)
        izin == IzinKamera.DITOLAK -> EmptyState(
            stringResource(R.string.presensi_izin_kamera_diperlukan_untuk_memindai),
            modifier,
            actionLabel = stringResource(R.string.presensi_izinkan_kamera),
            onAction = { launcher.launch(Manifest.permission.CAMERA) },
        )
        izin == IzinKamera.DITOLAK_PERMANEN -> EmptyState(
            stringResource(R.string.presensi_izin_kamera_ditolak_aktifkan_lewat),
            modifier,
            actionLabel = stringResource(R.string.presensi_buka_pengaturan),
            onAction = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                )
            },
        )
        else -> Box(modifier) // dialog izin dari sistem sedang tampil
    }
}

@Composable
private fun Pemindaian(
    isAktif: Boolean,
    onKode: (String) -> Unit,
    onKameraGagal: () -> Unit,
    modifier: Modifier,
) {
    var adaSenter by remember { mutableStateOf(false) }
    var isSenterNyala by rememberSaveable { mutableStateOf(false) }
    /** Bertambah setiap QR lain terbaca, supaya pesannya bertahan selama QR itu masih terlihat. */
    var qrLain by remember { mutableIntStateOf(0) }
    var showBukanQr by remember { mutableStateOf(false) }
    LaunchedEffect(qrLain) {
        if (qrLain > 0) {
            showBukanQr = true
            delay(LAMA_PESAN_MS)
            showBukanQr = false
        }
    }

    Box(modifier) {
        PemindaiQr(
            isAktif = isAktif,
            isSenterNyala = isSenterNyala,
            onSenterTersedia = { adaSenter = it },
            onKameraGagal = onKameraGagal,
            onQr = { daftar ->
                val kode = daftar.find { it.startsWith(AWALAN_QR) }
                if (kode != null) onKode(kode) else qrLain++
            },
            modifier = Modifier.fillMaxSize(),
        )
        Surface(
            color = if (showBukanQr) MaterialTheme.colorScheme.errorContainer else Color.Black,
            contentColor =
                if (showBukanQr) MaterialTheme.colorScheme.onErrorContainer else Color.White,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.align(Alignment.TopCenter).padding(24.dp),
        ) {
            Text(
                if (showBukanQr) {
                    stringResource(R.string.presensi_bukan_qr)
                } else {
                    stringResource(R.string.presensi_arahkan_kamera_ke_qr_presensi)
                },
                Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (adaSenter) {
            FilledIconToggleButton(
                checked = isSenterNyala,
                onCheckedChange = { isSenterNyala = it },
                modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp).size(56.dp),
            ) {
                Icon(
                    painterResource(R.drawable.ic_flash_on),
                    contentDescription = stringResource(
                        if (isSenterNyala) {
                            R.string.presensi_matikan_senter
                        } else {
                            R.string.presensi_nyalakan_senter
                        },
                    ),
                )
            }
        }
    }
}
