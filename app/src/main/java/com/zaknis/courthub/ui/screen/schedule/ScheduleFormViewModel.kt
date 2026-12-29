package com.zaknis.courthub.ui.screen.schedule

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.data.remote.dto.ScheduleRequest
import com.zaknis.courthub.data.repository.ScheduleRepository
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
object ScheduleField {
    const val TANGGAL = "tanggal"
    const val JAM_MULAI = "jam_mulai"
    const val JAM_SELESAI = "jam_selesai"
    const val LOKASI = "lokasi"
    const val MATERI = "materi"
    const val CATATAN = "catatan"
    const val ULANG = "ulang_mingguan"

    val ALL = setOf(TANGGAL, JAM_MULAI, JAM_SELESAI, LOKASI, MATERI, CATATAN, ULANG)
}

val PILIHAN_MINGGU = 2..12

data class ScheduleInput(
    val tanggal: LocalDate? = null,
    val jamMulai: LocalTime? = null,
    val jamSelesai: LocalTime? = null,
    val lokasi: String = "",
    val materi: String = "",
    val catatan: String = "",
    val isBerulang: Boolean = false,
    val jumlahMinggu: Int = 4,
) : Serializable {
    /** Tanggal yang akan dibuat kalau jadwalnya berulang. */
    val tanggalBerulang: List<LocalDate>
        get() = tanggal?.let { awal ->
            List(jumlahMinggu) { awal.plusWeeks(it.toLong()) }
        }.orEmpty()

    /** @param awal isian sebelum diubah, null = jadwal baru. */
    fun validate(hariIni: LocalDate, awal: ScheduleInput? = null): Map<String, String> = buildMap {
        when {
            tanggal == null -> put(ScheduleField.TANGGAL, "Tanggal wajib diisi")
            // Lokasi atau materi jadwal yang sudah lewat tetap boleh diperbaiki.
            tanggal < hariIni && tanggal != awal?.tanggal ->
                put(ScheduleField.TANGGAL, "Tanggal tidak boleh sebelum hari ini")
        }
        if (jamMulai == null) put(ScheduleField.JAM_MULAI, "Jam mulai wajib diisi")
        when {
            jamSelesai == null -> put(ScheduleField.JAM_SELESAI, "Jam selesai wajib diisi")
            jamMulai != null && jamSelesai <= jamMulai ->
                put(ScheduleField.JAM_SELESAI, "Jam selesai harus setelah jam mulai")
        }
        if (lokasi.isBlank()) put(ScheduleField.LOKASI, "Lokasi wajib diisi")
    }

    fun toCreateRequest() = ScheduleRequest(
        tanggal = tanggal?.toString(),
        jamMulai = jamMulai?.toApi(),
        jamSelesai = jamSelesai?.toApi(),
        lokasi = lokasi.trim(),
        materi = materi.trim().ifEmpty { null },
        catatan = catatan.trim().ifEmpty { null },
        ulangMingguan = jumlahMinggu.takeIf { isBerulang },
    )

    /** @param isTerkunci tanggal dan jam tidak dikirim, karena akan ditolak backend (409). */
    fun toUpdateRequest(isTerkunci: Boolean) = ScheduleRequest(
        tanggal = tanggal?.toString().takeIf { !isTerkunci },
        jamMulai = jamMulai?.toApi().takeIf { !isTerkunci },
        jamSelesai = jamSelesai?.toApi().takeIf { !isTerkunci },
        lokasi = lokasi.trim(),
        materi = materi.trim(),
        catatan = catatan.trim(),
    )
}

private fun Schedule.toInput() = ScheduleInput(
    tanggal = tanggal,
    jamMulai = jamMulai,
    jamSelesai = jamSelesai,
    lokasi = lokasi,
    materi = materi.orEmpty(),
    catatan = catatan.orEmpty(),
)

private fun ScheduleInput.denganWaktu(jadwal: Schedule) = copy(
    tanggal = jadwal.tanggal,
    jamMulai = jadwal.jamMulai,
    jamSelesai = jadwal.jamSelesai,
)

data class ScheduleFormUiState(
    val isUbah: Boolean,
    val input: ScheduleInput = ScheduleInput(),
    /** Sudah punya sesi presensi, jadi tanggal dan jam tidak bisa diubah. */
    val isTerkunci: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    /** Mengambil data awal (mode ubah). */
    val isLoading: Boolean = false,
    val loadError: String? = null,
    val isSaving: Boolean = false,
    val pesan: String? = null,
    /** Terisi pesan dari server setelah tersimpan dan layar boleh ditutup. */
    val pesanSelesai: String? = null,
)

