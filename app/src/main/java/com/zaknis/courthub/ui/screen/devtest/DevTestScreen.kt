package com.zaknis.courthub.ui.screen.devtest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

// TODO(H3): layar sementara untuk menguji lapisan jaringan & token (H2).
//  Ganti dengan Splash/Login lalu hapus package devtest.
@Composable
fun DevTestScreen(viewModel: DevTestViewModel = viewModel(factory = DevTestViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val enabled = !state.isLoading

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Tes API", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = state.serverUrl,
                onValueChange = viewModel::onServerUrlChange,
                label = { Text("Alamat server") },
                supportingText = { Text("Contoh HP fisik: http://192.168.1.5:3000") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = viewModel::saveServerUrl, enabled = enabled) { Text("Simpan") }
                OutlinedButton(onClick = viewModel::checkServer, enabled = enabled) {
                    Text("Cek Server")
                }
            }

            HorizontalDivider()

            OutlinedTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = viewModel::login, enabled = enabled) { Text("Login") }
                OutlinedButton(onClick = viewModel::me, enabled = enabled) { Text("Me") }
                OutlinedButton(onClick = viewModel::logout, enabled = enabled) { Text("Logout") }
            }

            if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())

            Card(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Hasil terakhir", style = MaterialTheme.typography.titleMedium)
                    Text(state.result)
                    HorizontalDivider()
                    Text("Token tersimpan: ${if (state.isTokenSaved) "YA" else "TIDAK"}")
                    state.savedUser?.let { Text("User tersimpan: $it") }
                    if (state.isSessionExpired) {
                        Text("Sesi berakhir", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
