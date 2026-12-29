package com.zaknis.courthub.ui.screen.match

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.MAKS_ROSTER
import com.zaknis.courthub.data.model.RosterPlayer
import com.zaknis.courthub.data.remote.dto.MemberDto
import com.zaknis.courthub.data.repository.MatchRepository
import com.zaknis.courthub.data.repository.MemberRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pemain yang bisa dipilih, gabungan anggota aktif dan roster yang tersimpan. */
data class CalonPemain(
    val id: Int,
    val nama: String,
    val posisi: String?,
    val nomorPunggung: Int?,
    val fotoUrl: String?,
    /** false = ada di roster, tetapi sekarang sudah nonaktif. */
    val isAktif: Boolean,
    /** Punya statistik di pertandingan ini, jadi tidak bisa dikeluarkan. */
    val isTerkunci: Boolean,
)

/** Pemain roster yang sudah nonaktif tetap ada di daftar, supaya tidak hilang diam-diam. */
fun gabungCalon(anggotaAktif: List<MemberDto>, roster: List<RosterPlayer>): List<CalonPemain> {
    val terkunci = roster.filter { it.punyaStatistik }.map { it.id }.toSet()
    val idAktif = anggotaAktif.map { it.id }.toSet()
    val aktif = anggotaAktif.map {
        CalonPemain(
            id = it.id,
            nama = it.nama,
            posisi = it.posisi,
            nomorPunggung = it.nomorPunggung,
            fotoUrl = it.fotoUrl,
            isAktif = true,
            isTerkunci = it.id in terkunci,
        )
    }
    val nonaktif = roster.filter { it.id !in idAktif }.map {
        CalonPemain(
            id = it.id,
            nama = it.nama,
            posisi = it.posisi,
            nomorPunggung = it.nomorPunggung,
            fotoUrl = it.fotoUrl,
            isAktif = false,
            isTerkunci = it.punyaStatistik,
        )
    }
    return (aktif + nonaktif).sortedBy { it.nama.lowercase() }
}

/** Backend menolak pemain nonaktif di roster, kecuali yang sudah punya statistik. */
fun pilihanAwal(calon: List<CalonPemain>, roster: List<RosterPlayer>): Set<Int> {
    val bolehIkut = calon.filter { it.isAktif || it.isTerkunci }.map { it.id }.toSet()
    return roster.map { it.id }.filter { it in bolehIkut }.toSet()
}

data class RosterPickerUiState(
    /** null = belum berhasil dimuat. */
    val calon: List<CalonPemain>? = null,
    val error: String? = null,
    val terpilih: Set<Int> = emptySet(),
    val q: String = "",
    val posisi: String? = null,
    val isSaving: Boolean = false,
    val pesan: String? = null,
    /** Terisi pesan dari server setelah tersimpan dan layar boleh ditutup. */
    val pesanSelesai: String? = null,
) {
    val tampil: List<CalonPemain>
        get() = calon.orEmpty().filter {
            it.nama.contains(q.trim(), ignoreCase = true) && (posisi == null || it.posisi == posisi)
        }

    val isPenuh: Boolean get() = terpilih.size >= MAKS_ROSTER

    fun bisaDiubah(pemain: CalonPemain): Boolean = when {
        isSaving || pemain.isTerkunci -> false
        pemain.id in terpilih -> true
        else -> !isPenuh && pemain.isAktif
    }
}

class RosterPickerViewModel(
    private val repository: MatchRepository,
    private val memberRepository: MemberRepository,
    private val id: Int,
    private val tersimpan: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RosterPickerUiState())
    val uiState: StateFlow<RosterPickerUiState> = _uiState.asStateFlow()

    init {
        muat()
    }

    fun muat() {
        _uiState.update { it.copy(error = null) }
        viewModelScope.launch {
            val anggota = async { memberRepository.semuaAktif() }
            val detail = repository.detail(id)
            val hasil = anggota.await()
            _uiState.update {
                when {
                    detail is Resource.Error -> it.copy(error = detail.message)
                    hasil is Resource.Error -> it.copy(error = hasil.message)
                    detail is Resource.Success && hasil is Resource.Success -> {
                        val calon = gabungCalon(hasil.data, detail.data.roster)
                        val bolehDipilih = calon.filter { c ->
                            c.isAktif || c.isTerkunci
                        }.map { c -> c.id }
                        val terkunci = calon.filter { c -> c.isTerkunci }.map { c -> c.id }
                        it.copy(
                            calon = calon,
                            terpilih = tersimpan.get<IntArray>(KEY_TERPILIH)
                                ?.let { ids ->
                                    (ids.toSet() intersect bolehDipilih.toSet()) + terkunci
                                }
                                ?: pilihanAwal(calon, detail.data.roster),
                        )
                    }
                    else -> it
                }
            }
        }
    }

    fun cari(q: String) = _uiState.update { it.copy(q = q.take(100)) }

    fun pilihPosisi(posisi: String) =
        _uiState.update { it.copy(posisi = posisi.takeIf { baru -> baru != it.posisi }) }

    fun ubahPilihan(pemain: CalonPemain) {
        _uiState.update {
            when {
                !it.bisaDiubah(pemain) -> it
                pemain.id in it.terpilih -> it.copy(terpilih = it.terpilih - pemain.id)
                else -> it.copy(terpilih = it.terpilih + pemain.id)
            }
        }
        tersimpan[KEY_TERPILIH] = _uiState.value.terpilih.toIntArray()
    }

    fun simpan() {
        val state = _uiState.value
        if (state.isSaving || state.calon == null) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            when (val result = repository.simpanRoster(id, state.terpilih.toList())) {
                is Resource.Success ->
                    _uiState.update { it.copy(isSaving = false, pesanSelesai = result.message) }
                is Resource.Error -> {
                    _uiState.update { it.copy(pesan = result.pesanAksi()) }
                    if (result.code == 409) perbaruiKunci()
                    _uiState.update { it.copy(isSaving = false) }
                }
            }
        }
    }

    /** 409: statistik pemain baru saja diisi. Pemain itu dikunci, pilihan lain dipertahankan. */
    private suspend fun perbaruiKunci() {
        val roster = (repository.detail(id) as? Resource.Success)?.data?.roster ?: return
        val terkunci = roster.filter { it.punyaStatistik }.map { it.id }.toSet()
        _uiState.update {
            it.copy(
                calon = it.calon?.map { calon -> calon.copy(isTerkunci = calon.id in terkunci) },
                terpilih = it.terpilih + terkunci,
            )
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        private const val KEY_TERPILIH = "terpilih"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                RosterPickerViewModel(
                    repository = appContainer.matchRepository,
                    memberRepository = appContainer.memberRepository,
                    id = checkNotNull(handle[Route.MatchRoster.ARG_ID]),
                    tersimpan = handle,
                )
            }
        }
    }
}
