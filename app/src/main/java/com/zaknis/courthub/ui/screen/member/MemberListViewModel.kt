package com.zaknis.courthub.ui.screen.member

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.remote.dto.MemberDto
import com.zaknis.courthub.data.remote.dto.MemberStatus
import com.zaknis.courthub.data.repository.MemberRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val DEBOUNCE_CARI_MS = 400L

enum class MemberTab { ANGGOTA, PENDAFTAR }

data class MemberFilter(
    val q: String = "",
    val posisi: String? = null,
    val status: String? = null,
    val angkatan: Int? = null,
) {
    /** Filter posisi dan status hanya ada di tab Anggota. */
    fun isAktif(tab: MemberTab): Boolean =
        q.isNotBlank() || angkatan != null ||
            (tab == MemberTab.ANGGOTA && (posisi != null || status != null))
}

enum class Pemuatan {
    /** Daftar dikosongkan dan dimuat dari halaman pertama. */
    AWAL,

    /** Tarik untuk memuat ulang. */
    SEGARKAN,

    /** Memuat ulang semua halaman yang sudah terbuka tanpa indikator, posisi scroll tetap. */
    DIAM,

    HALAMAN_BERIKUTNYA,
}

data class MemberListUiState(
    val tab: MemberTab = MemberTab.ANGGOTA,
    val filter: MemberFilter = MemberFilter(),
    val items: List<MemberDto> = emptyList(),
    /** null = tidak sedang memuat. */
    val pemuatan: Pemuatan? = Pemuatan.AWAL,
    val adaHalamanBerikutnya: Boolean = false,
    val error: String? = null,
    val errorHalamanBerikutnya: String? = null,
    val jumlahPendaftar: Int = 0,
    /** Pendaftar yang sedang disetujui/ditolak. */
    val idDiproses: Set<Int> = emptySet(),
    val pesan: String? = null,
)

