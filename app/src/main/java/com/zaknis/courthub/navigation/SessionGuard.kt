package com.zaknis.courthub.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zaknis.courthub.data.local.UserSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private sealed interface Sesi {
    data object Memuat : Sesi
    data class Dimuat(val user: UserSummary?) : Sesi
}

/**
 * Hanya menampilkan [content] kalau ada user yang login dan rolenya sesuai.
 *
 * @param role role yang diizinkan, null = semua role.
 * @param izin syarat tambahan, mis. hanya untuk data miliknya sendiri.
 */
@Composable
fun SessionGuard(
    currentUser: Flow<UserSummary?>,
    role: String?,
    onBelumLogin: () -> Unit,
    onRoleTidakSesuai: () -> Unit,
    izin: (UserSummary) -> Boolean = { true },
    content: @Composable () -> Unit,
) {
    val sesiFlow = remember(currentUser) { currentUser.map<_, Sesi> { Sesi.Dimuat(it) } }
    val sesi by sesiFlow.collectAsStateWithLifecycle(initialValue = Sesi.Memuat)

    val user = when (val s = sesi) {
        Sesi.Memuat -> return
        is Sesi.Dimuat -> s.user
    }
    when {
        user == null -> LaunchedEffect(Unit) { onBelumLogin() }
        (role != null && user.role != role) || !izin(user) ->
            LaunchedEffect(Unit) { onRoleTidakSesuai() }
        else -> content()
    }
}
