package com.zaknis.courthub.data.remote

import com.zaknis.courthub.data.remote.dto.ApiResponse
import com.zaknis.courthub.data.remote.dto.ChangePasswordRequest
import com.zaknis.courthub.data.remote.dto.ChangeRoleRequest
import com.zaknis.courthub.data.remote.dto.CreatedMemberDto
import com.zaknis.courthub.data.remote.dto.HealthDto
import com.zaknis.courthub.data.remote.dto.LoginDto
import com.zaknis.courthub.data.remote.dto.LoginRequest
import com.zaknis.courthub.data.remote.dto.MemberDto
import com.zaknis.courthub.data.remote.dto.MemberPageDto
import com.zaknis.courthub.data.remote.dto.MemberRequest
import com.zaknis.courthub.data.remote.dto.RefreshRequest
import com.zaknis.courthub.data.remote.dto.RegisterRequest
import com.zaknis.courthub.data.remote.dto.RejectRequest
import com.zaknis.courthub.data.remote.dto.TempPasswordDto
import com.zaknis.courthub.data.remote.dto.TokenPairDto
import com.zaknis.courthub.data.remote.dto.UserDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Tag

interface ApiService {

    @GET("health")
    suspend fun health(@Tag server: ServerOverride): ApiResponse<HealthDto>

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): ApiResponse<UserDto>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): ApiResponse<LoginDto>

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): ApiResponse<TokenPairDto>

    @POST("auth/logout")
    suspend fun logout(): ApiResponse<Any>

    @GET("auth/me")
    suspend fun me(): ApiResponse<UserDto>

    @PUT("auth/password")
    suspend fun changePassword(@Body body: ChangePasswordRequest): ApiResponse<Any>

    @GET("members")
    suspend fun members(
        @Query("q") q: String?,
        @Query("posisi") posisi: String?,
        @Query("angkatan") angkatan: Int?,
        @Query("status") status: String?,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): ApiResponse<MemberPageDto>

    @GET("members/{id}")
    suspend fun member(@Path("id") id: Int): ApiResponse<MemberDto>

    @POST("members")
    suspend fun createMember(@Body body: MemberRequest): ApiResponse<CreatedMemberDto>

    @PUT("members/{id}")
    suspend fun updateMember(
        @Path("id") id: Int,
        @Body body: MemberRequest,
    ): ApiResponse<MemberDto>

    @PATCH("members/{id}/approve")
    suspend fun approveMember(@Path("id") id: Int): ApiResponse<MemberDto>

    @PATCH("members/{id}/reject")
    suspend fun rejectMember(
        @Path("id") id: Int,
        @Body body: RejectRequest,
    ): ApiResponse<MemberDto>

    @PATCH("members/{id}/deactivate")
    suspend fun deactivateMember(@Path("id") id: Int): ApiResponse<MemberDto>

    @PATCH("members/{id}/activate")
    suspend fun activateMember(@Path("id") id: Int): ApiResponse<MemberDto>

    @PATCH("members/{id}/role")
    suspend fun changeMemberRole(
        @Path("id") id: Int,
        @Body body: ChangeRoleRequest,
    ): ApiResponse<MemberDto>

    @POST("members/{id}/reset-password")
    suspend fun resetMemberPassword(@Path("id") id: Int): ApiResponse<TempPasswordDto>
}