class MemberListViewModel(private val repository: MemberRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(MemberListUiState())
    val uiState: StateFlow<MemberListUiState> = _uiState.asStateFlow()

    private var muatJob: Job? = null
    private var cariJob: Job? = null
    private var jumlahJob: Job? = null

    /** Halaman terakhir yang sudah dimuat, 0 = belum ada. */
    private var halaman = 0

    /** Dipanggil setiap layar tampil, termasuk saat kembali dari detail atau form. */
    fun onTampil() = muat(Pemuatan.DIAM)

    fun segarkan() = muat(Pemuatan.SEGARKAN)

    fun cobaLagi() = muat(Pemuatan.AWAL)

    fun pilihTab(tab: MemberTab) {
        if (tab == _uiState.value.tab) return
        _uiState.update { it.copy(tab = tab) }
        muat(Pemuatan.AWAL)
    }

    fun cari(q: String) {
        _uiState.update { it.copy(filter = it.filter.copy(q = q.take(100))) }
        cariJob?.cancel()
        cariJob = viewModelScope.launch {
            delay(DEBOUNCE_CARI_MS)
            muat(Pemuatan.AWAL)
        }
    }

    /** Memilih nilai yang sedang aktif berarti melepas filternya. */
    fun pilihPosisi(posisi: String) =
        ubahFilter { it.copy(posisi = posisi.takeIf { p -> p != it.posisi }) }

    fun pilihStatus(status: String) =
        ubahFilter { it.copy(status = status.takeIf { s -> s != it.status }) }

    fun pilihAngkatan(angkatan: Int?) = ubahFilter { it.copy(angkatan = angkatan) }

    fun resetFilter() = ubahFilter { MemberFilter() }

    private fun ubahFilter(change: (MemberFilter) -> MemberFilter) {
        _uiState.update { it.copy(filter = change(it.filter)) }
        muat(Pemuatan.AWAL)
    }

    fun muatHalamanBerikutnya() {
        val state = _uiState.value
        // Selama debounce, filter di state belum sama dengan filter milik daftar yang tampil.
        if (state.pemuatan != null || !state.adaHalamanBerikutnya || cariJob?.isActive == true) return
        muat(Pemuatan.HALAMAN_BERIKUTNYA)
    }

    private fun muat(diminta: Pemuatan) {
        val pemuatan = if (halaman == 0) Pemuatan.AWAL else diminta
        val berikutnya = pemuatan == Pemuatan.HALAMAN_BERIKUTNYA
        cariJob?.cancel()
        muatJob?.cancel()
        if (pemuatan == Pemuatan.AWAL) halaman = 0
        _uiState.update {
            it.copy(
                pemuatan = pemuatan,
                items = if (pemuatan == Pemuatan.AWAL) emptyList() else it.items,
                error = null,
                errorHalamanBerikutnya = null,
            )
        }
        if (!berikutnya) muatJumlahPendaftar()
        muatJob = viewModelScope.launch {
            val hasil = when (pemuatan) {
                Pemuatan.AWAL, Pemuatan.SEGARKAN -> ambil(dari = 1, sampai = 1)
                Pemuatan.DIAM -> ambil(dari = 1, sampai = halaman)
                Pemuatan.HALAMAN_BERIKUTNYA -> ambil(
                    dari = halaman + 1,
                    sampai = halaman + 1,
                    sebelumnya = _uiState.value.items,
                )
            }
            when (hasil) {
                is Resource.Success -> {
                    halaman = hasil.data.halaman
                    _uiState.update {
                        it.copy(
                            pemuatan = null,
                            items = hasil.data.items,
                            adaHalamanBerikutnya = hasil.data.adaBerikutnya,
                        )
                    }
                }
                is Resource.Error -> _uiState.update {
                    when {
                        berikutnya ->
                            it.copy(pemuatan = null, errorHalamanBerikutnya = hasil.message)
                        // Data lama tetap ditampilkan, cukup beri tahu kalau gagal diperbarui.
                        halaman > 0 -> it.copy(pemuatan = null, pesan = hasil.pesanAksi())
                        else -> it.copy(pemuatan = null, error = hasil.message)
                    }
                }
            }
        }
    }

    private class Hasil(
        val items: List<MemberDto>,
        val halaman: Int,
        val adaBerikutnya: Boolean,
    )

    /**
     * Mengambil halaman [dari]..[sampai]. Berlanjut melewati [sampai] kalau belum ada isi baru,
     * karena satu halaman bisa saja seluruhnya pendaftar yang disaring dari tab Anggota.
     */
    private suspend fun ambil(
        dari: Int,
        sampai: Int,
        sebelumnya: List<MemberDto> = emptyList(),
    ): Resource<Hasil> {
        val (tab, filter) = _uiState.value
        val isAnggota = tab == MemberTab.ANGGOTA
        var items = sebelumnya
        var page = dari
        while (true) {
            val result = repository.list(
                page = page,
                q = filter.q,
                posisi = filter.posisi.takeIf { isAnggota },
                angkatan = filter.angkatan,
                status = if (isAnggota) filter.status else MemberStatus.MENUNGGU,
            )
            val data = when (result) {
                is Resource.Success -> result.data
                is Resource.Error -> return result
            }
            // Backend hanya bisa menyaring satu status, sedangkan tab Anggota berisi dua
            // (AKTIF dan NONAKTIF), jadi pendaftar disaring di sini.
            val baru = data.items.filter { !isAnggota || it.status != MemberStatus.MENUNGGU }
            // Anggota bisa muncul dua kali kalau urutannya bergeser di antara dua halaman.
            items = (items + baru).distinctBy { it.id }

            val adaBerikutnya = page < data.pagination.totalPages
            if (!adaBerikutnya || (page >= sampai && items.size > sebelumnya.size)) {
                return Resource.Success(Hasil(items, page, adaBerikutnya), "")
            }
            page++
        }
    }

    /** Jumlah semua pendaftar, tidak terpengaruh pencarian dan filter. */
    private fun muatJumlahPendaftar() {
        jumlahJob?.cancel()
        jumlahJob = viewModelScope.launch {
            val result = repository.list(page = 1, limit = 1, status = MemberStatus.MENUNGGU)
            if (result is Resource.Success) {
                _uiState.update { it.copy(jumlahPendaftar = result.data.pagination.total) }
            }
        }
    }

    fun setujui(id: Int) = proses(id) { repository.approve(id) }

    fun tolak(id: Int, alasan: String) = proses(id) { repository.reject(id, alasan) }

    private fun proses(id: Int, aksi: suspend () -> Resource<MemberDto>) {
        if (id in _uiState.value.idDiproses) return
        _uiState.update { it.copy(idDiproses = it.idDiproses + id) }
        viewModelScope.launch {
            val result = aksi()
            _uiState.update {
                it.copy(
                    idDiproses = it.idDiproses - id,
                    items = if (result is Resource.Success && it.tab == MemberTab.PENDAFTAR) {
                        it.items.filterNot { item -> item.id == id }
                    } else {
                        it.items
                    },
                    pesan = result.pesanAksi(),
                )
            }
            // Ditolak server biasanya berarti sudah diproses Pengurus lain, jadi daftar ikut diperbarui.
            if (result !is Resource.Error || result.code != null) muat(Pemuatan.DIAM)
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { MemberListViewModel(appContainer.memberRepository) }
        }
    }
}

/** Pesan untuk Snackbar. null untuk 401, karena AppNavHost sudah menampilkan "Sesi berakhir". */
internal fun Resource<*>.pesanAksi(): String? = when (this) {
    is Resource.Success -> message
    is Resource.Error -> message.takeIf { code != 401 }
}
