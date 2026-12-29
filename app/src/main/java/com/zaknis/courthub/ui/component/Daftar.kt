package com.zaknis.courthub.ui.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.util.DaftarState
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
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.umum_hapus_pencarian),
                    )
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = warnaIsian(),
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
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = CircleShape,
        colors = warnaChip(),
    )
}

/** Chip putih seperti kartu, supaya terlihat bisa ditekan. */
@Composable
fun warnaChip() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
)

/** Chip filter yang membuka menu pilihan. null = tanpa filter. */
@Composable
fun <T : Any> PilihanChip(
    label: String,
    labelSemua: String,
    pilihan: List<T>,
    selected: T?,
    teks: (T) -> String,
    onSelect: (T?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun Item(label: String, value: T?) = DropdownMenuItem(
        text = { Text(label) },
        onClick = {
            expanded = false
            onSelect(value)
        },
    )

    Box {
        FilterChip(
            selected = selected != null,
            onClick = { expanded = true },
            label = { Text(label) },
            trailingIcon = {
                Icon(
                    painterResource(R.drawable.ic_arrow_drop_down),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
            shape = CircleShape,
            colors = warnaChip(),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Item(labelSemua, null)
            pilihan.forEach { Item(teks(it), it) }
        }
    }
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

/**
 * Isi [DaftarBerhalaman] beserta status memuat, kosong, dan gagalnya. Pasangkan dengan
 * [MuatSaatDekatBawah] di luar LazyColumn.
 */
fun <T> LazyListScope.isiDaftar(
    state: DaftarState<T>,
    kunci: (T) -> Any,
    pesanKosong: String,
    onCobaLagi: () -> Unit,
    onMuatBerikutnya: () -> Unit,
    isi: @Composable (T) -> Unit,
) {
    val lebar = Modifier.fillMaxWidth().padding(vertical = 24.dp)
    when {
        state.items.isNotEmpty() -> items(state.items, key = kunci) { isi(it) }
        state.error != null -> item { ErrorState(state.error, onCobaLagi, lebar) }
        state.pemuatan == Pemuatan.AWAL -> item { LoadingState(lebar) }
        else -> item { EmptyState(pesanKosong, lebar) }
    }
    if (state.pemuatan == Pemuatan.HALAMAN_BERIKUTNYA) {
        item { LoadingState(Modifier.fillMaxWidth().padding(12.dp)) }
    }
    state.errorBerikutnya?.let {
        item { ErrorState(it, onMuatBerikutnya, Modifier.fillMaxWidth()) }
    }
}

private fun LazyListLayoutInfo.isDekatBawah(): Boolean {
    val terakhir = visibleItemsInfo.lastOrNull()?.index ?: return false
    return terakhir >= totalItemsCount - 1 - JARAK_MUAT
}
