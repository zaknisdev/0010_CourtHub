package com.zaknis.courthub.ui.screen.beranda

import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardState<out T>(
    /** null = belum pernah berhasil dimuat. */
    val data: T? = null,
    val pemuatan: Pemuatan? = Pemuatan.AWAL,
    /** Bisa terisi bersama [data]: pembaruan gagal, data lama tetap tampil. */
    val error: String? = null,
)

/** Pemuatan dashboard yang sama untuk kedua peran. */
class PemuatDashboard<T : Any>(
    private val scope: CoroutineScope,
    private val ambil: suspend () -> Resource<T>,
) {
    private val _state = MutableStateFlow(DashboardState<T>())
    val state: StateFlow<DashboardState<T>> = _state.asStateFlow()

    private var job: Job? = null

    fun muat(diminta: Pemuatan) {
        job?.cancel()
        _state.update {
            it.copy(
                pemuatan = if (it.data == null) Pemuatan.AWAL else diminta,
                // Pada pemuatan diam error lama dibiarkan supaya tampilannya tidak berkedip.
                error = it.error.takeIf { _ -> it.data != null && diminta == Pemuatan.DIAM },
            )
        }
        job = scope.launch {
            val result = ambil()
            _state.update {
                when (result) {
                    is Resource.Success -> DashboardState(result.data, pemuatan = null)
                    is Resource.Error -> it.copy(pemuatan = null, error = result.message)
                }
            }
        }
    }
}
