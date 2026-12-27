package com.zaknis.courthub.ui.screen.fee

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.zaknis.courthub.data.model.RingkasanSaya
import com.zaknis.courthub.data.model.StatusBayar
import com.zaknis.courthub.data.model.TagihanSaya
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.BuktiDialog
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorBanner
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.SearchField
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.formatRupiah
import com.zaknis.courthub.util.formatTanggal
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyFeesScreen(
    onBack: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: MyFeesViewModel = viewModel(factory = MyFeesViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var buktiDibuka by rememberSaveable { mutableStateOf<Int?>(null) }

    // Disimpan karena proses aplikasi bisa dimatikan sistem selagi galeri terbuka.
    var untukPayment by rememberSaveable { mutableStateOf<Int?>(null) }
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        val paymentId = untukPayment
        if (uri != null && paymentId != null) viewModel.pilihBukti(paymentId, uri)
    }
    fun bukaGaleri(paymentId: Int) {
        untukPayment = paymentId
        picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onTampil() }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }

    Scaffold(topBar = { BackTopBar("Iuran Saya", onBack) }) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            SearchField(state.q, viewModel::cari, "Cari periode")
            StatusBayarChips(state.status, viewModel::pilihStatus)
            PullToRefreshBox(
                isRefreshing = state.pemuatan == Pemuatan.SEGARKAN,
                onRefresh = viewModel::segarkan,
                modifier = Modifier.fillMaxSize(),
            ) {
                DaftarTagihan(
                    state = state,
                    onCobaLagi = viewModel::cobaLagi,
                    onUnggah = ::bukaGaleri,
                    onLihat = { buktiDibuka = it },
                )
            }
        }
    }

    state.unggahan?.let { unggahan ->
        UnggahDialog(
            unggahan = unggahan,
            tagihan = state.tagihan?.find { it.paymentId == unggahan.paymentId },
            onKirim = viewModel::kirimBukti,
            onPilihLain = { bukaGaleri(unggahan.paymentId) },
            onBatal = viewModel::batalUnggah,
        )
    }
    buktiDibuka?.let { BuktiDialog(it, onDismiss = { buktiDibuka = null }) }
}

@Composable
private fun DaftarTagihan(
    state: MyFeesUiState,
    onCobaLagi: () -> Unit,
    onUnggah: (paymentId: Int) -> Unit,
    onLihat: (paymentId: Int) -> Unit,
) {
    val lebar = Modifier.fillMaxWidth().padding(vertical = 24.dp)
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        state.ringkasan?.let { item(key = "ringkasan") { RingkasanCard(it) } }
        val tagihan = state.tagihan
        when {
            state.error != null -> item { ErrorState(state.error, onCobaLagi, lebar) }
            tagihan == null -> item { LoadingState(lebar) }
            tagihan.isEmpty() -> item {
                EmptyState(
                    if (state.isFilterAktif) {
                        "Tidak ada iuran yang cocok dengan pencarian atau filter"
                    } else {
                        "Belum ada tagihan iuran"
                    },
                    lebar,
                )
            }
            else -> items(tagihan, key = { it.paymentId }) {
                TagihanSayaCard(it, onUnggah, onLihat)
            }
        }
    }
}

@Composable
private fun RingkasanCard(ringkasan: RingkasanSaya) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            BarisNominal("Belum lunas", formatRupiah(ringkasan.belumLunas), isTebal = true)
            BarisNominal("Terbayar", formatRupiah(ringkasan.totalTerbayar))
            BarisNominal("Total tagihan", formatRupiah(ringkasan.totalTagihan))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagihanSayaCard(
    tagihan: TagihanSaya,
    onUnggah: (paymentId: Int) -> Unit,
    onLihat: (paymentId: Int) -> Unit,
) {
    val abuAbu = MaterialTheme.colorScheme.onSurfaceVariant
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    tagihan.periode,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                StatusBayarBadge(tagihan.status)
            }
            Text(formatRupiah(tagihan.nominal), style = MaterialTheme.typography.titleLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Jatuh tempo ${tagihan.jatuhTempo.formatTanggal()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = abuAbu,
                )
                if (tagihan.terlambat) WarnaBadge("Terlambat", StatusBayar.BELUM_BAYAR)
            }
            if (tagihan.status == StatusBayar.LUNAS) {
                val info = listOfNotNull(tagihan.metode?.label, tagihan.tanggal?.formatTanggal())
                if (info.isNotEmpty()) {
                    Text(
                        "Dibayar: ${info.joinToString(" · ")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = abuAbu,
                    )
                }
            } else if (tagihan.alasanTolak != null) {
                ErrorBanner("Pembayaran belum diterima. Alasan: ${tagihan.alasanTolak}")
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (tagihan.status) {
                    StatusBayar.BELUM_BAYAR ->
                        Button({ onUnggah(tagihan.paymentId) }) { Text("Unggah Bukti") }
                    StatusBayar.MENUNGGU_VERIFIKASI ->
                        OutlinedButton({ onUnggah(tagihan.paymentId) }) { Text("Ganti Bukti") }
                    StatusBayar.LUNAS -> Unit
                }
                if (tagihan.adaBukti) {
                    LinkButton("Lihat Bukti", onClick = { onLihat(tagihan.paymentId) })
                }
            }
        }
    }
}

/** Pratinjau foto sebelum dikirim, sekaligus kemajuan dan kegagalan pengirimannya. */
@Composable
private fun UnggahDialog(
    unggahan: Unggahan,
    tagihan: TagihanSaya?,
    onKirim: () -> Unit,
    onPilihLain: () -> Unit,
    onBatal: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onBatal, // diabaikan ViewModel selama mengirim
        title = { Text("Kirim bukti ini?") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (tagihan != null) {
                    Text("Iuran ${tagihan.periode} · ${formatRupiah(tagihan.nominal)}")
                }
                Box(Modifier.fillMaxWidth().height(280.dp), Alignment.Center) {
                    if (unggahan.jpeg == null) {
                        CircularProgressIndicator()
                    } else {
                        AsyncImage(
                            model = unggahan.jpeg,
                            contentDescription = "Pratinjau bukti pembayaran",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                unggahan.progres?.let { ProgresKirim(it) }
                unggahan.error?.let { ErrorBanner(it) }
                if (!unggahan.isMengirim) {
                    LinkButton("Pilih foto lain", onClick = onPilihLain)
                }
            }
        },
        confirmButton = {
            LinkButton(
                if (unggahan.error == null) "Kirim" else "Coba Lagi",
                onClick = onKirim,
                enabled = unggahan.jpeg != null && !unggahan.isMengirim,
            )
        },
        dismissButton = {
            LinkButton("Batal", onClick = onBatal, enabled = !unggahan.isMengirim)
        },
    )
}

@Composable
private fun ProgresKirim(progres: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (progres < 1f) {
            LinearProgressIndicator(progress = { progres }, modifier = Modifier.fillMaxWidth())
            Text("Mengirim ${(progres * 100).roundToInt()}%")
        } else {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("Menunggu jawaban server…")
        }
    }
}
