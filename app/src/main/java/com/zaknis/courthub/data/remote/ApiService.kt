package com.zaknis.courthub.data.remote

import com.zaknis.courthub.data.remote.dto.ApiResponse
import com.zaknis.courthub.data.remote.dto.ChangePasswordRequest
import com.zaknis.courthub.data.remote.dto.HealthDto
import com.zaknis.courthub.data.remote.dto.LoginDto
import com.zaknis.courthub.data.remote.dto.LoginRequest
import com.zaknis.courthub.data.remote.dto.RefreshRequest
import com.zaknis.courthub.data.remote.dto.RegisterRequest
import com.zaknis.courthub.data.remote.dto.TokenPairDto
import com.zaknis.courthub.data.remote.dto.UserDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT

interface ApiService {

    @GET("health")
    suspend fun health(): ApiResponse<HealthDto>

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
}
