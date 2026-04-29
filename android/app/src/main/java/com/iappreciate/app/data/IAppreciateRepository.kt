package com.iappreciate.app.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class IAppreciateRepository(
    baseUrl: String = "http://10.0.2.2:8000/"
) {
    private val api: IAppreciateApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(IAppreciateApi::class.java)

    suspend fun register(username: String, email: String, password: String, phone: String): AuthResponse =
        api.register(RegisterRequest(username, email, password, phone))

    suspend fun login(identifier: String, password: String): AuthResponse =
        api.login(LoginRequest(identifier, password))

    suspend fun googleLogin(idToken: String, phone: String?, username: String?): AuthResponse =
        api.googleLogin(GoogleLoginRequest(idToken, phone, username))

    suspend fun syncContacts(devUserId: Int, contacts: List<ContactSyncItem>): List<ContactDto> =
        api.syncContacts(devUserId, ContactsSyncRequest(contacts))

    suspend fun contacts(devUserId: Int): List<ContactDto> = api.contacts(devUserId)

    suspend fun sendToken(devUserId: Int, receiverUserId: Int, message: String): TokenSendResponse =
        api.sendToken(devUserId, TokenSendRequest(receiverUserId, message))

    suspend fun history(devUserId: Int): TokenHistoryResponse = api.tokenHistory(devUserId)

    suspend fun blockUser(devUserId: Int, userId: Int): BlockDto = api.blockUser(devUserId, userId)

    suspend fun unblockUser(devUserId: Int, userId: Int) = api.unblockUser(devUserId, userId)

    suspend fun blocks(devUserId: Int): List<BlockDto> = api.blocks(devUserId)

    suspend fun registerDevDevice(devUserId: Int): DeviceRegisterResponse =
        api.registerDevice(devUserId, DeviceRegisterRequest(fcmToken = "local-dev-device-$devUserId"))
}

