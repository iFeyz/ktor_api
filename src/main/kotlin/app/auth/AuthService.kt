package com.iut.sae.app.auth

import com.iut.sae.domain.dto.OAuthUserInfo
import com.iut.sae.domain.entities.AuthProvider
import com.iut.sae.domain.entities.Role
import com.iut.sae.domain.entities.User

import org.mindrot.jbcrypt.BCrypt
import java.time.LocalDateTime
import java.util.UUID
import com.iut.sae.config.AuthConfig

class AuthService {

    fun hashPassword(password: String) : String {
        return BCrypt.hashpw(password, BCrypt.gensalt(AuthConfig.password.saltRounds))
    }

    fun verifyPassword(password: String, hashedPassword: String): Boolean {
        return BCrypt.checkpw(password, hashedPassword)
    }

    fun createEmailUser(email: String, password: String, name: String): User {
        return User(
            id = UUID.randomUUID().toString(),
            email = email,
            age = null,
            name = name,
            role = Role.USER,
            authProvider = AuthProvider.EMAIL,
            oauthId = null,
            passwordHash = hashPassword(password),
            isEmailVerified = false,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
        )
    }

    fun createOAuthUser(oauthInfo: OAuthUserInfo) : User {
        val provider = when(oauthInfo.provider) {
            "google" -> AuthProvider.GOOGLE
            "github" -> AuthProvider.GITHUB
            else -> throw IllegalArgumentException("Provider not found")
        }

        return User(
            id = UUID.randomUUID().toString(),
            email = oauthInfo.email,
            age = null,
            name = oauthInfo.name,
            role = Role.USER,
            authProvider = provider,
            oauthId = oauthInfo.id,
            passwordHash = null,
            isEmailVerified = true,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now(),
        )
    }
}