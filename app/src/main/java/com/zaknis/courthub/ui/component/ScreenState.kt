package com.zaknis.courthub.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier, Alignment.Center) { CircularProgressIndicator() }
}

/** Tidak ada data, dengan satu tombol opsional. */
@Composable
fun EmptyState(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) = PesanTengah(message, R.drawable.ic_basketball, modifier, actionLabel, onAction)

/** Gagal memuat data. */
@Composable
fun ErrorState(message: String, onCobaLagi: () -> Unit, modifier: Modifier = Modifier) =
    PesanTengah(
        message,
        R.drawable.ic_warning,
        modifier,
        stringResource(R.string.umum_coba_lagi),
        onCobaLagi,
    )

@Composable
private fun PesanTengah(
    message: String,
    @DrawableRes icon: Int,
    modifier: Modifier,
    actionLabel: String?,
    onAction: () -> Unit,
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IkonKotak(icon, Nada.ORANYE, ukuran = 64.dp)
        Text(
            message,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null) OutlinedButton(onClick = onAction) { Text(actionLabel) }
    }
}
