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
    val id: String,
    val name: String,
    val email: String,
    val age: Int?,
    val createdAt: String
)

// Response DTOs for API responses
@Serializable
data class UsersListResponseData(
    val users: List<UserResponseDto>,
    val requestedBy: String
)

@Serializable
data class UserCreatedResponseData(
    val user: UserResponseDto,
    val createdBy: String
)

@Serializable
data class UserUpdatedResponseData(
    val user: UserResponseDto,
    val updatedBy: String
)

@Serializable
data class UserDeletedResponseData(
    val message: String,
    val deletedUserId: String,
    val deletedBy: String
)