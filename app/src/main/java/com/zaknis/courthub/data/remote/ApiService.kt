package com.zaknis.courthub.data.remote

import com.zaknis.courthub.data.remote.dto.ApiResponse
import com.zaknis.courthub.data.remote.dto.CancelScheduleRequest
import com.zaknis.courthub.data.remote.dto.ChangePasswordRequest
import com.zaknis.courthub.data.remote.dto.ChangeRoleRequest
import com.zaknis.courthub.data.remote.dto.CreatedMemberDto
import com.zaknis.courthub.data.remote.dto.FotoDto
import com.zaknis.courthub.data.remote.dto.HealthDto
import com.zaknis.courthub.data.remote.dto.LoginDto
import com.zaknis.courthub.data.remote.dto.LoginRequest
import com.zaknis.courthub.data.remote.dto.MemberDto
import com.zaknis.courthub.data.remote.dto.MemberPageDto
import com.zaknis.courthub.data.remote.dto.MemberRequest
import com.zaknis.courthub.data.remote.dto.ProfileRequest
import com.zaknis.courthub.data.remote.dto.RefreshRequest
import com.zaknis.courthub.data.remote.dto.RegisterRequest
import com.zaknis.courthub.data.remote.dto.RejectRequest
import com.zaknis.courthub.data.remote.dto.ScheduleDto
import com.zaknis.courthub.data.remote.dto.SchedulePageDto
import com.zaknis.courthub.data.remote.dto.ScheduleRequest
import com.zaknis.courthub.data.remote.dto.TempPasswordDto
import com.zaknis.courthub.data.remote.dto.TokenPairDto
import com.zaknis.courthub.data.remote.dto.UserDto
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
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

    @GET("profile")
    suspend fun profile(): ApiResponse<UserDto>

    @PATCH("profile")
    suspend fun updateProfile(@Body body: ProfileRequest): ApiResponse<UserDto>

    @Multipart
    @POST("profile/photo")
    suspend fun uploadProfilePhoto(@Part foto: MultipartBody.Part): ApiResponse<FotoDto>

    @DELETE("profile/photo")
    suspend fun deleteProfilePhoto(): ApiResponse<FotoDto>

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

    @Multipart
    @POST("members/{id}/photo")
    suspend fun uploadMemberPhoto(
        @Path("id") id: Int,
        @Part foto: MultipartBody.Part,
    ): ApiResponse<FotoDto>

    @DELETE("members/{id}/photo")
    suspend fun deleteMemberPhoto(@Path("id") id: Int): ApiResponse<FotoDto>

    /** @param bulan "YYYY-MM". Kalau diisi, semua jadwal bulan itu dikirim tanpa pagination. */
    @GET("schedules")
    suspend fun schedules(
        @Query("q") q: String? = null,
        @Query("dari") dari: String? = null,
        @Query("sampai") sampai: String? = null,
        @Query("status") status: String? = null,
        @Query("bulan") bulan: String? = null,
        @Query("page") page: Int? = null,
        @Query("limit") limit: Int? = null,
    ): ApiResponse<SchedulePageDto>

    @GET("schedules/{id}")
    suspend fun schedule(@Path("id") id: Int): ApiResponse<ScheduleDto>

    @POST("schedules")
    suspend fun createSchedule(@Body body: ScheduleRequest): ApiResponse<Any>

    @PUT("schedules/{id}")
    suspend fun updateSchedule(
        @Path("id") id: Int,
        @Body body: ScheduleRequest,
    ): ApiResponse<Any>

    @PATCH("schedules/{id}/cancel")
    suspend fun cancelSchedule(
        @Path("id") id: Int,
        @Body body: CancelScheduleRequest,
    ): ApiResponse<Any>

    @DELETE("schedules/{id}")
    suspend fun deleteSchedule(@Path("id") id: Int): ApiResponse<Any>
}
