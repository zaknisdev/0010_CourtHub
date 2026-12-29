package com.zaknis.courthub.ui.screen.member

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.remote.dto.MemberDto
import com.zaknis.courthub.data.remote.dto.MemberRequest
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.MemberRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.Validators
import com.zaknis.courthub.util.digitsOnly
import com.zaknis.courthub.util.toFieldErrors
import java.io.Serializable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Nama field sesuai backend, supaya error 400 bisa langsung dipasangkan. */
object MemberField {
    const val NAMA = "nama"
    const val NIM = "nim"
    const val EMAIL = "email"
    const val NO_HP = "no_hp"
    const val ANGKATAN = "angkatan"
    const val POSISI = "posisi"
    const val NOMOR_PUNGGUNG = "nomor_punggung"
    const val TINGGI = "tinggi_cm"

    val ALL = setOf(NAMA, NIM, EMAIL, NO_HP, ANGKATAN, POSISI, NOMOR_PUNGGUNG, TINGGI)
}

/** Isian form, "" = kosong. */
data class MemberInput(
    val nama: String = "",
    val nim: String = "",
    val email: String = "",
    val noHp: String = "",
    val angkatan: String = "",
    val posisi: String = "",
    val nomorPunggung: String = "",
    val tinggi: String = "",
) : Serializable {
    fun validate(): Map<String, String> = buildMap {
        Validators.nama(nama)?.let { put(MemberField.NAMA, it) }
        Validators.nim(nim)?.let { put(MemberField.NIM, it) }
        Validators.email(email)?.let { put(MemberField.EMAIL, it) }
        Validators.noHp(noHp)?.let { put(MemberField.NO_HP, it) }
        Validators.angkatan(angkatan)?.let { put(MemberField.ANGKATAN, it) }
        Validators.nomorPunggung(nomorPunggung)?.let { put(MemberField.NOMOR_PUNGGUNG, it) }
        Validators.tinggi(tinggi)?.let { put(MemberField.TINGGI, it) }
    }

    fun toRequest() = MemberRequest(
        nama = nama.trim(),
        nim = nim,
        email = email.trim(),
        noHp = noHp,
        angkatan = angkatan,
        posisi = posisi,
        nomorPunggung = nomorPunggung,
        tinggiCm = tinggi,
    )
}

private fun MemberDto.toInput() = MemberInput(
    nama = nama,
    nim = nim,
    email = email,
    noHp = noHp,
    angkatan = angkatan.toString(),
    posisi = posisi.orEmpty(),
    nomorPunggung = nomorPunggung?.toString().orEmpty(),
    tinggi = tinggiCm?.toString().orEmpty(),
)

data class MemberFormUiState(
    val isUbah: Boolean,
    val input: MemberInput = MemberInput(),
    val fieldErrors: Map<String, String> = emptyMap(),
    val error: String? = null,
    /** Mengambil data awal (mode ubah). */
    val isLoading: Boolean = false,
    val loadError: String? = null,
    val isSaving: Boolean = false,
    val passwordSementara: String? = null,
    /** Terisi pesan dari server setelah form selesai dan layar boleh ditutup. */
    val pesanSelesai: String? = null,
)

/** @param id null = tambah anggota. */
class MemberFormViewModel(
    private val repository: MemberRepository,
    private val authRepository: AuthRepository,
    private val id: Int?,
    private val tersimpan: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MemberFormUiState(isUbah = id != null, input = tersimpan[KEY_INPUT] ?: MemberInput())
    )
    val uiState: StateFlow<MemberFormUiState> = _uiState.asStateFlow()

    /** Pesan tambah anggota, ditahan sampai dialog password sementara ditutup. */
    private var pesanTertunda = ""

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
                    is Resource.Success ->
                        it.copy(
                            isLoading = false,
                            input = tersimpan[KEY_INPUT] ?: result.data.toInput(),
                        )
                    is Resource.Error -> it.copy(isLoading = false, loadError = result.message)
                }
            }
        }
    }

    fun onNamaChange(value: String) = edit(MemberField.NAMA) { copy(nama = value) }
    fun onNimChange(value: String) = edit(MemberField.NIM) { copy(nim = value.digitsOnly(11)) }
    fun onEmailChange(value: String) = edit(MemberField.EMAIL) { copy(email = value) }
    fun onNoHpChange(value: String) =
        edit(MemberField.NO_HP) { copy(noHp = value.digitsOnly(15)) }
    fun onAngkatanChange(value: String) =
        edit(MemberField.ANGKATAN) { copy(angkatan = value.digitsOnly(4)) }
    fun onPosisiChange(value: String) = edit(MemberField.POSISI) { copy(posisi = value) }
    fun onNomorPunggungChange(value: String) =
        edit(MemberField.NOMOR_PUNGGUNG) { copy(nomorPunggung = value.digitsOnly(2)) }
    fun onTinggiChange(value: String) =
        edit(MemberField.TINGGI) { copy(tinggi = value.digitsOnly(3)) }

    private fun edit(field: String, change: MemberInput.() -> MemberInput) {
        _uiState.update {
            it.copy(input = it.input.change(), fieldErrors = it.fieldErrors - field)
        }
        tersimpan[KEY_INPUT] = _uiState.value.input
    }

    fun simpan() {
        val state = _uiState.value
        if (state.isSaving) return

        val errors = state.input.validate()
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors, error = null) }
            return
        }

        _uiState.update { it.copy(isSaving = true, fieldErrors = emptyMap(), error = null) }
        viewModelScope.launch {
            val request = state.input.toRequest()
            if (id == null) tambah(request) else ubah(id, request)
        }
    }

    private suspend fun tambah(request: MemberRequest) {
        when (val result = repository.create(request)) {
            is Resource.Success -> {
                pesanTertunda = result.message
                _uiState.update {
                    it.copy(isSaving = false, passwordSementara = result.data.passwordSementara)
                }
            }
            is Resource.Error -> gagal(result)
        }
    }

    private suspend fun ubah(id: Int, request: MemberRequest) {
        when (val result = repository.update(id, request)) {
            is Resource.Success -> {
                // Nama di Beranda diambil dari data sesi, jadi ikut diperbarui.
                if (authRepository.currentUser.first()?.id == id) authRepository.me()
                _uiState.update { it.copy(isSaving = false, pesanSelesai = result.message) }
            }
            is Resource.Error -> gagal(result)
        }
    }

    private fun gagal(result: Resource.Error) {
        val serverErrors = result.toFieldErrors(MemberField.ALL)
        _uiState.update {
            it.copy(
                isSaving = false,
                fieldErrors = serverErrors,
                // Kalau sudah tampil di bawah field, tidak perlu diulang di atas form.
                error = result.message.takeIf { serverErrors.isEmpty() },
            )
        }
    }

    fun onPasswordDialogDitutup() =
        _uiState.update { it.copy(passwordSementara = null, pesanSelesai = pesanTertunda) }

    companion object {
        private const val KEY_INPUT = "isian"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                MemberFormViewModel(
                    repository = appContainer.memberRepository,
                    authRepository = appContainer.authRepository,
                    id = handle.get<Int>(Route.MemberForm.ARG_ID)
                        ?.takeIf { it != Route.MemberForm.ID_BARU },
                    tersimpan = handle,
                )
            }
        }
    }
}
