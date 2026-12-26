package com.zaknis.courthub.util

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Halaman<T>(val items: List<T>, val adaBerikutnya: Boolean)

data class DaftarState<T>(
    val items: List<T> = emptyList(),
    /** null = tidak sedang memuat. */
    val pemuatan: Pemuatan? = Pemuatan.AWAL,
    val adaBerikutnya: Boolean = false,
    val error: String? = null,
    val errorBerikutnya: String? = null,
)

/**
 * Memuat daftar halaman demi halaman untuk ViewModel.
 *
 * @param kunci pembeda item, supaya item tidak tampil dua kali kalau urutannya bergeser di antara
 * dua halaman.
 * @param onGagalPerbarui dipanggil kalau gagal memperbarui daftar yang sudah tampil. Data lamanya
 * dipertahankan, jadi cukup beri tahu lewat Snackbar.
 */
class DaftarBerhalaman<T>(
    private val scope: CoroutineScope,
    private val kunci: (T) -> Any,
    private val onGagalPerbarui: (Resource.Error) -> Unit,
    private val ambilHalaman: suspend (page: Int) -> Resource<Halaman<T>>,
) {
    private val _state = MutableStateFlow(DaftarState<T>())
    val state: StateFlow<DaftarState<T>> = _state.asStateFlow()

    private var job: Job? = null

    /** Halaman terakhir yang sudah dimuat, 0 = belum ada. */
    private var halaman = 0

    fun muat(diminta: Pemuatan) {
        val pemuatan = if (halaman == 0) Pemuatan.AWAL else diminta
        job?.cancel()
        if (pemuatan == Pemuatan.AWAL) halaman = 0
        _state.update {
            it.copy(
                items = if (pemuatan == Pemuatan.AWAL) emptyList() else it.items,
                pemuatan = pemuatan,
                error = null,
                errorBerikutnya = null,
            )
        }
        job = scope.launch {
            when (pemuatan) {
                Pemuatan.AWAL, Pemuatan.SEGARKAN -> ambil(1..1, pemuatan)
                Pemuatan.DIAM -> ambil(1..halaman, pemuatan)
                Pemuatan.HALAMAN_BERIKUTNYA -> ambil(halaman + 1..halaman + 1, pemuatan)
            }
        }
    }

    fun muatBerikutnya() {
        val state = _state.value
        if (state.pemuatan == null && state.adaBerikutnya) muat(Pemuatan.HALAMAN_BERIKUTNYA)
    }

    private suspend fun ambil(pages: IntRange, pemuatan: Pemuatan) {
        val berikutnya = pemuatan == Pemuatan.HALAMAN_BERIKUTNYA
        var items = if (berikutnya) _state.value.items else emptyList()
        var terakhir = pages.first
        var adaBerikutnya = false
        for (page in pages) {
            when (val result = ambilHalaman(page)) {
                is Resource.Success -> {
                    items = (items + result.data.items).distinctBy(kunci)
                    terakhir = page
                    adaBerikutnya = result.data.adaBerikutnya
                }
                is Resource.Error -> return gagal(result, berikutnya)
            }
            if (!adaBerikutnya) break
        }
        halaman = terakhir
        _state.value = DaftarState(items, pemuatan = null, adaBerikutnya = adaBerikutnya)
    }

    private fun gagal(result: Resource.Error, berikutnya: Boolean) {
        val diperbarui = !berikutnya && halaman > 0
        _state.update {
            it.copy(
                pemuatan = null,
                error = result.message.takeIf { !berikutnya && !diperbarui },
                errorBerikutnya = result.message.takeIf { berikutnya },
            )
        }
        if (diperbarui) onGagalPerbarui(result)
    }
}
