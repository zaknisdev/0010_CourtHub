package com.zaknis.courthub.ui.screen.ai

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.model.Pemain
import com.zaknis.courthub.data.model.ScopeAnalisis
import com.zaknis.courthub.data.model.TipeAnalisis
import com.zaknis.courthub.data.model.toPemain
import com.zaknis.courthub.data.repository.AiRepository
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.MemberRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrainingUiState(
    /** Hanya Pengurus yang bisa mengganti [scope] dan pemain. */
    val isPengurus: Boolean = false,
    val scope: ScopeAnalisis = ScopeAnalisis.PEMAIN,
    /** null = pemain belum dipilih. */
    val userId: Int? = null,
    val pemain: Pilihan<Pemain> = Pilihan(),
) {
    val siap: Boolean get() = scope == ScopeAnalisis.TIM || userId != null

    /** null = belum dipilih atau daftarnya belum dimuat. */
    val terpilih: Pemain? get() = pemain.items?.find { it.id == userId }
}

class TrainingViewModel(
    private val repository: AiRepository,
    private val memberRepository: MemberRepository,
    authRepository: AuthRepository,
    userIdAwal: Int?,
    scopeAwal: ScopeAnalisis?,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrainingUiState())
    val uiState: StateFlow<TrainingUiState> = _uiState.asStateFlow()

    val pemuat = PemuatAnalisis(
        scope = viewModelScope,
        repository = repository,
        ambilTerakhir = {
            val state = _uiState.value
            repository.terakhir(
                tipe = TipeAnalisis.LATIHAN,
                scope = state.scope,
                userId = state.userId.takeIf { state.scope == ScopeAnalisis.PEMAIN },
            )
        },
        buat = { paksa ->
            with(_uiState.value) { repository.training(scope, userId, paksa) }
        },
    )

    init {
        viewModelScope.launch {
            val user = authRepository.currentUser.filterNotNull().first()
            val isPengurus = user.role == Role.PENGURUS
            val scopeBawaan =
                if (userIdAwal == null) ScopeAnalisis.TIM else ScopeAnalisis.PEMAIN
            _uiState.update {
                if (isPengurus) {
                    it.copy(
                        isPengurus = true,
                        scope = scopeAwal ?: scopeBawaan,
                        userId = userIdAwal,
                    )
                } else {
                    it.copy(userId = user.id)
                }
            }
            if (isPengurus) muatPemain()
            muat()
        }
    }

    fun muatPemain() {
        _uiState.update { it.copy(pemain = Pilihan()) }
        viewModelScope.launch {
            val pemain = when (val result = memberRepository.semuaAktif()) {
                is Resource.Success -> Pilihan(result.data.map { it.toPemain() })
                is Resource.Error -> Pilihan(error = result.message)
            }
            _uiState.update { it.copy(pemain = pemain) }
        }
    }

    fun pilihScope(scope: ScopeAnalisis) = ganti { it.copy(scope = scope) }

    fun pilihPemain(pemain: Pemain) = ganti { it.copy(userId = pemain.id) }

    private fun ganti(ubah: (TrainingUiState) -> TrainingUiState) {
        // Hasil yang sedang ditunggu milik pilihan yang sekarang.
        if (pemuat.state.value.isMembuat) return
        val sebelum = _uiState.value
        _uiState.update(ubah)
        if (_uiState.value != sebelum) muat()
    }

    private fun muat() = if (_uiState.value.siap) pemuat.muat() else pemuat.kosongkan()

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                TrainingViewModel(
                    repository = appContainer.aiRepository,
                    memberRepository = appContainer.memberRepository,
                    authRepository = appContainer.authRepository,
                    userIdAwal = handle.get<Int>(Route.AiTraining.ARG_USER_ID)
                        ?.takeIf { it != Route.AiTraining.TANPA_USER },
                    scopeAwal = ScopeAnalisis.entries
                        .find { it.kode == handle[Route.AiTraining.ARG_SCOPE] },
                )
            }
        }
    }
}
