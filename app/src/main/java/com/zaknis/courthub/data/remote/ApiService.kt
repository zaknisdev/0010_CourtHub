package com.zaknis.courthub.data.remote

import com.zaknis.courthub.data.remote.dto.ActiveSessionDto
import com.zaknis.courthub.data.remote.dto.AiAnalysisDto
import com.zaknis.courthub.data.remote.dto.AiAnalysisPageDto
import com.zaknis.courthub.data.remote.dto.AiEvaluationRequest
import com.zaknis.courthub.data.remote.dto.AiQuotaDto
import com.zaknis.courthub.data.remote.dto.AiStartingFiveRequest
import com.zaknis.courthub.data.remote.dto.AiTrainingRequest
import com.zaknis.courthub.data.remote.dto.AnggotaDashboardDto
import com.zaknis.courthub.data.remote.dto.ApiResponse
import com.zaknis.courthub.data.remote.dto.CancelMatchRequest
import com.zaknis.courthub.data.remote.dto.CancelScheduleRequest
import com.zaknis.courthub.data.remote.dto.ChangePasswordRequest
import com.zaknis.courthub.data.remote.dto.ChangeRoleRequest
import com.zaknis.courthub.data.remote.dto.CreatedMemberDto
import com.zaknis.courthub.data.remote.dto.FeeDetailDto
import com.zaknis.courthub.data.remote.dto.FeePageDto
import com.zaknis.courthub.data.remote.dto.FeeReasonRequest
import com.zaknis.courthub.data.remote.dto.FeeRecapDto
import com.zaknis.courthub.data.remote.dto.FeeRequest
import com.zaknis.courthub.data.remote.dto.FotoDto
import com.zaknis.courthub.data.remote.dto.MyFeesDto
import com.zaknis.courthub.data.remote.dto.HealthDto
import com.zaknis.courthub.data.remote.dto.LeaderboardDto
import com.zaknis.courthub.data.remote.dto.LoginDto
import com.zaknis.courthub.data.remote.dto.LoginRequest
import com.zaknis.courthub.data.remote.dto.MatchDto
import com.zaknis.courthub.data.remote.dto.MatchPageDto
import com.zaknis.courthub.data.remote.dto.MatchRequest
import com.zaknis.courthub.data.remote.dto.MatchStatsDto
import com.zaknis.courthub.data.remote.dto.MatchStatsRequest
import com.zaknis.courthub.data.remote.dto.MemberDto
import com.zaknis.courthub.data.remote.dto.MemberPageDto
import com.zaknis.courthub.data.remote.dto.MemberRequest
import com.zaknis.courthub.data.remote.dto.MyAttendanceDto
import com.zaknis.courthub.data.remote.dto.NewNotificationsDto
import com.zaknis.courthub.data.remote.dto.NotificationPageDto
import com.zaknis.courthub.data.remote.dto.OpenSessionRequest
import com.zaknis.courthub.data.remote.dto.OpenedSessionDto
import com.zaknis.courthub.data.remote.dto.PengurusDashboardDto
import com.zaknis.courthub.data.remote.dto.PermissionRequest
import com.zaknis.courthub.data.remote.dto.PlayerStatsDto
import com.zaknis.courthub.data.remote.dto.PlayerSummaryPageDto
import com.zaknis.courthub.data.remote.dto.ProfileRequest
import com.zaknis.courthub.data.remote.dto.RecapDto
import com.zaknis.courthub.data.remote.dto.RecordRequest
import com.zaknis.courthub.data.remote.dto.RefreshRequest
import com.zaknis.courthub.data.remote.dto.RegisterRequest
import com.zaknis.courthub.data.remote.dto.RejectRequest
import com.zaknis.courthub.data.remote.dto.ReportDto
import com.zaknis.courthub.data.remote.dto.RingkasanDto
import com.zaknis.courthub.data.remote.dto.RosterRequest
import com.zaknis.courthub.data.remote.dto.SavedStatsDto
import com.zaknis.courthub.data.remote.dto.ScanRequest
import com.zaknis.courthub.data.remote.dto.ScanResultDto
import com.zaknis.courthub.data.remote.dto.ScheduleDto
import com.zaknis.courthub.data.remote.dto.SchedulePageDto
import com.zaknis.courthub.data.remote.dto.ScheduleRequest
import com.zaknis.courthub.data.remote.dto.ScoreRequest
import com.zaknis.courthub.data.remote.dto.SessionDetailDto
import com.zaknis.courthub.data.remote.dto.SessionPageDto
import com.zaknis.courthub.data.remote.dto.StatRequest
import com.zaknis.courthub.data.remote.dto.StatSearchPageDto
import com.zaknis.courthub.data.remote.dto.TempPasswordDto
import com.zaknis.courthub.data.remote.dto.TokenPairDto
import com.zaknis.courthub.data.remote.dto.UnreadCountDto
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

    @POST("attendance/sessions")
    suspend fun openSession(@Body body: OpenSessionRequest): ApiResponse<OpenedSessionDto>

    @PATCH("attendance/sessions/{id}/close")
    suspend fun closeSession(@Path("id") id: Int): ApiResponse<RingkasanDto>

    @GET("attendance/sessions")
    suspend fun sessions(
        @Query("status") status: String? = null,
        @Query("dari") dari: String? = null,
        @Query("sampai") sampai: String? = null,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): ApiResponse<SessionPageDto>

    @GET("attendance/sessions/{id}")
    suspend fun session(@Path("id") id: Int): ApiResponse<SessionDetailDto>

    /** `data` null kalau tidak ada sesi yang terbuka hari ini. */
    @GET("attendance/sessions/active")
    suspend fun activeSession(): ApiResponse<ActiveSessionDto>

    @PATCH("attendance/records/{id}")
    suspend fun updateRecord(
        @Path("id") id: Int,
        @Body body: RecordRequest,
    ): ApiResponse<Any>

    @POST("attendance/sessions/{id}/records")
    suspend fun createRecord(
        @Path("id") sessionId: Int,
        @Body body: RecordRequest,
    ): ApiResponse<Any>

    @GET("attendance/recap")
    suspend fun attendanceRecap(
        @Query("dari") dari: String,
        @Query("sampai") sampai: String,
        @Query("q") q: String?,
    ): ApiResponse<RecapDto>

    @POST("attendance/scan")
    suspend fun scanAttendance(@Body body: ScanRequest): ApiResponse<ScanResultDto>

    @POST("attendance/permission")
    suspend fun requestPermission(@Body body: PermissionRequest): ApiResponse<Any>

    @GET("attendance/me")
    suspend fun myAttendance(
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): ApiResponse<MyAttendanceDto>

    @GET("matches")
    suspend fun matches(
        @Query("q") q: String?,
        @Query("jenis") jenis: String?,
        @Query("status") status: String?,
        @Query("hasil") hasil: String?,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): ApiResponse<MatchPageDto>

    @GET("matches/{id}")
    suspend fun match(@Path("id") id: Int): ApiResponse<MatchDto>

    @POST("matches")
    suspend fun createMatch(@Body body: MatchRequest): ApiResponse<Any>

    @PUT("matches/{id}")
    suspend fun updateMatch(@Path("id") id: Int, @Body body: MatchRequest): ApiResponse<Any>

    @PUT("matches/{id}/roster")
    suspend fun updateRoster(@Path("id") id: Int, @Body body: RosterRequest): ApiResponse<Any>

    @PUT("matches/{id}/score")
    suspend fun updateScore(@Path("id") id: Int, @Body body: ScoreRequest): ApiResponse<Any>

    @PATCH("matches/{id}/cancel")
    suspend fun cancelMatch(
        @Path("id") id: Int,
        @Body body: CancelMatchRequest,
    ): ApiResponse<Any>

    @DELETE("matches/{id}")
    suspend fun deleteMatch(@Path("id") id: Int): ApiResponse<Any>

    @GET("matches/{id}/stats")
    suspend fun matchStats(@Path("id") matchId: Int): ApiResponse<MatchStatsDto>

    @PUT("matches/{id}/stats")
    suspend fun saveMatchStats(
        @Path("id") matchId: Int,
        @Body body: MatchStatsRequest,
    ): ApiResponse<SavedStatsDto>

    @PUT("stats/{id}")
    suspend fun updateStat(@Path("id") id: Int, @Body body: StatRequest): ApiResponse<Any>

    @DELETE("stats/{id}")
    suspend fun deleteStat(@Path("id") id: Int): ApiResponse<Any>

    @GET("stats/players")
    suspend fun playerStatsList(
        @Query("q") q: String?,
        @Query("posisi") posisi: String?,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): ApiResponse<PlayerSummaryPageDto>

    /** @param n jumlah pertandingan terakhir di `tren`. */
    @GET("stats/players/{id}")
    suspend fun playerStats(
        @Path("id") userId: Int,
        @Query("n") n: Int,
    ): ApiResponse<PlayerStatsDto>

    @GET("stats/me")
    suspend fun myStats(@Query("n") n: Int): ApiResponse<PlayerStatsDto>

    @GET("stats/leaderboard")
    suspend fun leaderboard(
        @Query("kategori") kategori: String,
        @Query("jenis") jenis: String?,
        @Query("limit") limit: Int,
    ): ApiResponse<LeaderboardDto>

    @GET("stats/search")
    suspend fun searchStats(
        @Query("q") q: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): ApiResponse<StatSearchPageDto>

    @GET("fees")
    suspend fun fees(
        @Query("q") q: String?,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): ApiResponse<FeePageDto>

    @GET("fees/{id}")
    suspend fun fee(
        @Path("id") id: Int,
        @Query("q") q: String?,
        @Query("status") status: String?,
    ): ApiResponse<FeeDetailDto>

    @POST("fees")
    suspend fun createFee(@Body body: FeeRequest): ApiResponse<Any>

    @PUT("fees/{id}")
    suspend fun updateFee(@Path("id") id: Int, @Body body: FeeRequest): ApiResponse<Any>

    @DELETE("fees/{id}")
    suspend fun deleteFee(@Path("id") id: Int): ApiResponse<Any>

    @POST("fees/{id}/sync")
    suspend fun syncFee(@Path("id") id: Int): ApiResponse<Any>

    @PATCH("fees/payments/{id}/verify")
    suspend fun verifyPayment(@Path("id") paymentId: Int): ApiResponse<Any>

    @PATCH("fees/payments/{id}/cash")
    suspend fun cashPayment(@Path("id") paymentId: Int): ApiResponse<Any>

    @PATCH("fees/payments/{id}/reject")
    suspend fun rejectPayment(
        @Path("id") paymentId: Int,
        @Body body: FeeReasonRequest,
    ): ApiResponse<Any>

    @PATCH("fees/payments/{id}/revert")
    suspend fun revertPayment(
        @Path("id") paymentId: Int,
        @Body body: FeeReasonRequest,
    ): ApiResponse<Any>

    @GET("fees/recap")
    suspend fun feeRecap(
        @Query("dari") dari: String?,
        @Query("sampai") sampai: String?,
    ): ApiResponse<FeeRecapDto>

    @POST("fees/reminders/run")
    suspend fun runFeeReminders(): ApiResponse<Any>

    @GET("fees/me")
    suspend fun myFees(
        @Query("q") q: String?,
        @Query("status") status: String?,
    ): ApiResponse<MyFeesDto>

    @Multipart
    @POST("fees/payments/{id}/proof")
    suspend fun uploadProof(
        @Path("id") paymentId: Int,
        @Part bukti: MultipartBody.Part,
    ): ApiResponse<Any>

    // Waktu tunggu endpoint /ai lebih lama, lihat AiTimeoutInterceptor.

    @POST("ai/evaluation")
    suspend fun aiEvaluation(@Body body: AiEvaluationRequest): ApiResponse<AiAnalysisDto>

    @POST("ai/training")
    suspend fun aiTraining(@Body body: AiTrainingRequest): ApiResponse<AiAnalysisDto>

    @POST("ai/starting-five")
    suspend fun aiStartingFive(@Body body: AiStartingFiveRequest): ApiResponse<AiAnalysisDto>

    @GET("ai/analyses")
    suspend fun aiAnalyses(
        @Query("tipe") tipe: String?,
        @Query("user_id") userId: Int?,
        @Query("match_id") matchId: Int?,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): ApiResponse<AiAnalysisPageDto>

    @GET("ai/analyses/{id}")
    suspend fun aiAnalysis(@Path("id") id: Int): ApiResponse<AiAnalysisDto>

    @GET("ai/quota")
    suspend fun aiQuota(): ApiResponse<AiQuotaDto>

    @GET("notifications")
    suspend fun notifications(
        @Query("tipe") tipe: String?,
        @Query("belum_dibaca") belumDibaca: Boolean?,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): ApiResponse<NotificationPageDto>

    @GET("notifications/unread-count")
    suspend fun unreadNotifications(): ApiResponse<UnreadCountDto>

    /** @param afterId null = jawabannya hanya berisi `latest_id`. */
    @GET("notifications/since")
    suspend fun notificationsSince(
        @Query("after_id") afterId: Int?,
        @Query("limit") limit: Int,
    ): ApiResponse<NewNotificationsDto>

    @PATCH("notifications/{id}/read")
    suspend fun readNotification(@Path("id") id: Int): ApiResponse<Any>

    @PATCH("notifications/read-all")
    suspend fun readAllNotifications(@Query("tipe") tipe: String?): ApiResponse<Any>

    @DELETE("notifications/{id}")
    suspend fun deleteNotification(@Path("id") id: Int): ApiResponse<Any>

    @GET("dashboard/pengurus")
    suspend fun pengurusDashboard(): ApiResponse<PengurusDashboardDto>

    @GET("dashboard/anggota")
    suspend fun anggotaDashboard(): ApiResponse<AnggotaDashboardDto>

    @GET("reports/attendance")
    suspend fun attendanceReport(
        @Query("dari") dari: String,
        @Query("sampai") sampai: String,
    ): ApiResponse<ReportDto>

    @GET("reports/fees")
    suspend fun feeReport(
        @Query("dari") dari: String,
        @Query("sampai") sampai: String,
    ): ApiResponse<ReportDto>

    @GET("reports/stats")
    suspend fun statReport(
        @Query("dari") dari: String,
        @Query("sampai") sampai: String,
        @Query("jenis") jenis: String?,
    ): ApiResponse<ReportDto>
}
