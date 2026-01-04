package com.example.mobile.data

import com.google.gson.annotations.SerializedName

data class TokenResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("token_type") val tokenType: String
)

data class RegisterRequest(
    val email: String,
    val password: String
)

data class UserResponse(
    val id: String,
    val email: String
)