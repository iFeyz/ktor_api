package com.iut.sae.domain.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val name: String,
)

@Serializable
data class AuthResponse(
    val token: String,
    val user:UserResponse
)

@Serializable
data class UserResponse(
    val id: String,
    val email: String,
    val name: String,
    val role: String,
    val authProvider: String
)

@Serializable
data class OAuthUserInfo(
    val id: String,
    val email: String,
    val name: String,
    val provider: String
)


