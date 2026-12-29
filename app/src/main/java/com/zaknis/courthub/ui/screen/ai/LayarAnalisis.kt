package com.zaknis.courthub.ui.screen.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zaknis.courthub.R
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.ai.AiErrorView
import com.zaknis.courthub.ui.component.ai.AiLabelBanner
import com.zaknis.courthub.ui.component.ai.AiLoading
import com.zaknis.courthub.ui.component.ai.AiMetaRow
import com.zaknis.courthub.ui.component.ai.HasilView

/**
 * Kerangka layar analisis: label AI, hasil terakhir, dan tombol buat atau perbarui.
 *
 * @param nama untuk tombol, mis. "Evaluasi" menjadi "Buat Evaluasi".
 * @param bisaDibuat false = pilihan belum lengkap, tombolnya disembunyikan.
 * @param atas isi sebelum hasil, mis. pilihan pemain.
 * @param bawah isi setelah hasil.
 */
@Composable
fun LayarAnalisis(
    judul: String,
    nama: String,
    pesanKosong: String,
    pemuat: PemuatAnalisis,
    onBack: () -> Unit,
    onPesan: (String) -> Unit,
    bisaDibuat: Boolean = true,
    atas: @Composable ColumnScope.() -> Unit = {},
    bawah: @Composable ColumnScope.() -> Unit = {},
) {
    val state by pemuat.state.collectAsStateWithLifecycle()
    var showPaksa by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            pemuat.onPesanTampil()
        }
    }

    Scaffold(
        topBar = {
            BackTopBar(judul, onBack) {
                if (state.hasil != null) {
                    MenuPaksa(enabled = !state.isMembuat, onPaksa = { showPaksa = true })
                }
            }
        },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            val hasil = state.hasil.takeUnless { state.isMembuat }
            if (hasil != null) AiLabelBanner(hasil.label)
            KolomAnalisis {
                atas()
                val errorMuat = state.errorMuat
                val error = state.error
                when {
                    state.isMemuat -> LoadingState(Modifier.fillMaxWidth().padding(32.dp))
                    state.isMembuat -> AiLoading()
                    errorMuat != null ->
                        ErrorState(errorMuat, pemuat::cobaLagi, Modifier.fillMaxWidth())
                    else -> {
                        if (error != null) AiErrorView(error, hasil != null, pemuat::cobaLagi)
                        if (hasil == null && error == null) {
                            EmptyState(pesanKosong, Modifier.fillMaxWidth())
                        }
                        AiMetaRow(hasil, state.kuota)
                        if (bisaDibuat) {
                            LoadingButton(
                                if (hasil == null) {
                                    stringResource(R.string.ai_buat, nama)
                                } else {
                                    stringResource(R.string.ai_perbarui, nama)
                                },
                                isLoading = false,
                                onClick = { pemuat.buat(paksa = false) },
                            )
                        }
                        if (hasil != null) HasilView(hasil)
                    }
                }
                bawah()
            }
        }
    }

    if (showPaksa) {
        AlertDialog(
            onDismissRequest = { showPaksa = false },
            title = { Text(stringResource(R.string.ai_paksa_buat_ulang_tanya)) },
            text = {
                Text(stringResource(R.string.ai_akan_memakai_1_kuota_walaupun))
            },
            confirmButton = {
                LinkButton(stringResource(R.string.ai_buat_ulang), onClick = {
                    showPaksa = false
                    pemuat.buat(paksa = true)
                })
            },
            dismissButton = {
                LinkButton(stringResource(R.string.umum_batal), onClick = { showPaksa = false })
            },
        )
    }
}

@Composable
internal fun KolomAnalisis(isi: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = isi,
        )
    }
}

@Composable
private fun MenuPaksa(enabled: Boolean, onPaksa: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
            Icon(
                painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.umum_menu_lainnya),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.ai_paksa_buat_ulang)) },
                onClick = {
                    expanded = false
                    onPaksa()
                },
            )
        }
    }
}
