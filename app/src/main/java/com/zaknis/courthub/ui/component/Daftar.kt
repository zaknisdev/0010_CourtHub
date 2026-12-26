package com.zaknis.courthub.ui.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.util.Pemuatan
import kotlinx.coroutines.flow.first

/** Halaman berikutnya mulai dimuat saat tersisa sekian item di bawah layar. */
private const val JARAK_MUAT = 5

@Composable
fun SearchField(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = "Hapus pencarian")
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        // Hasil sudah muncul saat mengetik, jadi tombol Cari cukup menutup keyboard.
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    )
}

/** Baris chip filter yang bisa digeser ke samping. */
@Composable
fun ChipRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
fun TambahFab(label: String, onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        text = { Text(label) },
        // Teks ExtendedFloatingActionButton diabaikan pembaca layar, jadi label ada di ikon.
        icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = label) },
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    )
}

/**
 * Memanggil [onMuat] saat daftar mendekati akhir.
 *
 * @param pemuatan ikut memicu ulang: kalau satu halaman belum memenuhi layar, halaman berikutnya
 * langsung dimuat begitu yang sebelumnya selesai.
 * @param isGagal setelah gagal, tunggu pengguna menekan Coba Lagi supaya tidak mencoba terus.
 */
@Composable
fun MuatSaatDekatBawah(
    listState: LazyListState,
    pemuatan: Pemuatan?,
    isGagal: Boolean,
    onMuat: () -> Unit,
) {
    val muatTerbaru by rememberUpdatedState(onMuat)
    LaunchedEffect(listState, pemuatan, isGagal) {
        if (pemuatan != null || isGagal) return@LaunchedEffect
        // Tunggu daftar yang baru selesai digambar; layoutInfo saat ini masih milik daftar lama.
        withFrameNanos {}
        snapshotFlow { listState.layoutInfo.isDekatBawah() }.first { it }
        muatTerbaru()
    }
}

private fun LazyListLayoutInfo.isDekatBawah(): Boolean {
    val terakhir = visibleItemsInfo.lastOrNull()?.index ?: return false
    return terakhir >= totalItemsCount - 1 - JARAK_MUAT
}
