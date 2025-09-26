package com.iut.sae.domain.dto

import kotlinx.serialization.Serializable

@Serializable
data class CreateUserDto(
    val name: String,
    val email: String,
    val age: Int
)

@Serializable
data class UpdateUserDto(
    val name: String? = null,
    val email: String? = null,
    val age: Int? = null
)

@Serializable
data class UserResponseDto(
    val id: Long,
    val name: String,
    val email: String,
    val age: Int,
    val createdAt: String
)