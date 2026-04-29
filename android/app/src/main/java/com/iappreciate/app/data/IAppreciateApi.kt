package com.iappreciate.app.data

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

interface IAppreciateApi {
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("auth/google")
    suspend fun googleLogin(@Body request: GoogleLoginRequest): AuthResponse

    @POST("contacts/sync")
    suspend fun syncContacts(
        @Header("X-Dev-User-Id") devUserId: Int,
        @Body request: ContactsSyncRequest
    ): List<ContactDto>

    @GET("contacts")
    suspend fun contacts(@Header("X-Dev-User-Id") devUserId: Int): List<ContactDto>

    @POST("tokens/send")
    suspend fun sendToken(
        @Header("X-Dev-User-Id") devUserId: Int,
        @Body request: TokenSendRequest
    ): TokenSendResponse

    @GET("tokens/history")
    suspend fun tokenHistory(@Header("X-Dev-User-Id") devUserId: Int): TokenHistoryResponse

    @POST("blocks/{userId}")
    suspend fun blockUser(
        @Header("X-Dev-User-Id") devUserId: Int,
        @Path("userId") userId: Int
    ): BlockDto

    @DELETE("blocks/{userId}")
    suspend fun unblockUser(
        @Header("X-Dev-User-Id") devUserId: Int,
        @Path("userId") userId: Int
    )

    @GET("blocks")
    suspend fun blocks(@Header("X-Dev-User-Id") devUserId: Int): List<BlockDto>

    @POST("devices/register")
    suspend fun registerDevice(
        @Header("X-Dev-User-Id") devUserId: Int,
        @Body request: DeviceRegisterRequest
    ): DeviceRegisterResponse
}

