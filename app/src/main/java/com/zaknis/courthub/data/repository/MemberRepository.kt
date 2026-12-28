package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.dto.ApiResponse
import com.zaknis.courthub.data.remote.dto.ChangeRoleRequest
import com.zaknis.courthub.data.remote.dto.CreatedMemberDto
import com.zaknis.courthub.data.remote.dto.FotoDto
import com.zaknis.courthub.data.remote.dto.MemberDto
import com.zaknis.courthub.data.remote.dto.MemberPageDto
import com.zaknis.courthub.data.remote.dto.MemberRequest
import com.zaknis.courthub.data.remote.dto.MemberStatus
import com.zaknis.courthub.data.remote.dto.RejectRequest
import com.zaknis.courthub.data.remote.dto.TempPasswordDto
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.safeApiCall

/** Kelola anggota. Semua endpoint di sini khusus Pengurus. */
class MemberRepository(
    private val api: ApiService,
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
) {
    /** Parameter null atau kosong berarti tanpa filter tersebut. */
    suspend fun list(
        page: Int,
        limit: Int = PAGE_SIZE,
        q: String = "",
        posisi: String? = null,
        angkatan: Int? = null,
        status: String? = null,
    ): Resource<MemberPageDto> = call {
        api.members(q.trim().ifEmpty { null }, posisi, angkatan, status, page, limit)
    }

    /** Semua anggota aktif, dari semua halaman. */
    suspend fun semuaAktif(): Resource<List<MemberDto>> {
        val semua = mutableListOf<MemberDto>()
        var page = 1
        while (true) {
            when (val result = list(page, limit = LIMIT_MAKS, status = MemberStatus.AKTIF)) {
                is Resource.Error -> return result
                is Resource.Success -> {
                    semua += result.data.items
                    if (page >= result.data.pagination.totalPages) {
                        return Resource.Success(semua.distinctBy { it.id }, result.message)
                    }
                    page++
                }
            }
        }
    }

    suspend fun detail(id: Int): Resource<MemberDto> = call { api.member(id) }

    suspend fun create(request: MemberRequest): Resource<CreatedMemberDto> =
        call { api.createMember(request) }

    suspend fun update(id: Int, request: MemberRequest): Resource<MemberDto> =
        call { api.updateMember(id, request) }

    suspend fun approve(id: Int): Resource<MemberDto> = call { api.approveMember(id) }

    suspend fun reject(id: Int, alasan: String): Resource<MemberDto> =
        call { api.rejectMember(id, RejectRequest(alasan.trim().ifEmpty { null })) }

    suspend fun deactivate(id: Int): Resource<MemberDto> = call { api.deactivateMember(id) }

    suspend fun activate(id: Int): Resource<MemberDto> = call { api.activateMember(id) }

    suspend fun changeRole(id: Int, role: String): Resource<MemberDto> =
        call { api.changeMemberRole(id, ChangeRoleRequest(role)) }

    suspend fun resetPassword(id: Int): Resource<TempPasswordDto> =
        call { api.resetMemberPassword(id) }

    suspend fun gantiFoto(id: Int, jpeg: ByteArray): Resource<FotoDto> =
        simpanFoto(id, call { api.uploadMemberPhoto(id, fotoPart(jpeg)) })

    suspend fun hapusFoto(id: Int): Resource<FotoDto> =
        simpanFoto(id, call { api.deleteMemberPhoto(id) })

    private suspend fun simpanFoto(id: Int, result: Resource<FotoDto>): Resource<FotoDto> {
        if (result is Resource.Success) profileRepository.onFotoBerubah(id, result.data.fotoUrl)
        return result
    }

    private suspend fun <T : Any> call(block: suspend () -> ApiResponse<T>): Resource<T> =
        authRepository.cekPeran(safeApiCall(block))

    companion object {
        const val PAGE_SIZE = 20
        private const val LIMIT_MAKS = 100
    }
}
