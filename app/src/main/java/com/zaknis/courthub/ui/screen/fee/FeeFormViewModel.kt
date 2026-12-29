package com.zaknis.courthub.ui.screen.fee

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.model.Tagihan
import com.zaknis.courthub.data.remote.dto.FeeRequest
import com.zaknis.courthub.data.repository.FeeRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.digitsOnly
import com.zaknis.courthub.util.formatBulan
import com.zaknis.courthub.util.formatRupiah
import com.zaknis.courthub.util.hariIniWib
import com.zaknis.courthub.util.pesanAksi
import com.zaknis.courthub.util.toFieldErrors
import java.io.Serializable
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Nama field sesuai backend, supaya error 400 bisa langsung dipasangkan. */
object FeeField {
    const val PERIODE = "periode"
    const val NOMINAL = "nominal"
    const val JATUH_TEMPO = "jatuh_tempo"
    val ALL = setOf(PERIODE, NOMINAL, JATUH_TEMPO)
}

/** Panjang kolom periode di database. */
private const val MAKS_PERIODE = 20

/** Batas dari backend. */
private const val MAKS_NOMINAL = 10_000_000L
private const val MAKS_DIGIT_NOMINAL = 8

data class FeeInput(
    val periode: String = "",
    /** Angka saja, tanpa titik ribuan. */
    val nominal: String = "",
    val jatuhTempo: LocalDate? = null,
) : Serializable {
    fun validate(): Map<String, String> = buildMap {
        if (periode.isBlank()) put(FeeField.PERIODE, "Periode wajib diisi")
        val rupiah = nominal.toLongOrNull() ?: 0
        when {
            rupiah <= 0 -> put(FeeField.NOMINAL, "Nominal wajib diisi")
            rupiah > MAKS_NOMINAL ->
                put(FeeField.NOMINAL, "Nominal maksimal ${formatRupiah(MAKS_NOMINAL)}")
        }
        if (jatuhTempo == null) put(FeeField.JATUH_TEMPO, "Jatuh tempo wajib diisi")
    }

    /**
     * Hanya berisi field yang berbeda dari [awal]. Nominal yang tidak berubah tidak boleh ikut
     * dikirim, karena ditolak backend (409) kalau sudah ada pembayaran lunas.
     */
    fun toRequest(awal: FeeInput? = null) = FeeRequest(
        periode = periode.trim().takeIf { it != awal?.periode },
        nominal = nominal.toLongOrNull().takeIf { nominal != awal?.nominal },
        jatuhTempo = jatuhTempo?.toString().takeIf { jatuhTempo != awal?.jatuhTempo },
    )
}

private fun Tagihan.toInput() = FeeInput(periode, nominal.toString(), jatuhTempo)

/** Mis. "Januari 2027" kalau [hariIni] di bulan Desember 2026. */
internal fun periodeBulanDepan(hariIni: LocalDate): String =
    YearMonth.from(hariIni).plusMonths(1).formatBulan()

data class FeeFormUiState(
    val isUbah: Boolean,
    val input: FeeInput = FeeInput(),
    /** Isian sebelum diubah, null = tagihan baru. */
    val awal: FeeInput? = null,
    /** Sudah ada pembayaran lunas, jadi nominal tidak bisa diubah. */
    val isNominalTerkunci: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    /** Mengambil data awal (mode ubah). */
    val isLoading: Boolean = false,
    val loadError: String? = null,
    /** Menunggu persetujuan sebelum tagihan dibuat untuk semua anggota. */
    val isKonfirmasi: Boolean = false,
    val isSaving: Boolean = false,
    val pesan: String? = null,
    /** Terisi pesan dari server setelah tersimpan dan layar boleh ditutup. */
    val pesanSelesai: String? = null,
) {
    val bisaSimpan: Boolean get() = !isUbah || input.toRequest(awal) != FeeRequest(null, null, null)
}

/** @param id null = buat tagihan. */
class FeeFormViewModel(
    private val repository: FeeRepository,
    private val id: Int?,
    private val tersimpan: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        FeeFormUiState(isUbah = id != null, input = tersimpan[KEY_INPUT] ?: FeeInput())
    )
    val uiState: StateFlow<FeeFormUiState> = _uiState.asStateFlow()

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
                        val tagihan = result.data.tagihan
                        val input = tagihan.toInput()
                        it.copy(
                            isLoading = false,
                            input = tersimpan.get<FeeInput>(KEY_INPUT)?.let { isian ->
                                if (tagihan.adaLunas) isian.copy(nominal = input.nominal) else isian
                            } ?: input,
                            awal = input,
                            isNominalTerkunci = tagihan.adaLunas,
                        )
                    }
                    is Resource.Error -> it.copy(isLoading = false, loadError = result.message)
                }
            }
        }
    }

    fun onPeriodeChange(value: String) =
        edit(FeeField.PERIODE) { copy(periode = value.take(MAKS_PERIODE)) }

    fun isiBulanDepan() = onPeriodeChange(periodeBulanDepan(hariIniWib()))

    fun onNominalChange(value: String) = edit(FeeField.NOMINAL) {
        copy(nominal = value.digitsOnly(MAKS_DIGIT_NOMINAL).trimStart('0'))
    }

    fun onJatuhTempoChange(value: LocalDate) =
        edit(FeeField.JATUH_TEMPO) { copy(jatuhTempo = value) }

    private fun edit(field: String, change: FeeInput.() -> FeeInput) {
        _uiState.update {
            it.copy(input = it.input.change(), fieldErrors = it.fieldErrors - field)
        }
        tersimpan[KEY_INPUT] = _uiState.value.input
    }

    /** Tagihan baru dikonfirmasi dulu karena langsung berlaku untuk semua anggota aktif. */
    fun simpan() {
        val state = _uiState.value
        if (state.isSaving || !state.bisaSimpan) return
        val errors = state.input.validate()
        _uiState.update {
            it.copy(fieldErrors = errors, isKonfirmasi = errors.isEmpty() && id == null)
        }
        if (errors.isEmpty() && id != null) kirim { repository.ubah(id, it) }
    }

    fun batalKonfirmasi() = _uiState.update { it.copy(isKonfirmasi = false) }

    fun buat() {
        if (!_uiState.value.isKonfirmasi) return
        batalKonfirmasi()
        kirim(repository::buat)
    }

    private fun kirim(aksi: suspend (FeeRequest) -> Resource<Unit>) {
        val state = _uiState.value
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            when (val result = aksi(state.input.toRequest(state.awal))) {
                is Resource.Success ->
                    _uiState.update { it.copy(isSaving = false, pesanSelesai = result.message) }
                is Resource.Error -> gagal(result)
            }
        }
    }

    private suspend fun gagal(result: Resource.Error) {
        val serverErrors = result.toFieldErrors(FeeField.ALL)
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

    /** 409 bisa berarti baru saja ada yang lunas: kunci nominal, isian lain dipertahankan. */
    private suspend fun periksaKunci(id: Int) {
        val terbaru = (repository.detail(id) as? Resource.Success)?.data?.tagihan ?: return
        if (!terbaru.adaLunas) return
        val awal = terbaru.toInput()
        _uiState.update {
            it.copy(
                isNominalTerkunci = true,
                awal = awal,
                input = it.input.copy(nominal = awal.nominal),
            )
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        private const val KEY_INPUT = "isian"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                FeeFormViewModel(
                    repository = appContainer.feeRepository,
                    id = handle.get<Int>(Route.FeeForm.ARG_ID)
                        ?.takeIf { it != Route.FeeForm.ID_BARU },
                    tersimpan = handle,
                )
            }
        }
    }
}
