package com.zaknis.courthub.ui.screen.notifikasi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.Notifikasi
import com.zaknis.courthub.data.model.TipeNotifikasi
import com.zaknis.courthub.data.repository.NotificationRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.DaftarBerhalaman
import com.zaknis.courthub.util.DaftarState
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val JEDA_URUNG_MS = 5_000L

data class NotificationUiState(
    val hanyaBelumDibaca: Boolean = false,
    /** null = semua tipe. */
    val tipe: TipeNotifikasi? = null,
    val adaBelumDibaca: Boolean = false,
    val isMenandaiSemua: Boolean = false,
    /** Sudah ditandai di sini, daftar dari server belum tentu ikut diperbarui. */
    val dibaca: Set<Int> = emptySet(),
    /** Sudah digeser hapus, termasuk yang masih bisa diurungkan. */
    val dihapus: Set<Int> = emptySet(),
    /** Penghapusan terakhir yang masih bisa diurungkan. */
    val bisaDiurungkan: Int? = null,
    val pesan: String? = null,
)

/** @param appScope penghapusan tetap dikirim walaupun layar ditutup sebelum jedanya habis. */
class NotificationViewModel(
    private val repository: NotificationRepository,
    private val tutupNotifikasiSistem: (id: Int) -> Unit,
    private val appScope: CoroutineScope,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationUiState())
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    private val daftar = DaftarBerhalaman<Notifikasi>(
        scope = viewModelScope,
        kunci = { it.id },
        onGagalPerbarui = { error -> _uiState.update { it.copy(pesan = error.pesanAksi()) } },
        ambilHalaman = { page ->
            with(_uiState.value) { repository.daftar(page, tipe, hanyaBelumDibaca) }
        },
    )

    val notifikasi: StateFlow<DaftarState<Notifikasi>> =
        combine(daftar.state, _uiState) { daftar, state ->
            daftar.copy(
                items = daftar.items.filter { it.id !in state.dihapus }
                    .map { if (it.id in state.dibaca) it.copy(dibaca = true) else it },
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, DaftarState())

    private val hapusJobs = mutableMapOf<Int, Job>()

    init {
        viewModelScope.launch {
            var sebelumnya = repository.belumDibaca.value
            repository.belumDibaca.collect { jumlah ->
                _uiState.update { it.copy(adaBelumDibaca = jumlah > 0) }
                // Sinkronisasi menemukan notifikasi baru selagi layar ini terbuka.
                if (jumlah > sebelumnya) daftar.muat(Pemuatan.DIAM)
                sebelumnya = jumlah
            }
        }
    }

    fun onTampil() = muat(Pemuatan.DIAM)

    fun segarkan() = muat(Pemuatan.SEGARKAN)

    fun cobaLagi() = muat(Pemuatan.AWAL)

    private fun muat(pemuatan: Pemuatan) {
        daftar.muat(pemuatan)
        viewModelScope.launch { repository.segarkanBelumDibaca() }
    }

    fun muatBerikutnya() = daftar.muatBerikutnya()

    fun pilihTab(hanyaBelumDibaca: Boolean) {
        if (hanyaBelumDibaca == _uiState.value.hanyaBelumDibaca) return
        _uiState.update { it.copy(hanyaBelumDibaca = hanyaBelumDibaca) }
        daftar.muat(Pemuatan.AWAL)
    }

    fun pilihTipe(tipe: TipeNotifikasi?) {
        _uiState.update { it.copy(tipe = tipe) }
        daftar.muat(Pemuatan.AWAL)
    }

    fun tandaiDibaca(notifikasi: Notifikasi) {
        if (notifikasi.dibaca) return
        val id = notifikasi.id
        _uiState.update { it.copy(dibaca = it.dibaca + id) }
        viewModelScope.launch {
            val result = repository.tandaiDibaca(id)
            if (result is Resource.Success) {
                tutupNotifikasiSistem(id)
                // Di tab Belum dibaca, isi halaman di server ikut bergeser.
                if (_uiState.value.hanyaBelumDibaca) daftar.muat(Pemuatan.DIAM)
            } else {
                _uiState.update { it.copy(dibaca = it.dibaca - id, pesan = result.pesanAksi()) }
            }
        }
    }

    /** Mengikuti filter tipe yang sedang dipilih. */
    fun tandaiSemuaDibaca() {
        val state = _uiState.value
        if (state.isMenandaiSemua) return
        _uiState.update { it.copy(isMenandaiSemua = true) }
        viewModelScope.launch {
            val result = repository.tandaiSemuaDibaca(state.tipe)
            _uiState.update { it.copy(isMenandaiSemua = false, pesan = result.pesanAksi()) }
            if (result is Resource.Success) {
                daftar.state.value.items.forEach { tutupNotifikasiSistem(it.id) }
                daftar.muat(Pemuatan.DIAM)
            }
        }
    }

    /** Hilang dari daftar sekarang, baru dihapus di server setelah [JEDA_URUNG_MS]. */
    fun hapus(id: Int) {
        if (id in _uiState.value.dihapus) return
        _uiState.update { it.copy(dihapus = it.dihapus + id, bisaDiurungkan = id) }
        hapusJobs[id] = appScope.launch(Dispatchers.Main) {
            delay(JEDA_URUNG_MS)
            hapusJobs.remove(id)
            tutupUrung(id)
            val result = repository.hapus(id)
            // 404 = sudah dihapus dari perangkat lain.
            if (result is Resource.Error && result.code != 404) {
                _uiState.update { it.copy(dihapus = it.dihapus - id, pesan = result.pesanAksi()) }
            } else {
                tutupNotifikasiSistem(id)
                // Halaman di server bergeser, jadi dimuat ulang supaya tidak ada yang terlewat.
                daftar.muat(Pemuatan.DIAM)
            }
        }
    }

    fun urungkan(id: Int) {
        val job = hapusJobs.remove(id) ?: return
        job.cancel()
        tutupUrung(id)
        _uiState.update { it.copy(dihapus = it.dihapus - id) }
    }

    private fun tutupUrung(id: Int) = _uiState.update {
        if (it.bisaDiurungkan == id) it.copy(bisaDiurungkan = null) else it
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                NotificationViewModel(
                    repository = appContainer.notificationRepository,
                    tutupNotifikasiSistem = appContainer.systemNotifier::tutup,
                    appScope = appContainer.appScope,
                )
            }
        }
    }
}
