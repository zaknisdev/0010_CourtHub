package com.zaknis.courthub.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import kotlinx.coroutines.flow.drop

/** Kolom form yang bisa di-scroll, tetap terlihat saat keyboard muncul, dan tidak melebar di tablet. */
@Composable
fun FormColumn(contentPadding: PaddingValues, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

/**
 * Label untuk isian ber-[warnaIsian]. Material melubangi latar isian di sekitar label yang sudah
 * naik, jadi setengah bawahnya ditutup lagi supaya tidak terlihat sebagai kotak lain warna.
 */
@Composable
fun LabelIsian(teks: String) {
    val latar = MaterialTheme.colorScheme.surfaceContainerHigh
    Text(
        teks,
        Modifier.drawBehind {
            val jarak = 4.dp.toPx()
            drawRect(
                latar,
                Offset(-jarak, size.height / 2),
                Size(size.width + jarak * 2, size.height / 2),
            )
        },
    )
}

/** Isian berlatar putih dengan garis tipis; garisnya baru menonjol saat aktif atau salah. */
@Composable
fun warnaIsian(): TextFieldColors {
    val latar = MaterialTheme.colorScheme.surfaceContainerHigh
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = latar,
        unfocusedContainerColor = latar,
        errorContainerColor = latar,
        disabledContainerColor = latar,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
    )
}

/** @param keterangan teks bantuan di bawah field, digantikan [error] kalau ada. */
@Composable
fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    capitalization: KeyboardCapitalization = if (keyboardType == KeyboardType.Text) {
        KeyboardCapitalization.Sentences
    } else {
        KeyboardCapitalization.Unspecified
    },
    keterangan: String? = null,
    prefix: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { LabelIsian(label) },
        prefix = prefix?.let { { Text(it) } },
        isError = error != null,
        supportingText = (error ?: keterangan)?.let { { Text(it) } },
        visualTransformation = visualTransformation,
        enabled = enabled,
        singleLine = true,
        colors = warnaIsian(),
        keyboardOptions = KeyboardOptions(
            capitalization = capitalization,
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Field yang nilainya dipilih lewat dialog, bukan diketik. */
@Composable
fun PickerField(
    value: String,
    label: String,
    @DrawableRes icon: Int,
    error: String?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keterangan = listOfNotNull(
        label,
        value.ifEmpty { stringResource(R.string.umum_belum_diisi) },
        error,
    ).joinToString(", ")
    Box(modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { LabelIsian(label) },
            trailingIcon = { Icon(painterResource(icon), contentDescription = null) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            enabled = enabled,
            singleLine = true,
            colors = warnaIsian(),
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { canFocus = false }
                .clearAndSetSemantics {},
        )
        // Text field menelan sentuhan, jadi klik ditangkap lapisan di atasnya.
        Box(
            Modifier
                .matchParentSize()
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = keterangan }
        )
    }
}

/** Field password dengan tombol tampilkan/sembunyikan. */
@Composable
fun PasswordField(
    state: TextFieldState,
    label: String,
    error: String?,
    enabled: Boolean,
    onEdited: () -> Unit,
    imeAction: ImeAction = ImeAction.Next,
    onSubmit: (() -> Unit)? = null,
) {
    var visible by remember { mutableStateOf(false) }
    val currentOnEdited by rememberUpdatedState(onEdited)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.drop(1).collect { currentOnEdited() }
    }

    OutlinedSecureTextField(
        state = state,
        label = { LabelIsian(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        enabled = enabled,
        textObfuscationMode =
            if (visible) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    painter = painterResource(
                        if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility
                    ),
                    contentDescription =
                        stringResource(
                            if (visible) {
                                R.string.umum_sembunyikan_password
                            } else {
                                R.string.umum_tampilkan_password
                            },
                        ),
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = imeAction,
        ),
        colors = warnaIsian(),
        onKeyboardAction = { default -> if (onSubmit != null) onSubmit() else default() },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun LoadingButton(
    text: String,
    isLoading: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = LocalContentColor.current,
            )
        } else {
            Text(text)
        }
    }
}

/** TextButton dengan warna oranye yang cukup kontras untuk teks kecil. */
@Composable
fun LinkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.secondary
        ),
    ) { Text(text) }
}

@Composable
fun ErrorBanner(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(message, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}
