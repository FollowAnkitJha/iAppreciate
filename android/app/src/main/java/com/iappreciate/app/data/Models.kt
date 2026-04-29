package com.iappreciate.app.data

import com.google.gson.annotations.SerializedName

data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String,
    val phone: String
)

data class LoginRequest(
    val identifier: String,
    val password: String
)

data class GoogleLoginRequest(
    @SerializedName("id_token") val idToken: String,
    val phone: String? = null,
    val username: String? = null
)

data class UserDto(
    val id: Int,
    val username: String,
    val email: String,
    val phone: String
)

data class AuthResponse(
    val user: UserDto,
    @SerializedName("dev_user_id") val devUserId: Int,
    @SerializedName("auth_mode") val authMode: String
)

data class ContactSyncItem(
    @SerializedName("display_name") val displayName: String,
    val phone: String
)

data class ContactsSyncRequest(
    val contacts: List<ContactSyncItem>
)

data class ContactDto(
    val id: Int,
    @SerializedName("display_name") val displayName: String,
    val phone: String,
    @SerializedName("normalized_phone") val normalizedPhone: String,
    @SerializedName("matched_user") val matchedUser: UserDto?,
    @SerializedName("can_send_token") val canSendToken: Boolean,
    @SerializedName("invite_required") val inviteRequired: Boolean
)

data class TokenSendRequest(
    @SerializedName("receiver_user_id") val receiverUserId: Int,
    val message: String
)

data class TokenDto(
    val id: Int,
    val sender: UserDto,
    val receiver: UserDto,
    val message: String,
    @SerializedName("token_date") val tokenDate: String,
    @SerializedName("created_at") val createdAt: String
)

data class TokenSendResponse(
    val token: TokenDto,
    val notification: Map<String, Any>?
)

data class TokenHistoryResponse(
    val sent: List<TokenDto>,
    val received: List<TokenDto>
)

data class BlockDto(
    val id: Int,
    val blocked: UserDto,
    @SerializedName("created_at") val createdAt: String
)

data class DeviceRegisterRequest(
    @SerializedName("fcm_token") val fcmToken: String,
    val platform: String = "android"
)

data class DeviceRegisterResponse(
    val id: Int,
    val platform: String,
    @SerializedName("fcm_token") val fcmToken: String
)

