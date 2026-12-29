package com.zaknis.courthub.ui.screen.profil

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.remote.dto.FotoDto
import com.zaknis.courthub.data.remote.dto.UserDto
import com.zaknis.courthub.data.repository.ProfileRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.FotoProcessor
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.Validators
import com.zaknis.courthub.util.digitsOnly
import com.zaknis.courthub.util.pesanAksi
import com.zaknis.courthub.util.toFieldErrors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Nama field sesuai backend, supaya error 400 bisa langsung dipasangkan. */
object ProfilField {
    const val NO_HP = "no_hp"
    const val TINGGI = "tinggi_cm"

    val ALL = setOf(NO_HP, TINGGI)
}

data class ProfilUiState(
    /** Data terakhir dari server, null = belum termuat. */
    val user: UserDto? = null,
    val loadError: String? = null,
    val noHp: String = "",
    val tinggi: String = "",
    /** Error dari server, dihapus saat fieldnya diubah. */
    val serverErrors: Map<String, String> = emptyMap(),
    val isSaving: Boolean = false,
    val isFotoDiproses: Boolean = false,
    val pesan: String? = null,
) {
    /** Isian yang berbeda dari data server, null = tidak berubah. */
    val noHpBaru: String? get() = noHp.takeIf { it != user?.noHp.orEmpty() }
    val tinggiBaru: String? get() = tinggi.takeIf { it != user?.tinggiCm?.toString().orEmpty() }

    /** Hanya field yang diubah yang divalidasi, karena hanya itu yang dikirim. */
    private val inputErrors: Map<String, String>
        get() = buildMap {
            noHpBaru?.let(Validators::noHp)?.let { put(ProfilField.NO_HP, it) }
            tinggiBaru?.let(Validators::tinggiProfil)?.let { put(ProfilField.TINGGI, it) }
        }

    val fieldErrors: Map<String, String> get() = serverErrors + inputErrors

    val isSibuk: Boolean get() = isSaving || isFotoDiproses

    val bisaSimpan: Boolean
        get() = user != null && !isSibuk && (noHpBaru != null || tinggiBaru != null) &&
            inputErrors.isEmpty()
}

class ProfilViewModel(
    private val repository: ProfileRepository,
    private val fotoProcessor: FotoProcessor,
    private val tersimpan: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfilUiState())
    val uiState: StateFlow<ProfilUiState> = _uiState.asStateFlow()

    init {
        muat()
    }

    fun muat() {
        _uiState.update { it.copy(loadError = null) }
        viewModelScope.launch {
            when (val result = repository.profil()) {
                is Resource.Success -> {
                    tampilkan(result.data)
                    pulihkanIsian()
                }
                is Resource.Error -> _uiState.update { it.copy(loadError = result.message) }
            }
        }
    }

    private fun tampilkan(user: UserDto) = _uiState.update {
        it.copy(
            user = user,
            noHp = user.noHp.orEmpty(),
            tinggi = user.tinggiCm?.toString().orEmpty(),
            serverErrors = emptyMap(),
        )
    }

    /** Isian yang belum disimpan saat sistem mematikan aplikasi di latar. */
    private fun pulihkanIsian() = _uiState.update {
        it.copy(
            noHp = tersimpan[ProfilField.NO_HP] ?: it.noHp,
            tinggi = tersimpan[ProfilField.TINGGI] ?: it.tinggi,
        )
    }

    fun onNoHpChange(value: String) {
        val noHp = value.digitsOnly(15)
        tersimpan[ProfilField.NO_HP] = noHp
        _uiState.update {
            it.copy(noHp = noHp, serverErrors = it.serverErrors - ProfilField.NO_HP)
        }
    }

    fun onTinggiChange(value: String) {
        val tinggi = value.digitsOnly(3)
        tersimpan[ProfilField.TINGGI] = tinggi
        _uiState.update {
            it.copy(tinggi = tinggi, serverErrors = it.serverErrors - ProfilField.TINGGI)
        }
    }

    fun simpan() {
        val state = _uiState.value
        if (!state.bisaSimpan) return
        _uiState.update { it.copy(isSaving = true, serverErrors = emptyMap()) }
        viewModelScope.launch {
            val result = repository.ubah(state.noHpBaru, state.tinggiBaru)
            when (result) {
                is Resource.Success -> {
                    tampilkan(result.data)
                    tersimpan.remove<String>(ProfilField.NO_HP)
                    tersimpan.remove<String>(ProfilField.TINGGI)
                    _uiState.update { it.copy(isSaving = false, pesan = result.pesanAksi()) }
                }
                is Resource.Error -> {
                    val errors = result.toFieldErrors(ProfilField.ALL)
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            serverErrors = errors,
                            pesan = result.pesanAksi().takeIf { errors.isEmpty() },
                        )
                    }
                }
            }
        }
    }

    fun gantiFoto(uri: Uri) = prosesFoto {
        val jpeg = fotoProcessor.siapkan(uri)
        if (jpeg == null) {
            Resource.Error(FotoProcessor.MSG_GAGAL_DIBACA)
        } else {
            repository.gantiFoto(jpeg)
        }
    }

    fun hapusFoto() = prosesFoto { repository.hapusFoto() }

    private fun prosesFoto(aksi: suspend () -> Resource<FotoDto>) {
        if (_uiState.value.isSibuk) return
        _uiState.update { it.copy(isFotoDiproses = true) }
        viewModelScope.launch {
            val result = aksi()
            _uiState.update {
                it.copy(
                    isFotoDiproses = false,
                    // Isian yang belum disimpan tidak ikut tertimpa.
                    user = if (result is Resource.Success) {
                        it.user?.copy(fotoUrl = result.data.fotoUrl)
                    } else {
                        it.user
                    },
                    pesan = result.pesanAksi(),
                )
            }
        }
    }

    fun onPesanTampil() = _uiState.update { it.copy(pesan = null) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ProfilViewModel(
                    appContainer.profileRepository,
                    appContainer.fotoProcessor,
                    createSavedStateHandle(),
                )
            }
        }
    }
}
