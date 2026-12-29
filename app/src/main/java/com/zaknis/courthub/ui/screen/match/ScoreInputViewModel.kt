package com.zaknis.courthub.ui.screen.match

import androidx.datastore.preferences.core.edit
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.HasilMatch
import com.zaknis.courthub.data.model.MIN_ROSTER_SKOR
import com.zaknis.courthub.data.model.Skor
import com.zaknis.courthub.data.model.SkorBabak
import com.zaknis.courthub.data.repository.MatchRepository
import com.zaknis.courthub.data.repository.ambil
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.digitsOnly
import com.zaknis.courthub.util.pesanAksi
import java.io.Serializable
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

val BABAK_WAJIB = listOf("Q1", "Q2", "Q3", "Q4")

private const val DIGIT_SKOR = 3
private const val MAKS_OT = 10
const val MAKS_SKOR_BABAK = 200

/** Isian satu babak, "" = belum diisi. */
data class InputBabak(val babak: String, val tim: String = "", val lawan: String = "") :
    Serializable {

    val isTerisi: Boolean get() = tim.isNotEmpty() && lawan.isNotEmpty()

    val isMelebihiBatas: Boolean get() = isMelebihiBatas(tim) || isMelebihiBatas(lawan)
}

fun isMelebihiBatas(skor: String): Boolean = (skor.toIntOrNull() ?: 0) > MAKS_SKOR_BABAK

data class SkorInput(val babak: List<InputBabak> = BABAK_WAJIB.map { InputBabak(it) }) :
    Serializable {

    val total: Skor
        get() = babak.jumlah()

    val isLengkap: Boolean get() = babak.all { it.isTerisi }

    val isMelebihiBatas: Boolean get() = babak.any { it.isMelebihiBatas }

    val punyaOt: Boolean get() = babak.size > BABAK_WAJIB.size

    /** OT hanya dimainkan kalau skornya masih seri di akhir babak sebelumnya. */
    val isOtSah: Boolean
        get() = (BABAK_WAJIB.size until babak.size).all { index ->
            babak.take(index).jumlah().isSeri
        }

    /** Semua babak sah, tinggal melihat apakah skornya seri. */
    private val isSah: Boolean get() = isLengkap && isOtSah && !isMelebihiBatas

    val bisaTambahOt: Boolean
        get() = isSah && total.isSeri && babak.size < BABAK_WAJIB.size + MAKS_OT

    /** null selama skornya belum bisa disimpan. */
    val hasil: HasilMatch?
        get() = when {
            !isSah || total.isSeri -> null
            total.tim > total.lawan -> HasilMatch.MENANG
            else -> HasilMatch.KALAH
        }

    fun ubah(index: Int, tim: String? = null, lawan: String? = null) = copy(
        babak = babak.mapIndexed { i, isi ->
            if (i != index) {
                isi
            } else {
                isi.copy(
                    tim = tim?.digitsOnly(DIGIT_SKOR) ?: isi.tim,
                    lawan = lawan?.digitsOnly(DIGIT_SKOR) ?: isi.lawan,
                )
            }
        },
    )

    fun tambahOt() = copy(babak = babak + InputBabak("OT${babak.size - BABAK_WAJIB.size + 1}"))

    fun hapusOt() = if (punyaOt) copy(babak = babak.dropLast(1)) else this

    fun toSkor(): List<SkorBabak> =
        babak.map { SkorBabak(it.babak, it.tim.toInt(), it.lawan.toInt()) }

    companion object {
        /** Isian awal untuk mode koreksi. */
        fun dari(tersimpan: List<SkorBabak>): SkorInput {
            val skor = tersimpan.associateBy { it.babak }
            val ot = generateSequence(1) { it + 1 }.map { "OT$it" }.takeWhile { it in skor }
            return SkorInput(
                (BABAK_WAJIB + ot).map { babak ->
                    skor[babak]
                        ?.let { InputBabak(babak, it.tim.toString(), it.lawan.toString()) }
                        ?: InputBabak(babak)
                },
            )
        }
    }
}

private val Skor.isSeri: Boolean get() = tim == lawan

private fun List<InputBabak>.jumlah() =
    Skor(sumOf { it.tim.toIntOrNull() ?: 0 }, sumOf { it.lawan.toIntOrNull() ?: 0 })

data class ScoreInputUiState(
    /** null = belum berhasil dimuat. */
    val lawan: String? = null,
    val isKoreksi: Boolean = false,
    val jumlahRoster: Int = 0,
    val input: SkorInput = SkorInput(),
    val error: String? = null,
    val isSaving: Boolean = false,
    val pesan: String? = null,
    /** Terisi pesan dari server setelah tersimpan dan layar boleh ditutup. */
    val pesanSelesai: String? = null,
) {
    val isRosterCukup: Boolean get() = jumlahRoster >= MIN_ROSTER_SKOR
}

class ScoreInputViewModel(
    private val repository: MatchRepository,
    private val id: Int,
    private val tersimpan: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScoreInputUiState())
    val uiState: StateFlow<ScoreInputUiState> = _uiState.asStateFlow()

    private var muatJob: Job? = null

    /**
     * Dipanggil setiap layar tampil, termasuk saat kembali dari Atur Roster. Isian yang sudah
     * diketik tidak ditimpa.
     */
    fun muat() {
        if (_uiState.value.isSaving) return
        muatJob?.cancel()
        _uiState.update { it.copy(error = null) }
        muatJob = viewModelScope.launch { ambil() }
    }

    private suspend fun ambil() {
        val result = repository.detail(id)
        _uiState.update {
            when (result) {
                is Resource.Success -> {
                    val (match, roster) = result.data
                    it.copy(
                        lawan = match.lawan,
                        isKoreksi = match.skorBabak.isNotEmpty(),
                        jumlahRoster = roster.size,
                        input = if (it.lawan == null) {
                            tersimpan[KEY_INPUT] ?: SkorInput.dari(match.skorBabak)
                        } else {
                            it.input
                        },
                    )
                }
                is Resource.Error -> if (it.lawan == null) {
                    it.copy(error = result.message)
                } else {
                    it.copy(pesan = result.pesanAksi())
                }
            }
        }
    }

    fun onTimChange(index: Int, value: String) = edit { ubah(index, tim = value) }

    fun onLawanChange(index: Int, value: String) = edit { ubah(index, lawan = value) }

    fun tambahOt() = edit { if (bisaTambahOt) tambahOt() else this }

    fun hapusOt() = edit { hapusOt() }

    private fun edit(change: SkorInput.() -> SkorInput) {
        _uiState.update { it.copy(input = it.input.change()) }
        tersimpan[KEY_INPUT] = _uiState.value.input
    }

    fun simpan() {
        val state = _uiState.value
        if (state.isSaving || state.input.hasil == null) return
        muatJob?.cancel()
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            when (val result = repository.simpanSkor(id, state.input.toSkor())) {
                is Resource.Success ->
                    _uiState.update { it.copy(isSaving = false, pesanSelesai = result.message) }
                is Resource.Error -> {
                    _uiState.update { it.copy(pesan = result.pesanAksi()) }
                    // Mis. rosternya baru saja dikurangi Pengurus lain.
                    if (result.code == 409) ambil()
                    _uiState.update { it.copy(isSaving = false) }
                }
            }
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        private const val KEY_INPUT = "isian"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                ScoreInputViewModel(
                    repository = appContainer.matchRepository,
                    id = checkNotNull(handle[Route.MatchScore.ARG_ID]),
                    tersimpan = handle,
                )
            }
        }
    }
}
