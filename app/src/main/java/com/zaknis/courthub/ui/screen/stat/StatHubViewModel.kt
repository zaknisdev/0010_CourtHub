package com.zaknis.courthub.ui.screen.stat

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.error
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.R
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.local.UserSummary
import com.zaknis.courthub.data.model.HasilCari
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.KategoriStat
import com.zaknis.courthub.data.model.Pemain
import com.zaknis.courthub.data.model.PemainRingkas
import com.zaknis.courthub.data.model.PeringkatPemain
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.StatRepository
import com.zaknis.courthub.data.repository.ambil
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.DaftarBerhalaman
import com.zaknis.courthub.util.DaftarState
import com.zaknis.courthub.util.Halaman
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val DEBOUNCE_CARI_MS = 400L
private const val MAKS_KATA_KUNCI = 100

enum class TabStat(@StringRes val label: Int) {
    LEADERBOARD(R.string.statistik_leaderboard),
    PEMAIN(R.string.umum_pemain),
    CARI(R.string.statistik_cari),
}

data class StatHubUiState(
    val user: UserSummary? = null,
    val tab: TabStat = TabStat.LEADERBOARD,
    val kategori: KategoriStat = KategoriStat.PPG,
    val jenis: JenisMatch? = null,
    val qPemain: String = "",
    val posisi: String? = null,
    val qCari: String = "",
    val pesan: String? = null,
) {
    val isPengurus: Boolean get() = user?.role == Role.PENGURUS

    /** Anggota hanya boleh membuka statistiknya sendiri. */
    fun bisaDibuka(pemain: Pemain): Boolean = isPengurus || pemain.id == user?.id
}

class StatHubViewModel(
    private val repository: StatRepository,
    authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatHubUiState())
    val uiState: StateFlow<StatHubUiState> = _uiState.asStateFlow()

    /** Leaderboard selalu satu halaman. */
    private val daftarPeringkat = daftar<PeringkatPemain>({ it.pemain.id }) { state, _ ->
        when (val result = repository.leaderboard(state.kategori, state.jenis)) {
            is Resource.Success ->
                Resource.Success(Halaman(result.data, adaBerikutnya = false), result.message)
            is Resource.Error -> result
        }
    }
    val peringkat: StateFlow<DaftarState<PeringkatPemain>> = daftarPeringkat.state

    private val daftarPemain = daftar<PemainRingkas>({ it.pemain.id }) { state, page ->
        repository.daftarPemain(page, state.qPemain, state.posisi)
    }
    val pemain: StateFlow<DaftarState<PemainRingkas>> = daftarPemain.state

    private val daftarCari = daftar<HasilCari>({ it.statId }) { state, page ->
        repository.cari(page, state.qCari)
    }
    val hasilCari: StateFlow<DaftarState<HasilCari>> = daftarCari.state

    /** Menunggu ketikan berhenti, untuk tab Pemain dan Cari. */
    private var cariJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { user -> _uiState.update { it.copy(user = user) } }
        }
    }

    private fun <T> daftar(
        kunci: (T) -> Any,
        ambil: suspend (StatHubUiState, page: Int) -> Resource<Halaman<T>>,
    ) = DaftarBerhalaman(
        scope = viewModelScope,
        kunci = kunci,
        onGagalPerbarui = { error -> _uiState.update { it.copy(pesan = error.pesanAksi()) } },
        ambilHalaman = { page -> ambil(_uiState.value, page) },
    )

    /** Dipanggil setiap layar tampil, termasuk saat kembali dari statistik pemain. */
    fun onTampil() = muat(Pemuatan.DIAM)

    fun segarkan() = muat(Pemuatan.SEGARKAN)

    fun cobaLagi() = muat(Pemuatan.AWAL)

    fun pilihTab(tab: TabStat) {
        if (tab == _uiState.value.tab) return
        _uiState.update { it.copy(tab = tab) }
        muat(Pemuatan.DIAM)
    }

    fun pilihKategori(kategori: KategoriStat) {
        _uiState.update { it.copy(kategori = kategori) }
        muat(Pemuatan.AWAL)
    }

    fun pilihJenis(jenis: JenisMatch?) {
        _uiState.update { it.copy(jenis = jenis) }
        muat(Pemuatan.AWAL)
    }

    fun pilihPosisi(posisi: String) {
        _uiState.update { it.copy(posisi = posisi.takeIf { baru -> baru != it.posisi }) }
        muat(Pemuatan.AWAL)
    }

    fun cariPemain(q: String) {
        _uiState.update { it.copy(qPemain = q.take(MAKS_KATA_KUNCI)) }
        muatSetelahJeda()
    }

    fun cari(q: String) {
        _uiState.update { it.copy(qCari = q.take(MAKS_KATA_KUNCI)) }
        muatSetelahJeda()
    }

    private fun muatSetelahJeda() {
        cariJob?.cancel()
        cariJob = viewModelScope.launch {
            delay(DEBOUNCE_CARI_MS)
            muatTab(Pemuatan.AWAL)
        }
    }

    fun muatBerikutnya() {
        // Selama debounce, kata kunci di state belum sama dengan milik daftar yang tampil.
        if (cariJob?.isActive == true) return
        when (_uiState.value.tab) {
            TabStat.LEADERBOARD -> daftarPeringkat.muatBerikutnya()
            TabStat.PEMAIN -> daftarPemain.muatBerikutnya()
            TabStat.CARI -> daftarCari.muatBerikutnya()
        }
    }

    private fun muat(pemuatan: Pemuatan) {
        // Kata kunci yang belum sempat dicari membuat daftar lama tidak berlaku lagi.
        val menunggu = cariJob?.isActive == true
        cariJob?.cancel()
        muatTab(if (menunggu) Pemuatan.AWAL else pemuatan)
    }

    private fun muatTab(pemuatan: Pemuatan) {
        val state = _uiState.value
        when (state.tab) {
            TabStat.LEADERBOARD -> daftarPeringkat.muat(pemuatan)
            TabStat.PEMAIN -> daftarPemain.muat(pemuatan)
            TabStat.CARI -> if (state.qCari.isNotBlank()) daftarCari.muat(pemuatan)
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                StatHubViewModel(appContainer.statRepository, appContainer.authRepository)
            }
        }
    }
}
