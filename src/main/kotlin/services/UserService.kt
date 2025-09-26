package com.iut.sae.services

import com.iut.sae.domain.dto.CreateUserDto
import com.iut.sae.domain.dto.UpdateUserDto
import com.iut.sae.domain.dto.UserResponseDto
import com.iut.sae.domain.entities.User
import com.iut.sae.domain.errors.DomainError
import com.iut.sae.domain.errors.Result
import com.iut.sae.repositories.UserRepository
import java.time.format.DateTimeFormatter

class UserService(private val userRepository: UserRepository) {

    suspend fun getAllUsers(): Result<List<UserResponseDto>> {
        return when (val result = userRepository.findAll()) {
            is Result.Success -> Result.Success(result.data.map { it.toResponseDto() })
            is Result.Failure -> result
        }
    }

    suspend fun getUserById(id: Long): Result<UserResponseDto> {
        return when (val result = userRepository.findById(id)) {
            is Result.Success -> {
                if (result.data != null) {
                    Result.Success(result.data.toResponseDto())
                } else {
                    Result.Failure(DomainError.NotFound("User", id))
                }
            }
            is Result.Failure -> result
        }
    }

    suspend fun createUser(createUserDto: CreateUserDto): Result<UserResponseDto> {
        // Check if email already exists
        when (val emailCheck = userRepository.findByEmail(createUserDto.email)) {
            is Result.Success -> {
                if (emailCheck.data != null) {
                    return Result.Failure(DomainError.AlreadyExists("User", "email", createUserDto.email))
                }
            }
            is Result.Failure -> return emailCheck
        }

        // Create new user
        val user = User(
            name = createUserDto.name,
            email = createUserDto.email,
            age = createUserDto.age
        )

        return when (val result = userRepository.create(user)) {
            is Result.Success -> Result.Success(result.data.toResponseDto())
            is Result.Failure -> result
        }
    }

    suspend fun updateUser(id: Long, updateUserDto: UpdateUserDto): Result<UserResponseDto> {
        // First, get the existing user
        val existingUserResult = userRepository.findById(id)
        if (existingUserResult is Result.Failure) {
            return existingUserResult
        }

        val existingUser = (existingUserResult as Result.Success).data
            ?: return Result.Failure(DomainError.NotFound("User", id))

        // Check if email is being updated and if it already exists
        updateUserDto.email?.let { newEmail ->
            if (newEmail != existingUser.email) {
                when (val emailCheck = userRepository.findByEmail(newEmail)) {
                    is Result.Success -> {
                        if (emailCheck.data != null) {
                            return Result.Failure(DomainError.AlreadyExists("User", "email", newEmail))
                        }
                    }
                    is Result.Failure -> return emailCheck
                }
            }
        }

        // Create updated user with merged data
        val updatedUser = existingUser.copy(
            name = updateUserDto.name ?: existingUser.name,
            email = updateUserDto.email ?: existingUser.email,
            age = updateUserDto.age ?: existingUser.age
        )

        return when (val result = userRepository.update(id, updatedUser)) {
            is Result.Success -> Result.Success(result.data.toResponseDto())
            is Result.Failure -> result
        }
    }

    suspend fun deleteUser(id: Long): Result<Unit> {
        return when (val result = userRepository.delete(id)) {
            is Result.Success -> Result.Success(Unit)
            is Result.Failure -> result
        }
    }

    private fun User.toResponseDto(): UserResponseDto {
        return UserResponseDto(
            id = id!!,
            name = name,
            email = email,
            age = age,
            createdAt = createdAt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        )
    }
}