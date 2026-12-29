package com.zaknis.courthub.ui.screen.match

import androidx.datastore.preferences.core.edit
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.remote.dto.MatchRequest
import com.zaknis.courthub.data.repository.MatchRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import com.zaknis.courthub.util.toApi
import com.zaknis.courthub.util.toFieldErrors
import java.io.Serializable
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Nama field sesuai backend, supaya error 400 bisa langsung dipasangkan. */
object MatchField {
    const val LAWAN = "lawan"
    const val TANGGAL = "tanggal"
    const val JAM = "jam"
    const val LOKASI = "lokasi"
    const val JENIS = "jenis"

    val ALL = setOf(LAWAN, TANGGAL, JAM, LOKASI, JENIS)
}

data class MatchInput(
    val lawan: String = "",
    val tanggal: LocalDate? = null,
    val jam: LocalTime? = null,
    val lokasi: String = "",
    val jenis: JenisMatch = JenisMatch.SPARRING,
) : Serializable {
    /** Tanggal yang sudah lewat diterima, supaya hasil pertandingan lama bisa dicatat. */
    fun validate(): Map<String, String> = buildMap {
        if (lawan.isBlank()) put(MatchField.LAWAN, "Nama lawan wajib diisi")
        if (tanggal == null) put(MatchField.TANGGAL, "Tanggal wajib diisi")
        if (jam == null) put(MatchField.JAM, "Jam wajib diisi")
        if (lokasi.isBlank()) put(MatchField.LOKASI, "Lokasi wajib diisi")
    }

    /** null kalau tanggal atau jam belum diisi. */
    fun toRequest(): MatchRequest? = MatchRequest(
        lawan = lawan.trim(),
        tanggal = (tanggal ?: return null).toString(),
        jam = (jam ?: return null).toApi(),
        lokasi = lokasi.trim(),
        jenis = jenis.name,
    )
}

data class MatchFormUiState(
    val isUbah: Boolean,
    val input: MatchInput = MatchInput(),
    val fieldErrors: Map<String, String> = emptyMap(),
    /** Mengambil data awal (mode ubah). */
    val isLoading: Boolean = false,
    val loadError: String? = null,
    val isSaving: Boolean = false,
    val pesan: String? = null,
    /** Terisi pesan dari server setelah tersimpan dan layar boleh ditutup. */
    val pesanSelesai: String? = null,
)

/** @param id null = tambah pertandingan. */
class MatchFormViewModel(
    private val repository: MatchRepository,
    private val id: Int?,
    private val tersimpan: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MatchFormUiState(isUbah = id != null, input = tersimpan[KEY_INPUT] ?: MatchInput())
    )
    val uiState: StateFlow<MatchFormUiState> = _uiState.asStateFlow()

    init {
        muat()
    }

    fun muat() {
        if (id == null) return
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            val result = repository.detail(id)
            _uiState.update {
                when (result) {
                    is Resource.Success -> {
                        val match = result.data.match
                        it.copy(
                            isLoading = false,
                            input = tersimpan[KEY_INPUT] ?: MatchInput(
                                lawan = match.lawan,
                                tanggal = match.tanggal,
                                jam = match.jam,
                                lokasi = match.lokasi,
                                jenis = match.jenis,
                            ),
                        )
                    }
                    is Resource.Error -> it.copy(isLoading = false, loadError = result.message)
                }
            }
        }
    }

    fun onLawanChange(value: String) = edit(MatchField.LAWAN) { copy(lawan = value.take(100)) }

    fun onTanggalChange(value: LocalDate) = edit(MatchField.TANGGAL) { copy(tanggal = value) }

    fun onJamChange(value: LocalTime) = edit(MatchField.JAM) { copy(jam = value) }

    fun onLokasiChange(value: String) = edit(MatchField.LOKASI) { copy(lokasi = value.take(100)) }

    fun onJenisChange(value: JenisMatch) = edit(MatchField.JENIS) { copy(jenis = value) }

    private fun edit(field: String, change: MatchInput.() -> MatchInput) {
        _uiState.update {
            it.copy(input = it.input.change(), fieldErrors = it.fieldErrors - field)
        }
        tersimpan[KEY_INPUT] = _uiState.value.input
    }

    fun simpan() {
        val state = _uiState.value
        if (state.isSaving) return

        val errors = state.input.validate()
        val request = state.input.toRequest()
        if (errors.isNotEmpty() || request == null) {
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }

        _uiState.update { it.copy(isSaving = true, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            val result =
                if (id == null) repository.create(request) else repository.update(id, request)
            _uiState.update {
                when (result) {
                    is Resource.Success -> it.copy(isSaving = false, pesanSelesai = result.message)
                    is Resource.Error -> {
                        val serverErrors = result.toFieldErrors(MatchField.ALL)
                        it.copy(
                            isSaving = false,
                            fieldErrors = serverErrors,
                            // Kalau sudah tampil di bawah field, tidak perlu diulang di Snackbar.
                            pesan = result.pesanAksi().takeIf { serverErrors.isEmpty() },
                        )
                    }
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
                MatchFormViewModel(
                    repository = appContainer.matchRepository,
                    id = handle.get<Int>(Route.MatchForm.ARG_ID)
                        ?.takeIf { it != Route.MatchForm.ID_BARU },
                    tersimpan = handle,
                )
            }
        }
    }
}