/** @param id null = tambah jadwal. */
class ScheduleFormViewModel(
    private val repository: ScheduleRepository,
    private val id: Int?,
    private val tersimpan: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ScheduleFormUiState(isUbah = id != null, input = tersimpan[KEY_INPUT] ?: ScheduleInput())
    )
    val uiState: StateFlow<ScheduleFormUiState> = _uiState.asStateFlow()

    private var awal: ScheduleInput? = null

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
                        val input = result.data.toInput()
                        awal = input
                        it.copy(
                            isLoading = false,
                            input = tersimpan.get<ScheduleInput>(KEY_INPUT)?.let { isian ->
                                if (result.data.punyaSesiPresensi) {
                                    isian.denganWaktu(result.data)
                                } else {
                                    isian
                                }
                            } ?: input,
                            isTerkunci = result.data.punyaSesiPresensi,
                        )
                    }
                    is Resource.Error -> it.copy(isLoading = false, loadError = result.message)
                }
            }
        }
    }

    fun onTanggalChange(value: LocalDate) =
        edit(ScheduleField.TANGGAL) { copy(tanggal = value) }

    // Error jam selesai bergantung pada jam mulai, jadi ikut dihapus.
    fun onJamMulaiChange(value: LocalTime) =
        edit(ScheduleField.JAM_MULAI, ScheduleField.JAM_SELESAI) { copy(jamMulai = value) }

    fun onJamSelesaiChange(value: LocalTime) =
        edit(ScheduleField.JAM_SELESAI) { copy(jamSelesai = value) }

    fun onLokasiChange(value: String) =
        edit(ScheduleField.LOKASI) { copy(lokasi = value.take(100)) }

    fun onMateriChange(value: String) =
        edit(ScheduleField.MATERI) { copy(materi = value.take(255)) }

    fun onCatatanChange(value: String) =
        edit(ScheduleField.CATATAN) { copy(catatan = value.take(1000)) }

    fun onBerulangChange(value: Boolean) =
        edit(ScheduleField.ULANG) { copy(isBerulang = value) }

    fun onJumlahMingguChange(value: Int) =
        edit(ScheduleField.ULANG) { copy(jumlahMinggu = value.coerceIn(PILIHAN_MINGGU)) }

    private fun edit(vararg fields: String, change: ScheduleInput.() -> ScheduleInput) {
        _uiState.update {
            it.copy(input = it.input.change(), fieldErrors = it.fieldErrors - fields.toSet())
        }
        tersimpan[KEY_INPUT] = _uiState.value.input
    }

    fun simpan() {
        val state = _uiState.value
        if (state.isSaving) return

        val errors = state.input.validate(LocalDate.now(), awal)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }

        _uiState.update { it.copy(isSaving = true, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            val result = if (id == null) {
                repository.create(state.input.toCreateRequest())
            } else {
                repository.update(id, state.input.toUpdateRequest(state.isTerkunci))
            }
            when (result) {
                is Resource.Success ->
                    _uiState.update { it.copy(isSaving = false, pesanSelesai = result.message) }
                is Resource.Error -> gagal(result)
            }
        }
    }

    private suspend fun gagal(result: Resource.Error) {
        val serverErrors = result.toFieldErrors(ScheduleField.ALL)
        _uiState.update {
            it.copy(
                fieldErrors = serverErrors,
                // Kalau sudah tampil di bawah field, tidak perlu diulang di Snackbar.
                pesan = result.pesanAksi().takeIf { serverErrors.isEmpty() },
            )
        }
        if (result.code == 409 && id != null) periksaKunci(id)
        _uiState.update { it.copy(isSaving = false) }
    }

    /** 409 bisa berarti presensi baru saja dibuka: kunci tanggal dan jam, isian lain dipertahankan. */
    private suspend fun periksaKunci(id: Int) {
        val terbaru = (repository.detail(id) as? Resource.Success)?.data ?: return
        if (!terbaru.punyaSesiPresensi) return
        _uiState.update {
            it.copy(
                isTerkunci = true,
                input = it.input.denganWaktu(terbaru),
            )
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        private const val KEY_INPUT = "isian"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                ScheduleFormViewModel(
                    repository = appContainer.scheduleRepository,
                    id = handle.get<Int>(Route.ScheduleForm.ARG_ID)
                        ?.takeIf { it != Route.ScheduleForm.ID_BARU },
                    tersimpan = handle,
                )
            }
        }
    }
}
