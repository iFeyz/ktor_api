package com.iut.sae.services

import com.iut.sae.domain.entities.User
import com.iut.sae.domain.entities.AuthProvider
import com.iut.sae.domain.dto.OAuthUserInfo
import com.iut.sae.app.auth.AuthService
import com.iut.sae.domain.errors.FieldError
import com.iut.sae.repositories.UserRepository

class AuthUserService(
    private val userRepository: UserRepository,
    private val authService: AuthService
) {

    suspend fun findByEmail(email: String): User? {
        return when (val result = userRepository.findByEmail(email)) {
            is com.iut.sae.domain.errors.Result.Success -> result.data
            is com.iut.sae.domain.errors.Result.Failure -> null
        }
    }

    suspend fun findByOAuthId(oauthId: String, provider: AuthProvider): User? {
        return userRepository.findByOAuthId(oauthId, provider)
    }

    suspend fun createEmailUser(email: String, password: String, name: String): com.iut.sae.domain.errors.Result<User> {
        val error = mutableListOf<FieldError>()
        val existingUser = findByEmail(email)
        if (existingUser != null) {
            error.add(FieldError("Email","Email already exists"))
            return com.iut.sae.domain.errors.Result.Failure(com.iut.sae.domain.errors.DomainError.ValidationFailed(error.toList()))
        }

        val user = authService.createEmailUser(email, password, name)
        return userRepository.create(user)
    }

    suspend fun findOrCreateOAuthUser(oauthInfo: OAuthUserInfo): User {
        val provider = when (oauthInfo.provider) {
            "google" -> AuthProvider.GOOGLE
            "github" -> AuthProvider.GITHUB
            else -> throw IllegalArgumentException("Unsupported OAuth provider")
        }

        // First try to find by OAuth ID
        val existingOAuthUser = findByOAuthId(oauthInfo.id, provider)
        if (existingOAuthUser != null) {
            return existingOAuthUser
        }

        // Then try to find by email
        val existingEmailUser = findByEmail(oauthInfo.email)
        if (existingEmailUser != null) {
            if (existingEmailUser.authProvider == AuthProvider.EMAIL) {
                throw IllegalArgumentException("An account with this email already exists. Please log in with email/password.")
            }
            return existingEmailUser
        }

        // Create new OAuth user
        val user = authService.createOAuthUser(oauthInfo)
        return when (val result = userRepository.create(user)) {
            is com.iut.sae.domain.errors.Result.Success -> result.data
            is com.iut.sae.domain.errors.Result.Failure -> throw Exception("Failed to create user: ${result.error}")
        }
    }

    suspend fun authenticateEmailUser(email: String, password: String): User? {
        val user = findByEmail(email)
        if (user?.authProvider != AuthProvider.EMAIL || user.passwordHash == null) {
            return null
        }

        return if (authService.verifyPassword(password, user.passwordHash)) {
            user
        } else {
            null
        }
    }
    
    suspend fun getUserById(userId: String): com.iut.sae.domain.errors.Result<User?> {
        return userRepository.findById(userId)
    }
}