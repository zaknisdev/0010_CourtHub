package com.zaknis.courthub.ui.screen.member

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.remote.dto.FotoDto
import com.zaknis.courthub.data.remote.dto.MemberDto
import com.zaknis.courthub.data.remote.dto.MemberStatus
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.MemberRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.util.FotoProcessor
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.pesanAksi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MemberAction { NONAKTIFKAN, AKTIFKAN, JADIKAN_PENGURUS, JADIKAN_ANGGOTA, RESET_PASSWORD }

/** Aksi yang berlaku untuk [member], mengikuti aturan backend. */
internal fun availableActions(member: MemberDto, currentUserId: Int?): List<MemberAction> {
    // Akun sendiri tidak bisa dinonaktifkan, diturunkan, atau direset. Pendaftar diproses di daftar.
    if (member.id == currentUserId || member.status == MemberStatus.MENUNGGU) return emptyList()
    if (member.status != MemberStatus.AKTIF) {
        return listOf(MemberAction.AKTIFKAN, MemberAction.RESET_PASSWORD)
    }
    return listOf(
        MemberAction.NONAKTIFKAN,
        if (member.role == Role.PENGURUS) {
            MemberAction.JADIKAN_ANGGOTA
        } else {
            MemberAction.JADIKAN_PENGURUS
        },
        MemberAction.RESET_PASSWORD,
    )
}

data class MemberDetailUiState(
    val member: MemberDto? = null,
    val actions: List<MemberAction> = emptyList(),
    val error: String? = null,
    val isProcessing: Boolean = false,
    /** Bagian dari [isProcessing]: yang sedang berjalan adalah ganti atau hapus foto. */
    val isFotoDiproses: Boolean = false,
    val passwordSementara: String? = null,
    val pesan: String? = null,
)

class MemberDetailViewModel(
    private val repository: MemberRepository,
    private val authRepository: AuthRepository,
    private val fotoProcessor: FotoProcessor,
    private val id: Int,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MemberDetailUiState())
    val uiState: StateFlow<MemberDetailUiState> = _uiState.asStateFlow()

    private var muatJob: Job? = null

    /** Pesan reset password, ditahan sampai dialog password sementara ditutup. */
    private var pesanTertunda: String? = null

    /** Dipanggil setiap layar tampil, termasuk saat kembali dari form. */
    fun muat() {
        muatJob?.cancel()
        _uiState.update { it.copy(error = null) }
        muatJob = viewModelScope.launch {
            when (val result = repository.detail(id)) {
                is Resource.Success -> tampilkan(result.data)
                is Resource.Error -> _uiState.update {
                    if (it.member == null) {
                        it.copy(error = result.message)
                    } else {
                        it.copy(pesan = result.pesanAksi())
                    }
                }
            }
        }
    }

    private suspend fun tampilkan(member: MemberDto) {
        val currentUserId = authRepository.currentUser.first()?.id
        _uiState.update {
            it.copy(member = member, actions = availableActions(member, currentUserId))
        }
    }

    fun jalankan(action: MemberAction) {
        if (_uiState.value.isProcessing) return
        _uiState.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            when (action) {
                MemberAction.NONAKTIFKAN -> selesai(repository.deactivate(id))
                MemberAction.AKTIFKAN -> selesai(repository.activate(id))
                MemberAction.JADIKAN_PENGURUS ->
                    selesai(repository.changeRole(id, Role.PENGURUS))
                MemberAction.JADIKAN_ANGGOTA -> selesai(repository.changeRole(id, Role.ANGGOTA))
                MemberAction.RESET_PASSWORD -> resetPassword()
            }
        }
    }

    private suspend fun selesai(result: Resource<MemberDto>) {
        if (result is Resource.Success) tampilkan(result.data)
        _uiState.update { it.copy(isProcessing = false, pesan = result.pesanAksi()) }
        muatSetelahAksi(result)
    }

    private suspend fun resetPassword() {
        val result = repository.resetPassword(id)
        _uiState.update {
            when (result) {
                is Resource.Success -> {
                    pesanTertunda = result.message
                    it.copy(isProcessing = false, passwordSementara = result.data.passwordSementara)
                }
                is Resource.Error -> it.copy(isProcessing = false, pesan = result.pesanAksi())
            }
        }
        muatSetelahAksi(result)
    }

    fun gantiFoto(uri: Uri) = prosesFoto {
        val jpeg = fotoProcessor.siapkan(uri)
        if (jpeg == null) {
            Resource.Error(FotoProcessor.MSG_GAGAL_DIBACA)
        } else {
            repository.gantiFoto(id, jpeg)
        }
    }

    fun hapusFoto() = prosesFoto { repository.hapusFoto(id) }

    private fun prosesFoto(aksi: suspend () -> Resource<FotoDto>) {
        if (_uiState.value.isProcessing) return
        _uiState.update { it.copy(isProcessing = true, isFotoDiproses = true) }
        viewModelScope.launch {
            val result = aksi()
            _uiState.update {
                it.copy(
                    isProcessing = false,
                    isFotoDiproses = false,
                    member = if (result is Resource.Success) {
                        it.member?.copy(fotoUrl = result.data.fotoUrl)
                    } else {
                        it.member
                    },
                    pesan = result.pesanAksi(),
                )
            }
        }
    }

    /** Dilewati kalau jaringan putus, supaya pesan error yang sama tidak muncul dua kali. */
    private fun muatSetelahAksi(result: Resource<*>) {
        if (result !is Resource.Error || result.code != null) muat()
    }

    fun onPasswordDialogDitutup() {
        _uiState.update { it.copy(passwordSementara = null, pesan = pesanTertunda) }
        pesanTertunda = null
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                MemberDetailViewModel(
                    repository = appContainer.memberRepository,
                    authRepository = appContainer.authRepository,
                    fotoProcessor = appContainer.fotoProcessor,
                    id = checkNotNull(handle[Route.MemberDetail.ARG_ID]),
                )
            }
        }
    }
}
